package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight 24dp Material vector icons for the specific non-core icons used in Noor Social AI.
 * Avoids bundling the ~30 MB `material-icons-extended` DEX library, keeping APK size small,
 * installation fast, and startup/rendering snappy on mobile devices.
 */
object StudioIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private val fillBrush = SolidColor(Color.Black)

    private inline fun ImageVector.Builder.fillPath(crossinline body: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            fill = fillBrush,
            fillAlpha = 1.0f,
            stroke = null,
            strokeAlpha = 1.0f,
            strokeLineWidth = 1.0f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Miter,
            strokeLineMiter = 1.0f,
            pathFillType = PathFillType.NonZero
        ) { body() }
    }

    val Analytics: ImageVector by lazy {
        icon("Analytics") {
            fillPath {
                moveTo(19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(9f, 17f)
                horizontalLineTo(7f)
                verticalLineTo(10f)
                horizontalLineTo(9f)
                verticalLineTo(17f)
                close()
                moveTo(13f, 17f)
                horizontalLineTo(11f)
                verticalLineTo(7f)
                horizontalLineTo(13f)
                verticalLineTo(17f)
                close()
                moveTo(17f, 17f)
                horizontalLineTo(15f)
                verticalLineTo(13f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                close()
            }
        }
    }

    val AutoAwesome: ImageVector by lazy {
        icon("AutoAwesome") {
            fillPath {
                moveTo(19f, 9f)
                lineTo(20.25f, 6.25f)
                lineTo(23f, 5f)
                lineTo(20.25f, 3.75f)
                lineTo(19f, 1f)
                lineTo(17.75f, 3.75f)
                lineTo(15f, 5f)
                lineTo(17.75f, 6.25f)
                lineTo(19f, 9f)
                close()
                moveTo(11.5f, 9.5f)
                lineTo(9f, 4f)
                lineTo(6.5f, 9.5f)
                lineTo(1f, 12f)
                lineTo(6.5f, 14.5f)
                lineTo(9f, 20f)
                lineTo(11.5f, 14.5f)
                lineTo(17f, 12f)
                lineTo(11.5f, 9.5f)
                close()
                moveTo(19f, 15f)
                lineTo(17.75f, 17.75f)
                lineTo(15f, 19f)
                lineTo(17.75f, 20.25f)
                lineTo(19f, 23f)
                lineTo(20.25f, 20.25f)
                lineTo(23f, 19f)
                lineTo(20.25f, 17.75f)
                lineTo(19f, 15f)
                close()
            }
        }
    }

    val Brush: ImageVector by lazy {
        icon("Brush") {
            fillPath {
                moveTo(7f, 14f)
                curveTo(5.34f, 14f, 4f, 15.34f, 4f, 17f)
                curveTo(4f, 18.31f, 2.84f, 19f, 2f, 19f)
                curveTo(2.92f, 20.22f, 4.49f, 21f, 6f, 21f)
                curveTo(8.21f, 21f, 10f, 19.21f, 10f, 17f)
                curveTo(10f, 15.34f, 8.66f, 14f, 7f, 14f)
                close()
                moveTo(20.71f, 4.63f)
                lineTo(19.37f, 3.29f)
                curveTo(18.98f, 2.9f, 18.35f, 2.9f, 17.96f, 3.29f)
                lineTo(9f, 12.25f)
                lineTo(11.75f, 15f)
                lineTo(20.71f, 6.04f)
                curveTo(21.1f, 5.65f, 21.1f, 5.02f, 20.71f, 4.63f)
                close()
            }
        }
    }

    val CalendarMonth: ImageVector by lazy {
        icon("CalendarMonth") {
            fillPath {
                moveTo(19f, 4f)
                horizontalLineTo(18f)
                verticalLineTo(2f)
                horizontalLineTo(16f)
                verticalLineTo(4f)
                horizontalLineTo(8f)
                verticalLineTo(2f)
                horizontalLineTo(6f)
                verticalLineTo(4f)
                horizontalLineTo(5f)
                curveTo(3.89f, 4f, 3.01f, 4.9f, 3.01f, 6f)
                lineTo(3f, 20f)
                curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f)
                horizontalLineTo(19f)
                curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f)
                verticalLineTo(6f)
                curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f)
                close()
                moveTo(19f, 20f)
                horizontalLineTo(5f)
                verticalLineTo(10f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                close()
                moveTo(9f, 14f)
                horizontalLineTo(7f)
                verticalLineTo(12f)
                horizontalLineTo(9f)
                verticalLineTo(14f)
                close()
                moveTo(13f, 14f)
                horizontalLineTo(11f)
                verticalLineTo(12f)
                horizontalLineTo(13f)
                verticalLineTo(14f)
                close()
                moveTo(17f, 14f)
                horizontalLineTo(15f)
                verticalLineTo(12f)
                horizontalLineTo(17f)
                verticalLineTo(14f)
                close()
            }
        }
    }

    val DeleteOutline: ImageVector by lazy {
        icon("DeleteOutline") {
            fillPath {
                moveTo(6f, 19f)
                curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
                horizontalLineTo(16f)
                curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                verticalLineTo(19f)
                close()
                moveTo(8f, 9f)
                horizontalLineTo(16f)
                verticalLineTo(19f)
                horizontalLineTo(8f)
                verticalLineTo(9f)
                close()
                moveTo(15.5f, 4f)
                lineTo(14.5f, 3f)
                horizontalLineTo(9.5f)
                lineTo(8.5f, 4f)
                horizontalLineTo(5f)
                verticalLineTo(6f)
                horizontalLineTo(19f)
                verticalLineTo(4f)
                horizontalLineTo(15.5f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            fillPath {
                moveTo(5f, 20f)
                horizontalLineTo(19f)
                verticalLineTo(18f)
                horizontalLineTo(5f)
                verticalLineTo(20f)
                close()
                moveTo(19f, 9f)
                horizontalLineTo(15f)
                verticalLineTo(3f)
                horizontalLineTo(9f)
                verticalLineTo(9f)
                horizontalLineTo(5f)
                lineTo(12f, 16f)
                lineTo(19f, 9f)
                close()
            }
        }
    }

    val ErrorOutline: ImageVector by lazy {
        icon("ErrorOutline") {
            fillPath {
                moveTo(11f, 15f)
                horizontalLineTo(13f)
                verticalLineTo(17f)
                horizontalLineTo(11f)
                verticalLineTo(15f)
                close()
                moveTo(11f, 7f)
                horizontalLineTo(13f)
                verticalLineTo(13f)
                horizontalLineTo(11f)
                verticalLineTo(7f)
                close()
                moveTo(11.99f, 2f)
                curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.47f, 22f, 11.99f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 11.99f, 2f)
                close()
                moveTo(12f, 20f)
                curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
                curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
                curveTo(16.42f, 4f, 20f, 7.58f, 20f, 12f)
                curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f)
                close()
            }
        }
    }

    val Image: ImageVector by lazy {
        icon("Image") {
            fillPath {
                moveTo(21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                close()
                moveTo(8.5f, 13.5f)
                lineTo(11f, 16.51f)
                lineTo(14.5f, 12f)
                lineTo(19f, 18f)
                horizontalLineTo(5f)
                lineTo(8.5f, 13.5f)
                close()
            }
        }
    }

    val MovieCreation: ImageVector by lazy {
        icon("MovieCreation") {
            fillPath {
                moveTo(18f, 4f)
                lineTo(20f, 8f)
                horizontalLineTo(17f)
                lineTo(15f, 4f)
                horizontalLineTo(13f)
                lineTo(15f, 8f)
                horizontalLineTo(12f)
                lineTo(10f, 4f)
                horizontalLineTo(8f)
                lineTo(10f, 8f)
                horizontalLineTo(7f)
                lineTo(5f, 4f)
                horizontalLineTo(4f)
                curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f)
                lineTo(2f, 18f)
                curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
                horizontalLineTo(20f)
                curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
                verticalLineTo(4f)
                horizontalLineTo(18f)
                close()
            }
        }
    }

    val PauseCircle: ImageVector by lazy {
        icon("PauseCircle") {
            fillPath {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveTo(6.48f, 22f, 12f, 22f)
                reflectiveCurveTo(22f, 17.52f, 22f, 12f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f)
                close()
                moveTo(11f, 16f)
                horizontalLineTo(9f)
                verticalLineTo(8f)
                horizontalLineTo(11f)
                verticalLineTo(16f)
                close()
                moveTo(15f, 16f)
                horizontalLineTo(13f)
                verticalLineTo(8f)
                horizontalLineTo(15f)
                verticalLineTo(16f)
                close()
            }
        }
    }

    val PostAdd: ImageVector by lazy {
        icon("PostAdd") {
            fillPath {
                moveTo(17f, 19.22f)
                horizontalLineTo(5f)
                verticalLineTo(7f)
                horizontalLineTo(12f)
                verticalLineTo(5f)
                horizontalLineTo(5f)
                curveTo(3.9f, 5f, 3f, 5.9f, 3f, 7f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(17f)
                curveTo(18.1f, 21f, 19f, 20.1f, 19f, 19f)
                verticalLineTo(12f)
                horizontalLineTo(17f)
                verticalLineTo(19.22f)
                close()
                moveTo(19f, 2f)
                horizontalLineTo(17f)
                verticalLineTo(5f)
                horizontalLineTo(14f)
                verticalLineTo(7f)
                horizontalLineTo(17f)
                verticalLineTo(10f)
                horizontalLineTo(19f)
                verticalLineTo(7f)
                horizontalLineTo(22f)
                verticalLineTo(5f)
                horizontalLineTo(19f)
                verticalLineTo(2f)
                close()
                moveTo(7f, 9f)
                horizontalLineTo(15f)
                verticalLineTo(11f)
                horizontalLineTo(7f)
                verticalLineTo(9f)
                close()
                moveTo(7f, 12f)
                horizontalLineTo(15f)
                verticalLineTo(14f)
                horizontalLineTo(7f)
                verticalLineTo(12f)
                close()
                moveTo(7f, 15f)
                horizontalLineTo(12f)
                verticalLineTo(17f)
                horizontalLineTo(7f)
                verticalLineTo(15f)
                close()
            }
        }
    }

    val Schedule: ImageVector by lazy {
        icon("Schedule") {
            fillPath {
                moveTo(11.99f, 2f)
                curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveTo(6.47f, 22f, 11.99f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                close()
                moveTo(12f, 20f)
                curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
                reflectiveCurveTo(7.58f, 4f, 12f, 4f)
                reflectiveCurveTo(20f, 7.58f, 20f, 12f)
                reflectiveCurveTo(16.42f, 20f, 12f, 20f)
                close()
                moveTo(12.5f, 7f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                lineTo(16.25f, 16.15f)
                lineTo(17f, 14.92f)
                lineTo(12.5f, 12.25f)
                verticalLineTo(7f)
                close()
            }
        }
    }

    val ScheduleSend: ImageVector by lazy {
        icon("ScheduleSend") {
            fillPath {
                moveTo(16.5f, 12.5f)
                horizontalLineTo(15f)
                verticalLineTo(16.5f)
                lineTo(18.5f, 18.5f)
                lineTo(19.25f, 17.27f)
                lineTo(16.5f, 15.65f)
                verticalLineTo(12.5f)
                close()
                moveTo(16f, 9f)
                lineTo(2f, 3f)
                verticalLineTo(10f)
                lineTo(11f, 12f)
                lineTo(2f, 14f)
                verticalLineTo(21f)
                lineTo(9.28f, 17.88f)
                curveTo(10.17f, 20.3f, 12.48f, 22f, 15.2f, 22f)
                curveTo(18.73f, 22f, 21.6f, 19.13f, 21.6f, 15.6f)
                curveTo(21.6f, 12.31f, 19.12f, 9.59f, 16f, 9f)
                close()
                moveTo(15.2f, 20f)
                curveTo(12.77f, 20f, 10.8f, 18.03f, 10.8f, 15.6f)
                curveTo(10.8f, 13.17f, 12.77f, 11.2f, 15.2f, 11.2f)
                curveTo(17.63f, 11.2f, 19.6f, 13.17f, 19.6f, 15.6f)
                curveTo(19.6f, 18.03f, 17.63f, 20f, 15.2f, 20f)
                close()
            }
        }
    }

    val Security: ImageVector by lazy {
        icon("Security") {
            fillPath {
                moveTo(12f, 1f)
                lineTo(3f, 5f)
                verticalLineTo(11f)
                curveTo(3f, 16.55f, 6.84f, 21.74f, 12f, 23f)
                curveTo(17.16f, 21.74f, 21f, 16.55f, 21f, 11f)
                verticalLineTo(5f)
                lineTo(12f, 1f)
                close()
                moveTo(12f, 11.99f)
                horizontalLineTo(19f)
                curveTo(18.47f, 16.11f, 15.72f, 19.78f, 12f, 20.93f)
                verticalLineTo(12f)
                horizontalLineTo(5f)
                verticalLineTo(6.3f)
                lineTo(12f, 3.19f)
                verticalLineTo(11.99f)
                close()
            }
        }
    }

    val SmartToy: ImageVector by lazy {
        icon("SmartToy") {
            fillPath {
                moveTo(20f, 9f)
                verticalLineTo(7f)
                curveTo(20f, 5.9f, 19.1f, 5f, 18f, 5f)
                horizontalLineTo(15f)
                curveTo(15f, 3.34f, 13.66f, 2f, 12f, 2f)
                reflectiveCurveTo(9f, 3.34f, 9f, 5f)
                horizontalLineTo(6f)
                curveTo(4.9f, 5f, 4f, 5.9f, 4f, 7f)
                verticalLineTo(9f)
                curveTo(2.34f, 9f, 1f, 10.34f, 1f, 12f)
                reflectiveCurveTo(2.34f, 15f, 4f, 15f)
                verticalLineTo(19f)
                curveTo(4f, 20.1f, 4.9f, 21f, 6f, 21f)
                horizontalLineTo(18f)
                curveTo(19.1f, 21f, 20f, 20.1f, 20f, 19f)
                verticalLineTo(15f)
                curveTo(21.66f, 15f, 23f, 13.66f, 23f, 12f)
                reflectiveCurveTo(21.66f, 9f, 20f, 9f)
                close()
                moveTo(9f, 13f)
                curveTo(8.17f, 13f, 7.5f, 12.33f, 7.5f, 11.5f)
                reflectiveCurveTo(8.17f, 10f, 9f, 10f)
                reflectiveCurveTo(10.5f, 10.67f, 10.5f, 11.5f)
                reflectiveCurveTo(9.83f, 13f, 9f, 13f)
                close()
                moveTo(15f, 13f)
                curveTo(14.17f, 13f, 13.5f, 12.33f, 13.5f, 11.5f)
                reflectiveCurveTo(14.17f, 10f, 15f, 10f)
                reflectiveCurveTo(16.5f, 10.67f, 16.5f, 11.5f)
                reflectiveCurveTo(15.83f, 13f, 15f, 13f)
                close()
                moveTo(15f, 17f)
                horizontalLineTo(9f)
                verticalLineTo(15f)
                horizontalLineTo(15f)
                verticalLineTo(17f)
                close()
            }
        }
    }

    val Stop: ImageVector by lazy {
        icon("Stop") {
            fillPath {
                moveTo(6f, 6f)
                horizontalLineTo(18f)
                verticalLineTo(18f)
                horizontalLineTo(6f)
                verticalLineTo(6f)
                close()
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        icon("TrendingUp") {
            fillPath {
                moveTo(16f, 6f)
                lineTo(18.29f, 8.29f)
                lineTo(13.41f, 13.17f)
                lineTo(9.41f, 9.17f)
                lineTo(2f, 16.59f)
                lineTo(3.41f, 18f)
                lineTo(9.41f, 12f)
                lineTo(13.41f, 16f)
                lineTo(19.71f, 9.71f)
                lineTo(22f, 12f)
                verticalLineTo(6f)
                horizontalLineTo(16f)
                close()
            }
        }
    }

    val Verified: ImageVector by lazy {
        icon("Verified") {
            fillPath {
                moveTo(23f, 12f)
                lineTo(20.56f, 9.22f)
                lineTo(20.9f, 5.54f)
                lineTo(17.29f, 4.72f)
                lineTo(15.4f, 1.54f)
                lineTo(12f, 3f)
                lineTo(8.6f, 1.54f)
                lineTo(6.71f, 4.72f)
                lineTo(3.1f, 5.53f)
                lineTo(3.44f, 9.21f)
                lineTo(1f, 12f)
                lineTo(3.44f, 14.78f)
                lineTo(3.1f, 18.47f)
                lineTo(6.71f, 19.29f)
                lineTo(8.6f, 22.47f)
                lineTo(12f, 21f)
                lineTo(15.4f, 22.46f)
                lineTo(17.29f, 19.28f)
                lineTo(20.9f, 18.46f)
                lineTo(20.56f, 14.78f)
                lineTo(23f, 12f)
                close()
                moveTo(10.09f, 16.72f)
                lineTo(6.29f, 12.91f)
                lineTo(7.77f, 11.43f)
                lineTo(10.09f, 13.76f)
                lineTo(15.94f, 7.89f)
                lineTo(17.42f, 9.37f)
                lineTo(10.09f, 16.72f)
                close()
            }
        }
    }

    val ViewCarousel: ImageVector by lazy {
        icon("ViewCarousel") {
            fillPath {
                moveTo(2f, 7f)
                horizontalLineTo(6f)
                verticalLineTo(17f)
                horizontalLineTo(2f)
                verticalLineTo(7f)
                close()
                moveTo(7f, 19f)
                horizontalLineTo(17f)
                verticalLineTo(5f)
                horizontalLineTo(7f)
                verticalLineTo(19f)
                close()
                moveTo(18f, 7f)
                horizontalLineTo(22f)
                verticalLineTo(17f)
                horizontalLineTo(18f)
                verticalLineTo(7f)
                close()
            }
        }
    }

    val WebStories: ImageVector by lazy {
        icon("WebStories") {
            fillPath {
                moveTo(17f, 4f)
                curveTo(18.1f, 4f, 19f, 4.9f, 19f, 6f)
                verticalLineTo(18f)
                curveTo(19f, 19.1f, 18.1f, 20f, 17f, 20f)
                verticalLineTo(4f)
                close()
                moveTo(2f, 4f)
                verticalLineTo(20f)
                curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f)
                horizontalLineTo(13f)
                curveTo(14.1f, 22f, 15f, 21.1f, 15f, 20f)
                verticalLineTo(4f)
                curveTo(15f, 2.9f, 14.1f, 2f, 13f, 2f)
                horizontalLineTo(4f)
                curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
                close()
                moveTo(21f, 6f)
                verticalLineTo(18f)
                curveTo(21.83f, 18f, 22.5f, 17.33f, 22.5f, 16.5f)
                verticalLineTo(7.5f)
                curveTo(22.5f, 6.67f, 21.83f, 6f, 21f, 6f)
                close()
            }
        }
    }
}
