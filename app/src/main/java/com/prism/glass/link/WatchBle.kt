package com.prism.glass.link

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Calendar
import java.util.UUID

/** Real BLE transport and WA37V1 Nordic-UART connection handshake. */
object WatchBle {
    data class Found(val device: BluetoothDevice, val name: String, val address: String, val rssi: Int)
    enum class Status { IDLE, SCANNING, CONNECTING, DISCOVERING, AUTHENTICATING, GATT_READY, DISCONNECTED, ERROR }
    val devices = MutableStateFlow<List<Found>>(emptyList())
    val status = MutableStateFlow(Status.IDLE)
    val message = MutableStateFlow("Bluetooth not started")
    val services = MutableStateFlow<List<String>>(emptyList())
    val battery = MutableStateFlow<Int?>(null)
    val firmware = MutableStateFlow<String?>(null)

    private val main = Handler(Looper.getMainLooper())
    private val serviceId = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
    private val txId = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
    private val rxId = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e")
    private val cccdId = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    private val batteryId = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    private var scanner: BluetoothLeScanner? = null
    private var scanCb: ScanCallback? = null
    private var scanTimer: Runnable? = null
    private var gatt: BluetoothGatt? = null
    private var tx: BluetoothGattCharacteristic? = null
    private var rx: BluetoothGattCharacteristic? = null
    private var timer: Runnable? = null
    private var target: Found? = null
    private var retries = 0
    private var handshake = 0
    private val writeQueue = ArrayDeque<ByteArray>()
    private var writeInFlight = false
    private var keepAliveContext: Context? = null
    private var keepAliveTask: Runnable? = null

