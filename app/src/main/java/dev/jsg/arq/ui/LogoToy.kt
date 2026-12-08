package dev.jsg.arq.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sign

// Bearing friction while it spins: constant drag plus a term that grows with speed, so a hard throw
// keeps turning for a while and a lazy one barely gets going.
private const val FRICTION = 450f      // deg/s² of constant bearing drag
private const val VISCOUS = 0.9f       // extra deg/s² per deg/s of speed
private const val MAX_SPEED = 4500f    // deg/s — what a very hard flick can reach
private const val HANDOFF = 120f       // deg/s: below this the spring takes over from the friction

// Settling back to upright: a light spring with just enough damping to overshoot once and stop.
private const val STIFFNESS = 18f      // deg/s² per degree off upright
private const val DAMPING = 6.5f       // deg/s per deg/s
private const val SETTLED_SPEED = 4f   // deg/s — slow enough to call it at rest
private const val SETTLED_ANGLE = 0.6f // degrees from upright

/**
 * The blank homepage's logo. Drag across it and it takes the rotation under your finger; let go and
 * it keeps turning on that momentum, wears off against bearing friction, then rocks back and settles
 * upright like an object finding its balance. Only a real drag ever starts it — a tap, a tap
 * nearby, or leaving it alone does nothing, and dragging it never starts anything else.
 */
@Composable
fun BoxScope.SpinningLogo() {
    val angle = remember { mutableFloatStateOf(0f) } // degrees
    val speed = remember { mutableFloatStateOf(0f) } // degrees per second
    var moving by remember { mutableStateOf(false) }

    // One frame loop per coast: integrates until the logo is upright and still.
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (moving) {
            val now = withFrameNanos { it }
            var dt = (now - last) / 1_000_000_000f
            last = now
            if (dt <= 0f) continue
            if (dt > 0.05f) dt = 0.05f // never let a stalled frame teleport it

            var a = angle.floatValue
            var w = speed.floatValue
            if (abs(w) >= HANDOFF) {
                // Spinning: friction eats the speed, and the distance travelled with it.
                val drop = (FRICTION + VISCOUS * abs(w)) * dt
                val nw = if (abs(w) <= drop) 0f else w - sign(w) * drop
                a += (w + nw) * 0.5f * dt
                w = nw
            } else {
                // Nearly stopped: swing back to the nearest upright and come to rest there.
                val off = a - 360f * Math.round(a / 360f) // -180..180 around upright
                w += (-STIFFNESS * off - DAMPING * w) * dt
                a += w * dt
                if (abs(w) < SETTLED_SPEED && abs(off) < SETTLED_ANGLE) {
                    a -= off // land exactly on upright, not a hair off it
                    w = 0f
                    moving = false
                }
            }
            angle.floatValue = a
            speed.floatValue = w
        }
    }

    Image(
        painterResource(dev.jsg.arq.R.drawable.ic_launcher_fg),
        "Arq",
        Modifier
            .align(Alignment.Center)
            .requiredSize(108.dp)
            .pointerInput(Unit) {
                val centre = Offset(size.width / 2f, size.height / 2f)
                var lastAt = 0L
                detectDragGestures(
                    onDragStart = {
                        moving = false // grab it mid-flight: the finger owns it now
                        speed.floatValue = 0f
                        lastAt = 0L
                    },
                    onDrag = { change, _ ->
                        val p = change.position
                        val q = change.previousPosition
                        // Turn the finger's movement around the logo's centre into rotation.
                        val d = Math.toDegrees(
                            atan2((p.y - centre.y).toDouble(), (p.x - centre.x).toDouble()) -
                                atan2((q.y - centre.y).toDouble(), (q.x - centre.x).toDouble()),
                        ).toFloat()
                        angle.floatValue += d
                        val at = change.uptimeMillis
                        val dt = (at - lastAt) / 1000f
                        if (lastAt != 0L && dt in 0.001f..0.1f) {
                            // Smoothed, so a jittery finger can't turn a nudge into a rocket.
                            speed.floatValue = speed.floatValue * 0.65f + (d / dt) * 0.35f
                        }
                        lastAt = at
                    },
                    onDragEnd = {
                        speed.floatValue = speed.floatValue.coerceIn(-MAX_SPEED, MAX_SPEED)
                        moving = true // coast, then settle
                    },
                    onDragCancel = { speed.floatValue = 0f },
                )
            }
            .graphicsLayer { rotationZ = angle.floatValue },
    )
}
