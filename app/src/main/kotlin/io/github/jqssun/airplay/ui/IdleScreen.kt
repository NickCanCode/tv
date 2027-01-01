package io.github.jqssun.airplay.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.jqssun.airplay.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The look of the idle screen. Change these to restyle it. */
private object IdleStyle {
    val background = listOf(Color(0xFF0B1026), Color(0xFF2A1745), Color(0xFF51263F))
    val text = Color.White
    val accent = Color(0xFFFFB86B)
    val clockSize = 128.sp
}

private val okKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

private val menuKeys = okKeys + setOf(
    Key.Menu,
    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
)

/** Shown on a TV while nothing is connected: a clock and how to connect. */
@Composable
fun IdleScreen(name: String, ready: Boolean, onMenu: () -> Unit, onUpdate: (() -> Unit)? = null) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    // shift a little every minute so an always-on clock doesn't leave a ghost image
    val minute = (now.time / 60_000).toInt()
    val shiftX = (minute % 9 - 4) * 6
    val shiftY = (minute / 9 % 5 - 2) * 6

    val clock = SimpleDateFormat(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", Locale.getDefault())
    val day = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // act on release, and only if the press began here, so one press can't also hit a button behind it
    var pressed by remember { mutableStateOf<Key?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(IdleStyle.background))
            .onPreviewKeyEvent { event ->
                if (event.key !in menuKeys) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyDown) {
                    pressed = event.key
                } else if (event.type == KeyEventType.KeyUp && pressed == event.key) {
                    pressed = null
                    // with an update waiting, OK installs it and the other keys still open the menu
                    if (onUpdate != null && event.key in okKeys) onUpdate() else onMenu()
                }
                true
            }
            .focusRequester(focus)
            .focusable()
            .offset(shiftX.dp, shiftY.dp)
            .padding(horizontal = 56.dp, vertical = 40.dp)
    ) {
        Text(name, color = IdleStyle.accent, fontSize = 24.sp, lineHeight = 1.15.em, fontWeight = FontWeight.SemiBold)
        if (onUpdate != null) {
            Text(
                stringResource(R.string.idle_update),
                color = IdleStyle.accent, fontSize = 18.sp, lineHeight = 1.15.em,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        Column(modifier = Modifier.align(Alignment.CenterStart)) {
            Text(clock.format(now), color = IdleStyle.text, fontSize = IdleStyle.clockSize, lineHeight = 1.15.em, fontWeight = FontWeight.Light)
            Text(day.format(now), color = IdleStyle.text.copy(alpha = 0.8f), fontSize = 28.sp, lineHeight = 1.15.em)
        }
        Text(
            text = if (ready) stringResource(R.string.idle_how_to, name) else stringResource(R.string.idle_not_running),
            color = IdleStyle.text.copy(alpha = 0.75f),
            fontSize = 18.sp,
            lineHeight = 1.15.em,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}
