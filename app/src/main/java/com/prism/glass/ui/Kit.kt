package com.prism.glass.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------- text (type scale from the design)
enum class T { Display, Headline, Title, Body, BodySm, Label, Mono, LabelSm }

@Composable
fun Tx(text: String, t: T = T.Body, color: Color = P.White, modifier: Modifier = Modifier, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) {
    val f = LocalFonts.current
    val st: TextStyle = when (t) {
        T.Display -> TextStyle(fontFamily = f.head, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
        T.Headline -> TextStyle(fontFamily = f.head, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
        T.Title -> TextStyle(fontFamily = f.head, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
        T.Body -> TextStyle(fontFamily = f.body, fontSize = 14.sp, lineHeight = 20.sp)
        T.BodySm -> TextStyle(fontFamily = f.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp)
        T.Label -> TextStyle(fontFamily = f.body, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp)
        T.LabelSm -> TextStyle(fontFamily = f.body, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp)
        T.Mono -> TextStyle(fontFamily = f.mono, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
    }
    Text(text, modifier, color = color, style = st, textAlign = align, maxLines = maxLines)
}

/** Material Symbols Outlined, drawn through the font's ligatures exactly like the design's icon font. */
@Composable
fun Ic(name: String, size: Dp = 20.dp, color: Color = P.White, modifier: Modifier = Modifier) {
    Text(name, modifier.size(size), color = color, softWrap = false, maxLines = 1,
        style = TextStyle(fontFamily = LocalFonts.current.symbols, fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { size.toSp() }, lineHeight = with(androidx.compose.ui.platform.LocalDensity.current) { size.toSp() }))
}

// ---------------------------------------------------------------- surfaces
private val XL = RoundedCornerShape(28.dp)
private val LG = RoundedCornerShape(24.dp)

@Composable
fun GlassCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    var m = modifier.fillMaxWidth().clip(XL).background(P.Navy.copy(alpha = 0.40f)).border(BorderStroke(1.dp, P.White.copy(alpha = 0.25f)), XL)
    if (onClick != null) m = m.clickable { onClick() }
    Column(m.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun WhiteCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, pad: Dp = 16.dp, round: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    var m = modifier.clip(if (round) XL else LG).background(P.White.copy(alpha = 0.95f))
    if (onClick != null) m = m.clickable { onClick() }
    Column(m.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun AccentCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    var m = modifier.clip(XL).background(P.Accent)
    if (onClick != null) m = m.clickable { onClick() }
    Column(m.padding(pad), verticalArrangement = Arrangement.SpaceBetween, content = content)
}

@Composable
fun IconCircle(icon: String, size: Dp = 36.dp, bg: Color = P.Container, fg: Color = P.Navy) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { Ic(icon, 18.dp, fg) }
}

@Composable
fun RoundBtn(icon: String, onClick: () -> Unit, size: Dp = 40.dp, dot: Boolean = false) {
    Box(Modifier.size(size).clip(CircleShape).background(P.Navy.copy(alpha = 0.40f)).border(1.dp, P.White.copy(alpha = 0.25f), CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Ic(icon, 20.dp, P.White)
        if (dot) Box(Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp).size(8.dp).clip(CircleShape).background(P.Accent))
    }
}

enum class B { Navy, Accent, Error, Ghost }

@Composable
fun PillBtn(text: String, onClick: () -> Unit, style: B = B.Navy, icon: String? = null, modifier: Modifier = Modifier, enabled: Boolean = true, trailingIcon: String? = null) {
    val bg = when (style) { B.Navy -> P.Navy; B.Accent -> P.Accent; B.Error -> P.ErrorContainer; B.Ghost -> P.Navy.copy(alpha = 0.40f) }
    val fg = when (style) { B.Navy -> P.White; B.Accent -> P.OnAccent; B.Error -> P.OnErrorContainer; B.Ghost -> P.White }
    var m = modifier.clip(CircleShape).background(bg).let { if (style == B.Ghost) it.border(1.dp, P.White.copy(alpha = 0.25f), CircleShape) else it }
    if (enabled) m = m.clickable { onClick() } else m = m.alpha(0.45f)
    Row(m.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Ic(icon, 18.dp, if (style == B.Navy) P.Accent else fg)
        Tx(text, T.Label, fg)
        if (trailingIcon != null) Ic(trailingIcon, 18.dp, fg)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, icon: String? = null) {
    val bg = if (selected) P.Navy else P.Navy.copy(alpha = 0.35f)
    Row(Modifier.clip(CircleShape).background(bg).border(1.dp, P.White.copy(alpha = if (selected) 0f else 0.25f), CircleShape).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Ic(icon, 16.dp, P.Accent)
        Tx(text, T.Body, P.White)
    }
}

@Composable
fun StatusPill(text: String, ok: Boolean = true) {
    Row(Modifier.clip(CircleShape).background(if (ok) P.Accent else P.Navy.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (ok) P.Navy else P.Accent))
        Tx(text, T.BodySm, if (ok) P.OnAccent else P.White)
    }
}

@Composable
fun MonoTag(text: String) = Tx(text, T.Mono, P.Accent, Modifier.clip(CircleShape).background(P.Navy.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 4.dp))

// ---------------------------------------------------------------- rows
@Composable
fun KV(label: String, value: String, divider: Boolean = true, valueMono: Boolean = false, onClick: (() -> Unit)? = null) {
    var m = Modifier.fillMaxWidth()
    if (onClick != null) m = m.clickable { onClick() }
    Column(m) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Tx(label, T.Body, P.Navy)
            if (valueMono) Tx(value, T.Mono, P.LightPrimary) else Tx(value, T.BodySm, P.OnSurfaceVariant)
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(P.OutlineVariant.copy(alpha = 0.3f)))
    }
}

@Composable
fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, dark: Boolean = false, enabled: Boolean = true) {
    val fg = if (dark) P.White else P.Navy
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Tx(label, T.Body, fg)
        Checkbox(checked, { onChange(it) }, enabled = enabled, colors = CheckboxDefaults.colors(checkedColor = if (dark) P.Accent else P.Navy, checkmarkColor = if (dark) P.OnAccent else P.White, uncheckedColor = if (dark) P.White.copy(alpha = 0.7f) else P.OnSurfaceVariant))
    }
}

