package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline vector icons replacing material-icons-extended (~18 MB APK/DEX savings).
 */
object StealthIcons {
    private val fill = SolidColor(Color.Black)

    val TouchApp: ImageVector by lazy {
        vec("TouchApp") {
            path(fill = fill) {
                moveTo(9f, 11.24f); verticalLineTo(7.5f)
                curveTo(9f, 6.12f, 10.12f, 5f, 11.5f, 5f)
                reflectiveCurveTo(14f, 6.12f, 14f, 7.5f)
                verticalLineToRelative(3.74f)
                curveToRelative(1.21f, -0.81f, 2f, -2.18f, 2f, -3.74f)
                curveTo(16f, 5.01f, 13.99f, 3f, 11.5f, 3f)
                reflectiveCurveTo(7f, 5.01f, 7f, 7.5f)
                curveTo(7f, 9.06f, 7.79f, 10.43f, 9f, 11.24f); close()
                moveTo(18.84f, 15.87f)
                lineToRelative(-4.54f, -2.26f)
                curveToRelative(-0.17f, -0.07f, -0.35f, -0.11f, -0.54f, -0.11f)
                horizontalLineTo(13f); verticalLineTo(7.5f)
                curveTo(13f, 6.67f, 12.33f, 6f, 11.5f, 6f)
                reflectiveCurveTo(10f, 6.67f, 10f, 7.5f)
                verticalLineToRelative(10.74f)
                lineToRelative(-3.43f, -0.72f)
                curveToRelative(-0.79f, -0.16f, -1.52f, 0.39f, -1.62f, 1.18f)
                lineToRelative(-0.02f, 0.14f)
                lineToRelative(4.94f, 4.94f)
                curveTo(10.16f, 23.85f, 10.55f, 24f, 10.95f, 24f)
                horizontalLineToRelative(6.79f)
                curveToRelative(0.75f, 0f, 1.38f, -0.55f, 1.49f, -1.29f)
                lineToRelative(0.75f, -5.27f)
                curveTo(20.08f, 16.75f, 19.6f, 16.18f, 18.84f, 15.87f); close()
            }
        }
    }

    val SwapHoriz: ImageVector by lazy {
        vec("SwapHoriz") {
            path(fill = fill) {
                moveTo(6.99f, 11f); lineTo(3f, 15f); lineToRelative(3.99f, 4f); verticalLineToRelative(-3f)
                horizontalLineTo(14f); verticalLineToRelative(-2f); horizontalLineTo(6.99f); verticalLineToRelative(-3f); close()
                moveTo(21f, 9f); lineToRelative(-3.99f, -4f); verticalLineToRelative(3f)
                horizontalLineTo(10f); verticalLineToRelative(2f); horizontalLineToRelative(7.01f); verticalLineToRelative(3f)
                lineTo(21f, 9f); close()
            }
        }
    }

