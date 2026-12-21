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

    val HellSweep: ImageVector by lazy {
        vec("HellSweep") {
            path(fill = fill) {
                // Dynamic low crescent sweep kick swoosh + impact spark
                moveTo(12f, 4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
                reflectiveCurveToRelative(0.9f, 2f, 2f, 2f); reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
                reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); close()
                moveTo(15.2f, 9.6f); lineToRelative(-3.4f, -1.2f)
                curveToRelative(-0.8f, -0.3f, -1.7f, 0.1f, -2.1f, 0.8f)
                lineTo(7.4f, 13.5f); lineToRelative(-3.6f, 0.9f); lineToRelative(0.5f, 1.9f)
                lineToRelative(4.7f, -1.2f); lineToRelative(1.6f, -2.9f); lineToRelative(1.4f, 1.8f)
                lineToRelative(6.5f, 1.8f); lineToRelative(0.5f, -1.9f); lineToRelative(-5.2f, -1.5f)
                lineToRelative(-0.6f, -1.0f); lineToRelative(2.6f, 0.9f); close()
                moveTo(3f, 19.2f); curveToRelative(3.6f, 2.0f, 12.6f, 2.2f, 18.0f, -0.4f)
                lineToRelative(-0.9f, -1.7f); curveToRelative(-4.8f, 2.2f, -12.6f, 2.0f, -16.1f, 0.2f); close()
            }
        }
    }

    val Dagger: ImageVector by lazy {
        vec("Dagger") {
            path(fill = fill) {
                // Diagonal sleek rogue blade + crossguard + pommel
                moveTo(20.6f, 3.4f); lineTo(16.2f, 4.3f); lineTo(8.8f, 11.7f)
                lineTo(6.6f, 9.5f); lineTo(5.2f, 10.9f); lineTo(7.4f, 13.1f)
                lineTo(4.0f, 16.5f); lineTo(2.8f, 19.6f); lineTo(4.4f, 21.2f)
                lineTo(7.5f, 20.0f); lineTo(10.9f, 16.6f); lineTo(13.1f, 18.8f)
                lineTo(14.5f, 17.4f); lineTo(12.3f, 15.2f); lineTo(19.7f, 7.8f)
                close()
            }
        }
    }

    val Finisher: ImageVector by lazy {
        vec("Finisher") {
            path(fill = fill) {
                // Crossed plunging twin daggers icon
                moveTo(19.8f, 3.0f); lineTo(16.8f, 3.6f); lineTo(12.0f, 8.4f)
                lineTo(7.2f, 3.6f); lineTo(4.2f, 3.0f); lineTo(4.8f, 6.0f)
                lineTo(9.6f, 10.8f); lineTo(5.8f, 14.6f); lineTo(4.4f, 13.2f)
                lineTo(3.0f, 14.6f); lineTo(5.1f, 16.7f); lineTo(3.2f, 18.6f)
                lineTo(5.4f, 20.8f); lineTo(7.3f, 18.9f); lineTo(9.4f, 21.0f)
                lineTo(10.8f, 19.6f); lineTo(9.4f, 18.2f); lineTo(12.0f, 15.6f)
                lineTo(14.6f, 18.2f); lineTo(13.2f, 19.6f); lineTo(14.6f, 21.0f)
                lineTo(16.7f, 18.9f); lineTo(18.6f, 20.8f); lineTo(20.8f, 18.6f)
                lineTo(18.9f, 16.7f); lineTo(21.0f, 14.6f); lineTo(19.6f, 13.2f)
                lineTo(18.2f, 14.6f); lineTo(14.4f, 10.8f); lineTo(19.2f, 6.0f)
                close()
            }
        }
    }

    val SpinKick: ImageVector by lazy {
        vec("SpinKick") {
            path(fill = fill) {
                // High dynamic martial-arts side kick + curved motion arcs (mockup style)
                moveTo(7.8f, 3.8f); curveToRelative(-1.15f, 0f, -2.05f, 0.9f, -2.05f, 2.05f)
                reflectiveCurveToRelative(0.9f, 2.05f, 2.05f, 2.05f)
                reflectiveCurveToRelative(2.05f, -0.9f, 2.05f, -2.05f)
                reflectiveCurveToRelative(-0.9f, -2.05f, -2.05f, -2.05f); close()
                // Torso, bracing left leg, arms, and extended high kick leg
                moveTo(9.4f, 8.6f); lineToRelative(-3.4f, -0.6f)
                lineToRelative(-2.0f, 3.8f); lineToRelative(1.7f, 0.9f); lineToRelative(1.4f, -2.4f)
                lineToRelative(1.4f, 1.4f); lineToRelative(-2.6f, 8.3f); lineToRelative(2.3f, 0.7f)
                lineToRelative(2.5f, -7.2f); lineToRelative(9.8f, -3.1f)
                curveToRelative(0.8f, -0.25f, 1.2f, -1.05f, 0.95f, -1.8f)
                curveToRelative(-0.25f, -0.75f, -1.05f, -1.15f, -1.85f, -0.9f)
                lineToRelative(-7.9f, 2.3f); lineToRelative(-1.0f, -1.2f)
                lineToRelative(2.8f, -0.9f); lineToRelative(-0.5f, -1.7f); close()
                // Dual curved kick sweep streaks underneath leg
                moveTo(12.2f, 16.0f)
                curveToRelative(3.4f, -0.3f, 6.2f, -2.0f, 7.9f, -4.6f)
                lineToRelative(1.3f, 0.85f)
                curveToRelative(-1.95f, 3.05f, -5.2f, 5.05f, -9.05f, 5.45f); close()
                moveTo(12.8f, 19.2f)
                curveToRelative(2.8f, -0.25f, 5.15f, -1.55f, 6.65f, -3.65f)
                lineToRelative(1.1f, 0.75f)
                curveToRelative(-1.7f, 2.45f, -4.45f, 3.95f, -7.6f, 4.25f); close()
            }
        }
    }

    val DustPouch: ImageVector by lazy {
        vec("DustPouch") {
            path(fill = fill, pathFillType = PathFillType.EvenOdd) {
                // Drawstring tied leather dust pouch silhouette matching left-side mockup icon
                moveTo(9.2f, 3.6f); lineTo(14.8f, 3.6f); lineTo(13.8f, 6.8f); lineTo(10.2f, 6.8f); close()
                moveTo(9.6f, 7.6f); horizontalLineToRelative(4.8f); verticalLineToRelative(1.2f)
                horizontalLineTo(9.6f); close()
                moveTo(9.5f, 9.5f); horizontalLineToRelative(5.0f)
                curveToRelative(2.9f, 1.3f, 4.5f, 3.9f, 4.5f, 6.6f)
                curveToRelative(0f, 3.1f, -2.6f, 4.9f, -7.0f, 4.9f)
                reflectiveCurveToRelative(-7.0f, -1.8f, -7.0f, -4.9f)
                curveToRelative(0f, -2.7f, 1.6f, -5.3f, 4.5f, -6.6f); close()
                // Subtle cord highlight knot cutout
                moveTo(11.3f, 12.2f); horizontalLineToRelative(1.4f); verticalLineToRelative(2.8f)
                horizontalLineToRelative(-1.4f); close()
            }
        }
    }

    val CrossedBlades: ImageVector by lazy {
        vec("CrossedBlades") {
            path(fill = fill) {
                // First sword (bottom-left hilt to top-right tip)
                moveTo(19.6f, 3.4f); lineTo(15.6f, 4.4f); lineTo(8.5f, 11.5f)
                lineTo(6.6f, 9.6f); lineTo(5.2f, 11.0f); lineTo(7.1f, 12.9f)
                lineTo(3.8f, 16.2f); lineTo(2.9f, 19.3f); lineTo(4.7f, 21.1f)
                lineTo(7.8f, 20.2f); lineTo(11.1f, 16.9f); lineTo(13.0f, 18.8f)
                lineTo(14.4f, 17.4f); lineTo(12.5f, 15.5f); lineTo(19.6f, 8.4f); close()
                // Second sword (bottom-right hilt to top-left tip)
                moveTo(4.4f, 3.4f); lineTo(8.4f, 4.4f); lineTo(15.5f, 11.5f)
                lineTo(17.4f, 9.6f); lineTo(18.8f, 11.0f); lineTo(16.9f, 12.9f)
                lineTo(20.2f, 16.2f); lineTo(21.1f, 19.3f); lineTo(19.3f, 21.1f)
                lineTo(16.2f, 20.2f); lineTo(12.9f, 16.9f); lineTo(11.0f, 18.8f)
                lineTo(9.6f, 17.4f); lineTo(11.5f, 15.5f); lineTo(4.4f, 8.4f); close()
            }
        }
    }

    val WallLean: ImageVector by lazy {
        vec("WallLean") {
            path(fill = fill, pathFillType = PathFillType.EvenOdd) {
                // Standing figure leaning hand against notched vertical stone wall (mockup style)
                moveTo(7.4f, 3.6f); curveToRelative(-1.05f, 0f, -1.9f, 0.85f, -1.9f, 1.9f)
                reflectiveCurveToRelative(0.85f, 1.9f, 1.9f, 1.9f)
                reflectiveCurveToRelative(1.9f, -0.85f, 1.9f, -1.9f)
                reflectiveCurveToRelative(-0.85f, -1.9f, -1.9f, -1.9f); close()
                moveTo(7.4f, 8.2f); lineToRelative(5.6f, 0.6f); verticalLineToRelative(2.1f)
                lineToRelative(-3.4f, -0.2f); verticalLineToRelative(4.2f)
                lineToRelative(1.6f, 5.4f); lineToRelative(-2.0f, 0.5f)
                lineToRelative(-1.4f, -4.4f); lineToRelative(-1.4f, 4.4f); lineToRelative(-2.0f, -0.5f)
                lineToRelative(1.6f, -5.4f); verticalLineToRelative(-5.1f)
                curveToRelative(0f, -0.9f, 0.6f, -1.6f, 1.4f, -1.6f); close()
                // Notched wall column on right
                moveTo(14.5f, 3.2f); horizontalLineToRelative(3.6f); verticalLineToRelative(17.6f)
                horizontalLineToRelative(-3.6f); close()
                moveTo(15.6f, 5.8f); horizontalLineToRelative(2.5f); verticalLineToRelative(1.5f)
                horizontalLineToRelative(-2.5f); close()
                moveTo(15.6f, 10.6f); horizontalLineToRelative(2.5f); verticalLineToRelative(1.5f)
                horizontalLineToRelative(-2.5f); close()
                moveTo(15.6f, 15.4f); horizontalLineToRelative(2.5f); verticalLineToRelative(1.5f)
                horizontalLineToRelative(-2.5f); close()
            }
        }
    }

    val CrouchStealth: ImageVector by lazy {
        vec("CrouchStealth") {
            path(fill = fill) {
                // Crouching stealth figure silhouette matching bottom-left medallion
                moveTo(9.0f, 4.2f); curveToRelative(-1.05f, 0f, -1.9f, 0.85f, -1.9f, 1.9f)
                reflectiveCurveToRelative(0.85f, 1.9f, 1.9f, 1.9f)
                reflectiveCurveToRelative(1.9f, -0.85f, 1.9f, -1.9f)
                reflectiveCurveToRelative(-0.85f, -1.9f, -1.9f, -1.9f); close()
                moveTo(10.6f, 8.8f); lineToRelative(-3.2f, 0.4f)
                curveToRelative(-0.7f, 0.1f, -1.3f, 0.6f, -1.5f, 1.3f)
                lineToRelative(-1.1f, 3.5f); lineToRelative(1.8f, 0.6f)
                lineToRelative(0.8f, -2.3f); lineToRelative(1.0f, 0.5f)
                lineToRelative(-2.3f, 4.0f); lineToRelative(1.2f, 3.8f); lineToRelative(2.0f, -0.6f)
                lineToRelative(-0.9f, -2.7f); lineToRelative(2.2f, -2.8f)
                lineToRelative(2.4f, 1.5f); lineToRelative(-0.8f, 4.3f); lineToRelative(2.0f, 0.4f)
                lineToRelative(1.1f, -5.6f); lineToRelative(-3.2f, -2.2f)
                lineToRelative(2.3f, -1.4f); lineToRelative(-0.9f, -1.6f)
                lineToRelative(-2.9f, 1.4f); close()
                // Subtle low crouch stance bar beneath
                moveTo(16.6f, 12.2f); lineToRelative(2.2f, -2.8f); lineToRelative(2.2f, 2.8f)
                horizontalLineToRelative(-1.3f); verticalLineToRelative(6.8f); horizontalLineToRelative(-1.8f)
                verticalLineToRelative(-6.8f); close()
            }
        }
    }

    val DustThrow: ImageVector by lazy {
        vec("DustThrow") {
            path(fill = fill) {
                // Open thrusting hand on bottom-left casting billowing sand arcs forward
                moveTo(3.2f, 16.5f); lineToRelative(3.6f, -2.8f); lineToRelative(2.8f, -0.6f)
                lineToRelative(1.2f, 1.2f); lineToRelative(-2.4f, 1.5f); lineToRelative(1.6f, 1.1f)
                lineToRelative(-2.2f, 1.8f); lineToRelative(-3.4f, 0.4f); close()
                // Sweeping forward dust plume gusts
                moveTo(11.4f, 11.2f); curveToRelative(2.8f, -2.4f, 6.2f, -3.4f, 9.4f, -3.0f)
                lineToRelative(-0.5f, 1.8f); curveToRelative(-2.6f, -0.2f, -5.2f, 0.6f, -7.6f, 2.5f); close()
                moveTo(12.2f, 14.4f); curveToRelative(2.4f, -1.0f, 5.2f, -1.0f, 8.2f, -0.2f)
                lineToRelative(-0.4f, 1.8f); curveToRelative(-2.4f, -0.6f, -4.6f, -0.6f, -6.8f, 0.2f); close()
                // Scattered sand motes
                moveTo(14.5f, 6.2f); curveToRelative(-0.7f, 0f, -1.2f, 0.5f, -1.2f, 1.2f)
                reflectiveCurveToRelative(0.5f, 1.2f, 1.2f, 1.2f); reflectiveCurveToRelative(1.2f, -0.5f, 1.2f, -1.2f)
                reflectiveCurveToRelative(-0.5f, -1.2f, -1.2f, -1.2f); close()
                moveTo(19.2f, 18.0f); curveToRelative(-0.7f, 0f, -1.2f, 0.5f, -1.2f, 1.2f)
                reflectiveCurveToRelative(0.5f, 1.2f, 1.2f, 1.2f); reflectiveCurveToRelative(1.2f, -0.5f, 1.2f, -1.2f)
                reflectiveCurveToRelative(-0.5f, -1.2f, -1.2f, -1.2f); close()
                moveTo(17.8f, 4.2f); curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1.0f)
                reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f); reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f); close()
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