@Composable
fun NavySlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onDone: () -> Unit = {}) {
    Slider(value, onChange, valueRange = range, onValueChangeFinished = onDone,
        colors = SliderDefaults.colors(thumbColor = P.Navy, activeTrackColor = P.Navy, inactiveTrackColor = P.OutlineVariant))
}

@Composable
fun SectionTitle(text: String, dark: Boolean = true) = Tx(text, T.Title, if (dark) P.White else P.Navy)

// ---------------------------------------------------------------- scaffold
@Composable
fun Screen(title: String, sub: String? = null, onBack: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, nav: Boolean = false,
           content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(P.Bg)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Keep the phone-first reference composition centered on tablets and wide screens.
            Column(
                Modifier.weight(1f).widthIn(max = 448.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = if (nav) 104.dp else 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            if (title.isNotEmpty() || onBack != null || trailing != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) RoundBtn("arrow_back", onBack)
                    Column(Modifier.weight(1f)) {
                        Tx(title, T.Title, maxLines = 1)
                        if (sub != null) Tx(sub, T.Mono, P.Accent, maxLines = 1)
                    }
                }
                if (trailing != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { trailing() }
            }
            content()
            }
        }
    }
}

@Composable
fun BottomNav(selected: Int, pick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val items = listOf("home" to "Home", "watch" to "Faces", "favorite" to "Health", "explore" to "Explore", "settings" to "Settings")
    Box(modifier.widthIn(max = 448.dp).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(P.White.copy(alpha = 0.97f)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { i, (ic, label) ->
                Box(
                    Modifier.weight(1f).height(46.dp).clip(CircleShape)
                        .background(if (i == selected) P.Accent else Color.Transparent)
                        .clickable { pick(i) },
                    contentAlignment = Alignment.Center
                ) {
                    if (i == selected) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Ic(ic, 18.dp, P.OnAccent)
                            Tx(label, T.LabelSm, P.OnAccent, maxLines = 1)
                        }
                    } else {
                        Ic(ic, 20.dp, P.Navy)
                    }
                }
            }
        }
    }
}