    val CenterFocusStrong: ImageVector by lazy {
        vec("CenterFocusStrong") {
            path(fill = fill) {
                moveTo(12f, 8f); curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
                reflectiveCurveToRelative(1.79f, 4f, 4f, 4f); reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
                reflectiveCurveToRelative(-1.79f, -4f, -4f, -4f); close()
                moveTo(5f, 15f); horizontalLineTo(3f); verticalLineToRelative(4f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(4f); verticalLineToRelative(-2f)
                horizontalLineTo(5f); verticalLineToRelative(-4f); close()
                moveTo(5f, 5f); horizontalLineToRelative(4f); verticalLineTo(3f); horizontalLineTo(5f)
                curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(4f); horizontalLineToRelative(2f)
                verticalLineTo(5f); close()
                moveTo(19f, 3f); horizontalLineToRelative(-4f); verticalLineToRelative(2f); horizontalLineToRelative(4f)
                verticalLineToRelative(4f); horizontalLineToRelative(2f); verticalLineTo(5f)
                curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(19f, 19f); horizontalLineToRelative(-4f); verticalLineToRelative(2f); horizontalLineToRelative(4f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineToRelative(-4f); horizontalLineToRelative(-2f)
                verticalLineToRelative(4f); close()
            }
        }
    }

    val Shield: ImageVector by lazy {
        vec("Shield") {
            path(fill = fill) {
                moveTo(12f, 2f); lineTo(4f, 5f); verticalLineToRelative(6.09f)
                curveToRelative(0f, 5.05f, 3.41f, 9.76f, 8f, 10.91f)
                curveToRelative(4.59f, -1.15f, 8f, -5.86f, 8f, -10.91f); verticalLineTo(5f); close()
            }
        }
    }

    val TurnRight: ImageVector by lazy {
        vec("TurnRight") {
            path(fill = fill) {
                moveTo(17.17f, 11f); lineToRelative(-1.59f, 1.59f); lineTo(17f, 14f); lineToRelative(4f, -4f)
                lineToRelative(-4f, -4f); lineToRelative(-1.41f, 1.41f); lineTo(17.17f, 9f)
                horizontalLineTo(9f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(9f); horizontalLineToRelative(2f); verticalLineToRelative(-9f)
                horizontalLineToRelative(8.17f); close()
            }
        }
    }

    val TurnLeft: ImageVector by lazy {
        vec("TurnLeft") {
            path(fill = fill) {
                moveTo(6.83f, 11f); lineToRelative(1.59f, 1.59f); lineTo(7f, 14f); lineToRelative(-4f, -4f)
                lineToRelative(4f, -4f); lineToRelative(1.41f, 1.41f); lineTo(6.83f, 9f)
                horizontalLineTo(15f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                verticalLineToRelative(9f); horizontalLineToRelative(-2f); verticalLineToRelative(-9f)
                horizontalLineTo(6.83f); close()
            }
        }
    }

    val FilterHdr: ImageVector by lazy {
        vec("FilterHdr") {
            path(fill = fill) {
                moveTo(14f, 6f); lineToRelative(-3.75f, 5f); lineToRelative(2.85f, 3.8f)
                lineToRelative(-1.6f, 1.2f); curveTo(9.81f, 13.75f, 7f, 10f, 7f, 10f)
                lineToRelative(-6f, 8f); horizontalLineToRelative(22f); lineTo(14f, 6f); close()
            }
        }
    }

    val BlurOn: ImageVector by lazy {
        vec("BlurOn") {
            path(fill = fill) {
                // Bomb / dust pouch silhouette with spark dot
                moveTo(14.5f, 6.2f); lineToRelative(1.8f, -1.8f); lineToRelative(1.4f, 1.4f)
                lineToRelative(-1.8f, 1.8f); close()
                moveTo(18.5f, 3.5f); curveToRelative(0.83f, 0f, 1.5f, 0.67f, 1.5f, 1.5f)
                reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
                reflectiveCurveToRelative(-1.5f, -0.67f, -1.5f, -1.5f)
                reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f); close()
                moveTo(11f, 7f); curveToRelative(-3.87f, 0f, -7f, 3.13f, -7f, 7f)
                reflectiveCurveToRelative(3.13f, 7f, 7f, 7f)
                reflectiveCurveToRelative(7f, -3.13f, 7f, -7f)
                reflectiveCurveToRelative(-3.13f, -7f, -7f, -7f); close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        vec("Lock") {
            path(fill = fill, pathFillType = PathFillType.EvenOdd) {
                moveTo(18f, 8f); horizontalLineToRelative(-1f); verticalLineTo(6f)
                curveToRelative(0f, -2.76f, -2.24f, -5f, -5f, -5f)
                reflectiveCurveTo(7f, 3.24f, 7f, 6f); verticalLineToRelative(2f)
                horizontalLineTo(6f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                verticalLineToRelative(10f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                verticalLineTo(10f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
                moveTo(9f, 6f); curveToRelative(0f, -1.66f, 1.34f, -3f, 3f, -3f)
                reflectiveCurveToRelative(3f, 1.34f, 3f, 3f); verticalLineToRelative(2f)
                horizontalLineTo(9f); verticalLineTo(6f); close()
                moveTo(12f, 17f); curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f)
                reflectiveCurveToRelative(0.9f, -2f, 2f, -2f)
                reflectiveCurveToRelative(2f, 0.9f, 2f, 2f)
                reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f); close()
            }
        }
    }

    val AccessibilityNew: ImageVector by lazy {
        vec("AccessibilityNew") {
            path(fill = fill) {
                moveTo(12f, 2f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f); reflectiveCurveToRelative(-2f, -0.9f, -2f, -2f)
                reflectiveCurveToRelative(0.9f, -2f, 2f, -2f); close()
                moveTo(20.5f, 9f); horizontalLineToRelative(-6f); verticalLineToRelative(13f)
                horizontalLineToRelative(-2f); verticalLineToRelative(-6f); horizontalLineToRelative(-1f)
                verticalLineToRelative(6f); horizontalLineToRelative(-2f); verticalLineTo(9f)
                horizontalLineToRelative(-6f); verticalLineTo(7f); horizontalLineToRelative(17f)
                verticalLineToRelative(2f); close()
            }
        }
    }

    val DirectionsRun: ImageVector by lazy {
        vec("DirectionsRun") {
            path(fill = fill) {
                moveTo(13.49f, 5.48f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
                reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); reflectiveCurveToRelative(-2f, 0.9f, -2f, 2f)
                reflectiveCurveToRelative(0.9f, 2f, 2f, 2f); close()
                moveTo(9.89f, 19.38f); lineToRelative(1f, -4.4f); lineToRelative(2.1f, 2f)
                verticalLineToRelative(6f); horizontalLineToRelative(2f); verticalLineToRelative(-7.5f)
                lineToRelative(-2.1f, -2f); lineToRelative(0.6f, -3f)
                curveToRelative(1.3f, 1.5f, 3.3f, 2.5f, 5.5f, 2.5f); verticalLineToRelative(-2f)
                curveToRelative(-1.9f, 0f, -3.5f, -1f, -4.3f, -2.4f); lineToRelative(-1f, -1.6f)
                curveToRelative(-0.4f, -0.6f, -1f, -1f, -1.7f, -1f)
                curveToRelative(-0.3f, 0f, -0.5f, 0.1f, -0.8f, 0.1f); lineToRelative(-5.2f, 2.2f)
                verticalLineToRelative(4.7f); horizontalLineToRelative(2f); verticalLineToRelative(-3.4f)
                lineToRelative(1.8f, -0.7f); lineToRelative(-1.6f, 8.1f); lineToRelative(-4.9f, -1f)
                lineToRelative(-0.4f, 2f); lineToRelative(7f, 1.4f); close()
            }
        }
    }

    val ArrowUpward: ImageVector by lazy {
        vec("ArrowUpward") {
            path(fill = fill) {
                moveTo(4f, 12f); lineToRelative(1.41f, 1.41f); lineTo(11f, 7.83f)
                verticalLineTo(20f); horizontalLineToRelative(2f); verticalLineTo(7.83f)
                lineToRelative(5.58f, 5.59f); lineTo(20f, 12f); lineToRelative(-8f, -8f)
                lineToRelative(-8f, 8f); close()
            }
        }
    }

    val Height: ImageVector by lazy {
        vec("Height") {
            path(fill = fill) {
                moveTo(13f, 6.99f); horizontalLineToRelative(3f); lineTo(12f, 3f)
                lineTo(8f, 6.99f); horizontalLineToRelative(3f); verticalLineToRelative(10.02f)
                horizontalLineTo(8f); lineTo(12f, 21f); lineToRelative(4f, -3.99f)
                horizontalLineToRelative(-3f); close()
            }
        }
    }

    private inline fun vec(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
