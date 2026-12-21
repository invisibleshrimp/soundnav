package se.soundnav.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun Modifier.bottomNavBackdropBlur(height: Dp): Modifier {
    val contentLayer = rememberGraphicsLayer()
    val blurLayer = rememberGraphicsLayer()
    return drawWithCache {
        val radius = 20.dp.toPx()
        val contentSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
        val blurTop = (contentSize.height - height.roundToPx()).coerceAtLeast(0)
        // Sample above the bar so pixels at its top edge can blur into nearby content.
        val sampleTop = (blurTop - (radius * 3).roundToInt()).coerceAtLeast(0)
        val sampleSize = IntSize(contentSize.width, contentSize.height - sampleTop)
        blurLayer.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)

        onDrawWithContent {
            if (blurTop >= contentSize.height || contentSize.width == 0 ||
                !drawContext.canvas.nativeCanvas.isHardwareAccelerated
            ) {
                drawContent()
            } else {
                contentLayer.record(contentSize) { this@onDrawWithContent.drawContent() }
                blurLayer.record(sampleSize) {
                    translate(top = -sampleTop.toFloat()) {
                        drawLayer(contentLayer)
                    }
                }
                clipRect(bottom = blurTop.toFloat()) {
                    drawLayer(contentLayer)
                }
                clipRect(top = blurTop.toFloat()) {
                    translate(top = sampleTop.toFloat()) {
                        drawLayer(blurLayer)
                    }
                }
            }
        }
    }
}
