package com.prism.glass.ui

import androidx.compose.runtime.mutableStateOf

/** Bridge from compose screens to Activity-only actions. */
object Host {
    val resumeTick = mutableStateOf(0)
    var requestPerms: (Array<String>) -> Unit = {}
    var openListenerSettings: () -> Unit = {}
    var openBatterySettings: () -> Unit = {}
    var openLocationSettings: () -> Unit = {}
}

class Nv(val go: (String) -> Unit, val back: () -> Unit, val tab: (Int) -> Unit)