    /** Keep the physical BLE link recoverable across app backgrounding and process restarts. */
    @SuppressLint("MissingPermission")
    fun startKeepAlive(context: Context) {
        keepAliveContext = context.applicationContext
        if (keepAliveTask != null) return
        keepAliveTask = Runnable {
            val c = keepAliveContext
            if (c != null && status.value in listOf(Status.IDLE, Status.DISCONNECTED, Status.ERROR) && gatt == null) {
                val prefs = c.getSharedPreferences("prism_watch", Context.MODE_PRIVATE)
                val address = prefs.getString("address", null)
                if (!address.isNullOrBlank()) {
                    try {
                        val adapter = (c.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
                        if (adapter != null && adapter.isEnabled) {
                            val device = adapter.getRemoteDevice(address)
                            target = Found(device, prefs.getString("name", "PRISM watch") ?: "PRISM watch", address, 0)
                            retries = 0
                            connectAttempt(c)
                        }
                    } catch (_: Exception) { }
                }
            }
            keepAliveTask?.let { main.postDelayed(it, 15000L) }
        }.also { main.postDelayed(it, 15000L) }
    }

    fun stopKeepAlive() {
        keepAliveTask?.let { main.removeCallbacks(it) }
        keepAliveTask = null
        keepAliveContext = null
    }

    @SuppressLint("MissingPermission")
    fun startScan(context: Context) {
        stopScan()
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        if (adapter == null || !adapter.isEnabled) { status.value=Status.ERROR; message.value="Turn on Bluetooth, then scan again."; return }
        val s = adapter.bluetoothLeScanner
        if (s == null) { status.value=Status.ERROR; message.value="Bluetooth LE scanner unavailable."; return }
        scanner=s; devices.value=emptyList(); status.value=Status.SCANNING; message.value="Scanning for boAt Ultima Prism…"
        val cb=object: ScanCallback() {
            override fun onScanResult(type:Int, result:ScanResult) {
                val d=result.device ?: return
                val n=result.scanRecord?.deviceName ?: d.name ?: "Unknown device"
                val a=d.address ?: return
                val id=n.uppercase()
                if (!(id.contains("PRISM") || id.contains("ULTIMA") || id.contains("WA37") || id.contains("BOAT") || a.endsWith("8E:23",true))) return
                val item=Found(d,n,a,result.rssi)
                devices.value=(devices.value.filterNot{it.address==a}+item).sortedByDescending{it.rssi}
                message.value="Found ${devices.value.size} matching watch device(s)."
            }
            override fun onBatchScanResults(results:MutableList<ScanResult>) { results.forEach{onScanResult(0,it)} }
            override fun onScanFailed(code:Int) { status.value=Status.ERROR; message.value="BLE scan failed (code $code)." }
        }
        scanCb=cb
        try {
            s.startScan(cb)
            scanTimer=Runnable { stopScan(); if(status.value==Status.SCANNING){status.value=Status.IDLE;message.value=if(devices.value.isEmpty()) "No matching watch found. Keep it awake and disconnect it from other phones." else "Scan complete."} }.also{main.postDelayed(it,18000)}
        } catch(e:Exception) { status.value=Status.ERROR; message.value="Could not scan: ${e.message}" }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        try { if(scanner!=null && scanCb!=null) scanner?.stopScan(scanCb) } catch(_:Exception){}
        scanner=null;scanCb=null;scanTimer?.let{main.removeCallbacks(it)};scanTimer=null
    }

    @SuppressLint("MissingPermission")
    fun connect(context:Context, found:Found) {
        stopScan(); closeGatt(); target=found;retries=0;handshake=0
        context.applicationContext.getSharedPreferences("prism_watch", Context.MODE_PRIVATE).edit().putString("address", found.address).putString("name", found.name).apply()
        battery.value=null;firmware.value=null;services.value=emptyList()
        synchronized(writeQueue) { writeQueue.clear(); writeInFlight = false }
        connectAttempt(context.applicationContext)
    }

    @SuppressLint("MissingPermission")
    private fun connectAttempt(context:Context) {
        val found=target ?: return
        status.value=Status.CONNECTING
        message.value=if(retries==0) "Connecting to ${found.name}…" else "Retrying BLE connection (${retries}/2)…"
        val cb=object:BluetoothGattCallback() {
            override fun onConnectionStateChange(g:BluetoothGatt, code:Int, stateNow:Int) {
                if(gatt!==g){g.close();return}
                if(code!=BluetoothGatt.GATT_SUCCESS) {
                    if(code==133 || code==8 || code==22 || code==147) retryConnection(context,code)
                    else fail(g,"BLE connection failed (status $code).")
                    return
                }
                if(stateNow==BluetoothProfile.STATE_CONNECTED) {
                    status.value=Status.DISCOVERING;message.value="Connected. Discovering watch services…"
                    armTimeout(25000,"GATT discovery timed out.")
                    if(!g.discoverServices()) fail(g,"Android could not start service discovery.")
                } else if(stateNow==BluetoothProfile.STATE_DISCONNECTED) {
                    if(status.value!=Status.ERROR){status.value=Status.DISCONNECTED;message.value="Watch disconnected."}
                    clear(g)
                }
            }
            override fun onServicesDiscovered(g:BluetoothGatt, code:Int) {
                if(gatt!==g)return
                if(code!=BluetoothGatt.GATT_SUCCESS){fail(g,"GATT service discovery failed ($code).");return}
                services.value=g.services.map{s->s.uuid.toString()+s.characteristics.joinToString(prefix="\n",separator="\n"){c->"  ${c.uuid} [${props(c.properties)}]"}}
                val svc=g.getService(serviceId);tx=svc?.getCharacteristic(txId);rx=svc?.getCharacteristic(rxId)
                if(tx==null || rx==null){fail(g,"Nordic UART TX/RX channel not found on this watch.");return}
                message.value="Nordic UART found. Enabling notifications…"
                if(!g.requestMtu(185)) enableNotifications(g)
            }
            override fun onMtuChanged(g:BluetoothGatt,mtu:Int,code:Int){if(gatt===g)enableNotifications(g)}
            override fun onDescriptorWrite(g:BluetoothGatt,d:BluetoothGattDescriptor,code:Int){
                if(gatt!==g || d.uuid!=cccdId)return
                if(code!=BluetoothGatt.GATT_SUCCESS){fail(g,"Could not subscribe to watch notifications ($code).");return}
                beginHandshake(g)
            }
            override fun onCharacteristicWrite(g:BluetoothGatt,c:BluetoothGattCharacteristic,code:Int){
                if(gatt!==g || c.uuid!=txId)return
                if(code!=BluetoothGatt.GATT_SUCCESS){fail(g,"Watch command write failed ($code).");return}
                synchronized(writeQueue) { writeInFlight = false }
                pumpWrites(g)
            }
            override fun onCharacteristicRead(g:BluetoothGatt,c:BluetoothGattCharacteristic,value:ByteArray,code:Int){
                if(gatt===g && code==BluetoothGatt.GATT_SUCCESS && c.uuid==batteryId && value.isNotEmpty())battery.value=value[0].toInt() and 255
            }
            @Deprecated("Deprecated in Android 13")
            override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic){if(gatt===g && c.uuid==rxId)onNotify(g,c.value?:byteArrayOf())}
            override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic,value:ByteArray){if(gatt===g && c.uuid==rxId)onNotify(g,value)}
        }
        try {
            gatt=if(Build.VERSION.SDK_INT>=23) found.device.connectGatt(context,false,cb,BluetoothDevice.TRANSPORT_LE) else found.device.connectGatt(context,false,cb)
            armTimeout(25000,"Connection timed out. The watch may still be connected to another phone.")
        } catch(e:Exception){status.value=Status.ERROR;message.value="Could not connect: ${e.message}"}
    }

    @SuppressLint("MissingPermission")
    private fun enableNotifications(g:BluetoothGatt) {
        if(gatt!==g || rx==null)return
        val c=rx!!
        if(!g.setCharacteristicNotification(c,true)){fail(g,"Android refused watch notifications.");return}
        val d=c.getDescriptor(cccdId) ?: run{fail(g,"Watch notification descriptor missing.");return}
        val ok=if(Build.VERSION.SDK_INT>=33) g.writeDescriptor(d,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)==BluetoothGatt.GATT_SUCCESS
        else { @Suppress("DEPRECATION") run{d.value=BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE;g.writeDescriptor(d)} }
        if(!ok)fail(g,"Could not subscribe to watch notifications.")
    }

    private fun beginHandshake(g:BluetoothGatt) {
        status.value=Status.AUTHENTICATING;message.value="Syncing time and registering this phone…"
        val c=Calendar.getInstance();val off=c.timeZone.getOffset(c.timeInMillis)/60000;val a=kotlin.math.abs(off)
        val p=byteArrayOf((c.get(Calendar.YEAR)/100).toByte(),(c.get(Calendar.YEAR)%100).toByte(),(c.get(Calendar.MONTH)+1).toByte(),c.get(Calendar.DAY_OF_MONTH).toByte(),c.get(Calendar.HOUR_OF_DAY).toByte(),c.get(Calendar.MINUTE).toByte(),c.get(Calendar.SECOND).toByte(),(if(off>=0)0x2b else 0x2d).toByte(),(a/60).toByte(),(a%60).toByte())
        handshake=1;write(g,frame(0x00,0x87,p))
    }

    private fun onNotify(g:BluetoothGatt,data:ByteArray) {
        if(data.size<5)return
        val cls=data[0].toInt() and 255;val cmd=data[1].toInt() and 255
        if(cls==0x80 && cmd==0x08 && data.size>4)battery.value=data[4].toInt() and 255
        if(cls==0x80 && cmd==0x02 && data.size>4)firmware.value=data.copyOfRange(4,data.size).toString(Charsets.UTF_8).trim('\u0000')
        if(cls!=0x80 || data[4].toInt()!=1)return
        if(handshake==1 && cmd==0x87){handshake=2;write(g,frame(0x00,0x86,byteArrayOf(0x00)))}
        else if(handshake==2 && cmd==0x86){
            handshake=3;timer?.let{main.removeCallbacks(it)};timer=null
            status.value=Status.GATT_READY
            message.value="Connected • WA37V1 handshake acknowledged."
            write(g,frame(0x00,0x08))
        }
    }

    @SuppressLint("MissingPermission")
    private fun write(g:BluetoothGatt,data:ByteArray) {
        if(gatt!==g)return
        synchronized(writeQueue) { writeQueue.addLast(data.copyOf()) }
        pumpWrites(g)
    }

    @SuppressLint("MissingPermission")
    private fun pumpWrites(g:BluetoothGatt) {
        if(gatt!==g || tx==null)return
        val next = synchronized(writeQueue) {
            if(writeInFlight || writeQueue.isEmpty()) null
            else { writeInFlight = true; writeQueue.removeFirst() }
        } ?: return
        val c=tx!!
        val ok=if(Build.VERSION.SDK_INT>=33)g.writeCharacteristic(c,next,BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)==BluetoothGatt.GATT_SUCCESS
        else { @Suppress("DEPRECATION") run{c.writeType=BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT;c.value=next;g.writeCharacteristic(c)} }
        if(!ok){synchronized(writeQueue){writeInFlight=false};fail(g,"Could not queue BLE command.")}
    }

    /** Safe, verified WA37V1 vibration command. */
    fun vibrate() {
        val g=gatt ?: return
        if(status.value!=Status.GATT_READY)return
        write(g,frame(0x04,0x81,byteArrayOf(0x01,0x01,0x50,0x28)))
    }

    /** This model's find-watch action is five vibration pulses, not opcode 02 A5. */
    fun findWatch() {
        if(status.value!=Status.GATT_READY)return
        repeat(5){i->main.postDelayed({if(status.value==Status.GATT_READY)vibrate()},i*650L)}
    }

    /** Mirror a phone alert using the documented WA37V1 notification sequence. */
    fun sendNotification(appType:Int,title:String,body:String) {
        val g=gatt ?: return
        if(status.value!=Status.GATT_READY || appType !in 1..23)return
        val cleanTitle=title.replace("\\u0000"," ").take(64)
        val cleanBody=body.replace("\\u0000"," ").take(64)
        val payload=byteArrayOf(appType.toByte())+cleanTitle.toByteArray(Charsets.UTF_8)+byteArrayOf(0xFF.toByte())+cleanBody.toByteArray(Charsets.UTF_8)
        if(payload.size+4>150)return
        write(g,frame(0x02,0x82,byteArrayOf(0xFF.toByte(),0xFF.toByte(),0x7F,0x00)))
        main.postDelayed({if(gatt===g && status.value==Status.GATT_READY)write(g,frame(0x02,0x83,payload))},250L)
    }
    private fun frame(cls:Int,cmd:Int,p:ByteArray=byteArrayOf()):ByteArray{val n=p.size+4;return byteArrayOf(cls.toByte(),cmd.toByte(),n.toByte(),(n shr 8).toByte())+p}
    private fun props(p:Int)=buildList{if(p and 2!=0)add("read");if(p and 8!=0)add("write");if(p and 4!=0)add("write-no-response");if(p and 16!=0)add("notify");if(p and 32!=0)add("indicate")}.joinToString("/")
    private fun armTimeout(ms:Long,text:String){timer?.let{main.removeCallbacks(it)};timer=Runnable{if(status.value in listOf(Status.CONNECTING,Status.DISCOVERING,Status.AUTHENTICATING)){status.value=Status.ERROR;message.value=text;closeGatt()}}.also{main.postDelayed(it,ms)}}
    @SuppressLint("MissingPermission")
    private fun retryConnection(context:Context,code:Int){
        val old=gatt;gatt=null;try{old?.disconnect();old?.close()}catch(_:Exception){}
        timer?.let{main.removeCallbacks(it)};timer=null
        if(retries<2){retries++;main.postDelayed({if(target!=null)connectAttempt(context)},1000L*retries)}
        else{status.value=Status.ERROR;message.value="BLE stack connection error $code after 3 attempts. Connection resources reset."}
    }
    private fun fail(g:BluetoothGatt,why:String){if(gatt!==g)return;status.value=Status.ERROR;message.value=why;closeGatt()}
    @SuppressLint("MissingPermission")
    private fun clear(g:BluetoothGatt){try{g.close()}catch(_:Exception){};if(gatt===g){gatt=null;tx=null;rx=null;synchronized(writeQueue){writeQueue.clear();writeInFlight=false}}}
    @SuppressLint("MissingPermission")
    private fun closeGatt(){timer?.let{main.removeCallbacks(it)};timer=null;val old=gatt;gatt=null;tx=null;rx=null;synchronized(writeQueue){writeQueue.clear();writeInFlight=false};try{old?.disconnect();old?.close()}catch(_:Exception){}}
    fun close(){closeGatt();target=null;keepAliveContext?.getSharedPreferences("prism_watch",Context.MODE_PRIVATE)?.edit()?.remove("address")?.remove("name")?.apply();if(status.value!=Status.ERROR){status.value=Status.DISCONNECTED;message.value="Disconnected."}}
}
