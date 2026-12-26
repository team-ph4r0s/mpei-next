@file:Suppress("MagicNumber", "ObjectPropertyNaming", "TooManyFunctions")

package kekmech.ru.ui_icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Unified 24dp rounded-stroke engineering vector icons for MPEI.Hub.
 *
 * All icons are pure Compose [ImageVector] definitions built on a 24x24 viewport
 * with uniform 1.85dp rounded strokes so they render identically on Android and iOS
 * with zero resource-loading or font-glyph dependencies.
 */
public object MpeiIcons {

    // -------------------------------------------------------------------------
    // Navigation tabs
    // -------------------------------------------------------------------------

    private var _home: ImageVector? = null
    public val Home: ImageVector
        get() = _home ?: mpeiIcon("Home") {
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(11.05f, 3.85f)
                quadTo(12f, 3.05f, 12.95f, 3.85f)
                lineTo(21f, 10.5f)

                moveTo(5.5f, 9.5f)
                lineTo(5.5f, 18.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 7.5f, y1 = 20.5f)
                lineTo(16.5f, 20.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.5f, y1 = 18.5f)
                lineTo(18.5f, 9.5f)

                moveTo(9.5f, 20.5f)
                lineTo(9.5f, 14.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 11f, y1 = 13f)
                lineTo(13f, 13f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 14.5f, y1 = 14.5f)
                lineTo(14.5f, 20.5f)
            }
        }.also { _home = it }

    private var _schedule: ImageVector? = null
    public val Schedule: ImageVector
        get() = _schedule ?: mpeiIcon("Schedule") {
            strokePath {
                roundedRect(3.5f, 4.5f, 20.5f, 20f, 2.5f)
                segment(8f, 3f, 8f, 6f)
                segment(16f, 3f, 16f, 6f)
                segment(3.5f, 9.5f, 20.5f, 9.5f)
                segment(7.5f, 13.5f, 13.5f, 13.5f)
                segment(7.5f, 16.5f, 16.5f, 16.5f)
            }
        }.also { _schedule = it }

    private var _bars: ImageVector? = null
    public val Bars: ImageVector
        get() = _bars ?: mpeiIcon("Bars") {
            strokePath {
                roundedRect(4.2f, 12.5f, 7.6f, 19.5f, 0.9f)
                roundedRect(10.3f, 5.5f, 13.7f, 19.5f, 0.9f)
                roundedRect(16.4f, 9.5f, 19.8f, 19.5f, 0.9f)
                segment(3.5f, 19.5f, 20.5f, 19.5f)
            }
        }.also { _bars = it }

    private var _map: ImageVector? = null
    public val Map: ImageVector
        get() = _map ?: mpeiIcon("Map") {
            strokePath {
                moveTo(3.5f, 6.5f)
                lineTo(9f, 4f)
                lineTo(15f, 6.5f)
                lineTo(20.5f, 4f)
                lineTo(20.5f, 17.5f)
                lineTo(15f, 20f)
                lineTo(9f, 17.5f)
                lineTo(3.5f, 20f)
                close()
                segment(9f, 4f, 9f, 17.5f)
                segment(15f, 6.5f, 15f, 20f)
            }
        }.also { _map = it }

    private var _profile: ImageVector? = null
    public val Profile: ImageVector
        get() = _profile ?: mpeiIcon("Profile") {
            strokePath {
                circle(12f, 12f, 9f)
                circle(12f, 9.8f, 2.8f)
                moveTo(6.4f, 18.95f)
                arcTo(5.6f, 4.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17.6f, y1 = 18.95f)
            }
        }.also { _profile = it }

    // -------------------------------------------------------------------------
    // Actions
    // -------------------------------------------------------------------------

    private var _search: ImageVector? = null
    public val Search: ImageVector
        get() = _search ?: mpeiIcon("Search") {
            strokePath {
                circle(11f, 11f, 6.5f)
                segment(15.6f, 15.6f, 20f, 20f)
            }
        }.also { _search = it }

    private var _back: ImageVector? = null
    public val Back: ImageVector
        get() = _back ?: mpeiIcon("Back") {
            strokePath {
                segment(19.5f, 12f, 5f, 12f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }.also { _back = it }

    private var _close: ImageVector? = null
    public val Close: ImageVector
        get() = _close ?: mpeiIcon("Close") {
            strokePath {
                segment(6f, 6f, 18f, 18f)
                segment(18f, 6f, 6f, 18f)
            }
        }.also { _close = it }

    private var _add: ImageVector? = null
    public val Add: ImageVector
        get() = _add ?: mpeiIcon("Add") {
            strokePath {
                segment(12f, 5f, 12f, 19f)
                segment(5f, 12f, 19f, 12f)
            }
        }.also { _add = it }

    private var _edit: ImageVector? = null
    public val Edit: ImageVector
        get() = _edit ?: mpeiIcon("Edit") {
            strokePath {
                moveTo(16.3f, 4.3f)
                arcTo(2.12f, 2.12f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19.3f, y1 = 7.3f)
                lineTo(8.5f, 18.1f)
                lineTo(4.2f, 19.4f)
                lineTo(5.5f, 15.1f)
                close()
                segment(14.3f, 6.3f, 17.3f, 9.3f)
            }
        }.also { _edit = it }

    private var _delete: ImageVector? = null
    public val Delete: ImageVector
        get() = _delete ?: mpeiIcon("Delete") {
            strokePath {
                segment(4.5f, 7f, 19.5f, 7f)
                moveTo(9f, 7f)
                lineTo(9f, 5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 10.5f, y1 = 3.5f)
                lineTo(13.5f, 3.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 15f, y1 = 5f)
                lineTo(15f, 7f)

                moveTo(6.5f, 7f)
                lineTo(7.4f, 18.6f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 9.4f, y1 = 20.5f)
                lineTo(14.6f, 20.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 16.6f, y1 = 18.6f)
                lineTo(17.5f, 7f)

                segment(10.2f, 11f, 10.5f, 16.5f)
                segment(13.8f, 11f, 13.5f, 16.5f)
            }
        }.also { _delete = it }

    private var _share: ImageVector? = null
    public val Share: ImageVector
        get() = _share ?: mpeiIcon("Share") {
            strokePath {
                circle(17.5f, 6f, 2.5f)
                circle(6.5f, 12f, 2.5f)
                circle(17.5f, 18f, 2.5f)
                segment(8.7f, 10.8f, 15.3f, 7.2f)
                segment(8.7f, 13.2f, 15.3f, 16.8f)
            }
        }.also { _share = it }

    private var _refresh: ImageVector? = null
    public val Refresh: ImageVector
        get() = _refresh ?: mpeiIcon("Refresh") {
            strokePath {
                moveTo(19.3f, 13.8f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 17.3f, y1 = 6.7f)
                moveTo(17.3f, 3.2f)
                lineTo(17.3f, 6.7f)
                lineTo(13.8f, 6.7f)
            }
        }.also { _refresh = it }

    private var _download: ImageVector? = null
    public val Download: ImageVector
        get() = _download ?: mpeiIcon("Download") {
            strokePath {
                segment(12f, 4f, 12f, 14.5f)
                moveTo(7.5f, 10.5f)
                lineTo(12f, 15f)
                lineTo(16.5f, 10.5f)

                moveTo(4.5f, 15.5f)
                lineTo(4.5f, 17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 6.5f, y1 = 19.5f)
                lineTo(17.5f, 19.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 19.5f, y1 = 17.5f)
                lineTo(19.5f, 15.5f)
            }
        }.also { _download = it }

    private var _qrCode: ImageVector? = null
    public val QrCode: ImageVector
        get() = _qrCode ?: mpeiIcon("QrCode") {
            strokePath {
                roundedRect(3.5f, 3.5f, 10f, 10f, 1.2f)
                roundedRect(14f, 3.5f, 20.5f, 10f, 1.2f)
                roundedRect(3.5f, 14f, 10f, 20.5f, 1.2f)
                moveTo(14f, 17.5f)
                lineTo(14f, 14f)
                lineTo(17.5f, 14f)
                moveTo(20.5f, 16.5f)
                lineTo(20.5f, 20.5f)
                lineTo(16.5f, 20.5f)
            }
            fillPath {
                circle(6.75f, 6.75f, 1.1f)
                circle(17.25f, 6.75f, 1.1f)
                circle(6.75f, 17.25f, 1.1f)
                circle(17.25f, 17.25f, 1f)
            }
        }.also { _qrCode = it }

    private var _filter: ImageVector? = null
    public val Filter: ImageVector
        get() = _filter ?: mpeiIcon("Filter") {
            strokePath {
                moveTo(4f, 5f)
                lineTo(20f, 5f)
                lineTo(14f, 12.5f)
                lineTo(14f, 19f)
                lineTo(10f, 17f)
                lineTo(10f, 12.5f)
                close()
            }
        }.also { _filter = it }

    private var _check: ImageVector? = null
    public val Check: ImageVector
        get() = _check ?: mpeiIcon("Check") {
            strokePath {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17.3f)
                lineTo(19f, 7.5f)
            }
        }.also { _check = it }

    private var _chevronRight: ImageVector? = null
    public val ChevronRight: ImageVector
        get() = _chevronRight ?: mpeiIcon("ChevronRight") {
            strokePath {
                moveTo(9.5f, 6f)
                lineTo(15.5f, 12f)
                lineTo(9.5f, 18f)
            }
        }.also { _chevronRight = it }

    private var _chevronDown: ImageVector? = null
    public val ChevronDown: ImageVector
        get() = _chevronDown ?: mpeiIcon("ChevronDown") {
            strokePath {
                moveTo(6f, 9.5f)
                lineTo(12f, 15.5f)
                lineTo(18f, 9.5f)
            }
        }.also { _chevronDown = it }

    private var _externalLink: ImageVector? = null
    public val ExternalLink: ImageVector
        get() = _externalLink ?: mpeiIcon("ExternalLink") {
            strokePath {
                moveTo(11f, 5.5f)
                lineTo(6.5f, 5.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 4.5f, y1 = 7.5f)
                lineTo(4.5f, 17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 6.5f, y1 = 19.5f)
                lineTo(16.5f, 19.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 18.5f, y1 = 17.5f)
                lineTo(18.5f, 13f)

                segment(11f, 13f, 19.5f, 4.5f)
                moveTo(14.5f, 4.5f)
                lineTo(19.5f, 4.5f)
                lineTo(19.5f, 9.5f)
            }
        }.also { _externalLink = it }

    private var _copy: ImageVector? = null
    public val Copy: ImageVector
        get() = _copy ?: mpeiIcon("Copy") {
            strokePath {
                roundedRect(9f, 9f, 20f, 20f, 2f)
                moveTo(15f, 9f)
                lineTo(15f, 6f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 13f, y1 = 4f)
                lineTo(6f, 4f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 4f, y1 = 6f)
                lineTo(4f, 13f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 6f, y1 = 15f)
                lineTo(9f, 15f)
            }
        }.also { _copy = it }

    // -------------------------------------------------------------------------
    // Domain & Status
    // -------------------------------------------------------------------------

    private var _calendar: ImageVector? = null
    public val Calendar: ImageVector
        get() = _calendar ?: mpeiIcon("Calendar") {
            strokePath {
                roundedRect(3.5f, 4.5f, 20.5f, 20f, 2.5f)
                segment(8f, 3f, 8f, 6f)
                segment(16f, 3f, 16f, 6f)
                segment(3.5f, 9.5f, 20.5f, 9.5f)
            }
            fillPath {
                circle(8f, 13.5f, 0.9f)
                circle(12f, 13.5f, 0.9f)
                circle(16f, 13.5f, 0.9f)
                circle(8f, 16.8f, 0.9f)
                circle(12f, 16.8f, 0.9f)
                circle(16f, 16.8f, 0.9f)
            }
        }.also { _calendar = it }

    private var _room: ImageVector? = null
    public val Room: ImageVector
        get() = _room ?: mpeiIcon("Room") {
            strokePath {
                segment(3.5f, 20f, 20.5f, 20f)
                moveTo(6.5f, 20f)
                lineTo(6.5f, 5.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8.5f, y1 = 3.5f)
                lineTo(15.5f, 3.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17.5f, y1 = 5.5f)
                lineTo(17.5f, 20f)
            }
            fillPath {
                circle(14f, 12.2f, 1f)
            }
        }.also { _room = it }

    private var _building: ImageVector? = null
    public val Building: ImageVector
        get() = _building ?: mpeiIcon("Building") {
            strokePath {
                segment(3f, 20f, 21f, 20f)
                moveTo(5.5f, 20f)
                lineTo(5.5f, 5.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 7.5f, y1 = 3.5f)
                lineTo(16.5f, 3.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 18.5f, y1 = 5.5f)
                lineTo(18.5f, 20f)

                moveTo(9.8f, 20f)
                lineTo(9.8f, 16.2f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 10.8f, y1 = 15.2f)
                lineTo(13.2f, 15.2f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 14.2f, y1 = 16.2f)
                lineTo(14.2f, 20f)

                segment(9.2f, 7.8f, 10.6f, 7.8f)
                segment(13.4f, 7.8f, 14.8f, 7.8f)
                segment(9.2f, 11.4f, 10.6f, 11.4f)
                segment(13.4f, 11.4f, 14.8f, 11.4f)
            }
        }.also { _building = it }

    private var _clock: ImageVector? = null
    public val Clock: ImageVector
        get() = _clock ?: mpeiIcon("Clock") {
            strokePath {
                circle(12f, 12f, 8.8f)
                moveTo(12f, 7f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }.also { _clock = it }

    private var _person: ImageVector? = null
    public val Person: ImageVector
        get() = _person ?: mpeiIcon("Person") {
            strokePath {
                circle(12f, 8f, 3.6f)
                moveTo(5f, 19.5f)
                lineTo(5f, 18.2f)
                arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 9.2f, y1 = 14f)
                lineTo(14.8f, 14f)
                arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19f, y1 = 18.2f)
                lineTo(19f, 19.5f)
            }
        }.also { _person = it }

    private var _key: ImageVector? = null
    public val Key: ImageVector
        get() = _key ?: mpeiIcon("Key") {
            strokePath {
                circle(7.7f, 15.4f, 3.6f)
                moveTo(10.25f, 12.85f)
                lineTo(18.1f, 5f)
                lineTo(20.1f, 7f)
                segment(15.2f, 7.9f, 17f, 9.7f)
            }
        }.also { _key = it }

    private var _mail: ImageVector? = null
    public val Mail: ImageVector
        get() = _mail ?: mpeiIcon("Mail") {
            strokePath {
                roundedRect(3.5f, 5.5f, 20.5f, 18.5f, 2.2f)
                moveTo(3.5f, 7.7f)
                lineTo(12f, 12.8f)
                lineTo(20.5f, 7.7f)
            }
        }.also { _mail = it }

    private var _group: ImageVector? = null
    public val Group: ImageVector
        get() = _group ?: mpeiIcon("Group") {
            strokePath {
                circle(9.2f, 8.2f, 3.1f)
                moveTo(3.5f, 19.2f)
                lineTo(3.5f, 17.8f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 7f, y1 = 14.3f)
                lineTo(11.4f, 14.3f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 14.9f, y1 = 17.8f)
                lineTo(14.9f, 19.2f)

                moveTo(15.2f, 5.8f)
                arcTo(2.7f, 2.7f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 15.2f, y1 = 11.2f)
                moveTo(17.5f, 14.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 20.5f, y1 = 17.5f)
                lineTo(20.5f, 19.2f)
            }
        }.also { _group = it }

    private var _bookmark: ImageVector? = null
    public val Bookmark: ImageVector
        get() = _bookmark ?: mpeiIcon("Bookmark") {
            strokePath {
                moveTo(6.5f, 5.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8.5f, y1 = 3.5f)
                lineTo(15.5f, 3.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17.5f, y1 = 5.5f)
                lineTo(17.5f, 20.2f)
                lineTo(12f, 16.4f)
                lineTo(6.5f, 20.2f)
                close()
            }
        }.also { _bookmark = it }

    private var _note: ImageVector? = null
    public val Note: ImageVector
        get() = _note ?: mpeiIcon("Note") {
            strokePath {
                roundedRect(4.5f, 3.5f, 19.5f, 20.5f, 2.2f)
                segment(8.5f, 8.5f, 15.5f, 8.5f)
                segment(8.5f, 12.2f, 15.5f, 12.2f)
                segment(8.5f, 15.9f, 12.5f, 15.9f)
            }
        }.also { _note = it }

    private var _info: ImageVector? = null
    public val Info: ImageVector
        get() = _info ?: mpeiIcon("Info") {
            strokePath {
                circle(12f, 12f, 8.8f)
                segment(12f, 11.2f, 12f, 16.2f)
            }
            fillPath {
                circle(12f, 7.8f, 1.05f)
            }
        }.also { _info = it }

    private var _warning: ImageVector? = null
    public val Warning: ImageVector
        get() = _warning ?: mpeiIcon("Warning") {
            strokePath {
                moveTo(10.35f, 4.6f)
                arcTo(1.9f, 1.9f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 13.65f, y1 = 4.6f)
                lineTo(20.6f, 16.8f)
                arcTo(1.9f, 1.9f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 18.95f, y1 = 19.6f)
                lineTo(5.05f, 19.6f)
                arcTo(1.9f, 1.9f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 3.4f, y1 = 16.8f)
                close()
                segment(12f, 9.2f, 12f, 13.4f)
            }
            fillPath {
                circle(12f, 16.3f, 1f)
            }
        }.also { _warning = it }

    private var _error: ImageVector? = null
    public val Error: ImageVector
        get() = _error ?: mpeiIcon("Error") {
            strokePath {
                circle(12f, 12f, 8.8f)
                segment(9f, 9f, 15f, 15f)
                segment(15f, 9f, 9f, 15f)
            }
        }.also { _error = it }

    private var _success: ImageVector? = null
    public val Success: ImageVector
        get() = _success ?: mpeiIcon("Success") {
            strokePath {
                circle(12f, 12f, 8.8f)
                moveTo(8.3f, 12.2f)
                lineTo(10.8f, 14.7f)
                lineTo(15.8f, 9.5f)
            }
        }.also { _success = it }

    private var _settings: ImageVector? = null
    public val Settings: ImageVector
        get() = _settings ?: mpeiIcon("Settings") {
            strokePath {
                circle(12f, 12f, 3.1f)
                // 8-tooth precision gear contour centered at (12, 12)
                moveTo(10.45f, 5.28f)
                lineTo(10.58f, 3.01f)
                lineTo(13.42f, 3.01f)
                lineTo(13.55f, 5.28f)
                lineTo(15.66f, 6.15f)
                lineTo(17.35f, 4.64f)
                lineTo(19.36f, 6.65f)
                lineTo(17.85f, 8.34f)
                lineTo(18.72f, 10.45f)
                lineTo(20.99f, 10.58f)
                lineTo(20.99f, 13.42f)
                lineTo(18.72f, 13.55f)
                lineTo(17.85f, 15.66f)
                lineTo(19.36f, 17.35f)
                lineTo(17.35f, 19.36f)
                lineTo(15.66f, 17.85f)
                lineTo(13.55f, 18.72f)
                lineTo(13.42f, 20.99f)
                lineTo(10.58f, 20.99f)
                lineTo(10.45f, 18.72f)
                lineTo(8.34f, 17.85f)
                lineTo(6.65f, 19.36f)
                lineTo(4.64f, 17.35f)
                lineTo(6.15f, 15.66f)
                lineTo(5.28f, 13.55f)
                lineTo(3.01f, 13.42f)
                lineTo(3.01f, 10.58f)
                lineTo(5.28f, 10.45f)
                lineTo(6.15f, 8.34f)
                lineTo(4.64f, 6.65f)
                lineTo(6.65f, 4.64f)
                lineTo(8.34f, 6.15f)
                close()
            }
        }.also { _settings = it }

    private var _logout: ImageVector? = null
    public val Logout: ImageVector
        get() = _logout ?: mpeiIcon("Logout") {
            strokePath {
                moveTo(10f, 4.5f)
                lineTo(6.5f, 4.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 4.5f, y1 = 6.5f)
                lineTo(4.5f, 17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, x1 = 6.5f, y1 = 19.5f)
                lineTo(10f, 19.5f)

                segment(9.5f, 12f, 19.5f, 12f)
                moveTo(15.5f, 8f)
                lineTo(19.5f, 12f)
                lineTo(15.5f, 16f)
            }
        }.also { _logout = it }

    private var _sun: ImageVector? = null
    public val Sun: ImageVector
        get() = _sun ?: mpeiIcon("Sun") {
            strokePath {
                circle(12f, 12f, 4f)
                segment(12f, 2.8f, 12f, 5.2f)
                segment(12f, 18.8f, 12f, 21.2f)
                segment(2.8f, 12f, 5.2f, 12f)
                segment(18.8f, 12f, 21.2f, 12f)
                segment(5.5f, 5.5f, 7.2f, 7.2f)
                segment(18.5f, 5.5f, 16.8f, 7.2f)
                segment(5.5f, 18.5f, 7.2f, 16.8f)
                segment(18.5f, 18.5f, 16.8f, 16.8f)
            }
        }.also { _sun = it }

    private var _moon: ImageVector? = null
    public val Moon: ImageVector
        get() = _moon ?: mpeiIcon("Moon") {
            strokePath {
                moveTo(10.5f, 3.94f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = 20.06f, y1 = 13.5f)
                arcTo(6.8f, 6.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 10.5f, y1 = 3.94f)
                close()
            }
        }.also { _moon = it }

    private var _oled: ImageVector? = null
    public val Oled: ImageVector
        get() = _oled ?: mpeiIcon("Oled") {
            strokePath {
                circle(12f, 12f, 8.8f)
            }
            fillPath {
                moveTo(12f, 3.2f)
                arcTo(8.8f, 8.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 12f, y1 = 20.8f)
                close()
            }
        }.also { _oled = it }

    private var _visibility: ImageVector? = null
    public val Visibility: ImageVector
        get() = _visibility ?: mpeiIcon("Visibility") {
            strokePath {
                moveTo(2.8f, 12f)
                quadTo(12f, 3.2f, 21.2f, 12f)
                quadTo(12f, 20.8f, 2.8f, 12f)
                close()
                circle(12f, 12f, 2.8f)
            }
        }.also { _visibility = it }

    private var _visibilityOff: ImageVector? = null
    public val VisibilityOff: ImageVector
        get() = _visibilityOff ?: mpeiIcon("VisibilityOff") {
            strokePath {
                moveTo(2.8f, 12f)
                quadTo(4.59f, 10.28f, 6.39f, 9.24f)
                moveTo(10.55f, 7.71f)
                quadTo(15.87f, 6.9f, 21.2f, 12f)

                moveTo(2.8f, 12f)
                quadTo(8.13f, 17.1f, 13.45f, 16.29f)
                moveTo(17.61f, 14.76f)
                quadTo(19.41f, 13.72f, 21.2f, 12f)

                moveTo(12f, 14.8f)
                arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 9.2f, y1 = 12f)

                segment(4f, 4f, 20f, 20f)
            }
        }.also { _visibilityOff = it }

    private var _wifiOff: ImageVector? = null
    public val WifiOff: ImageVector
        get() = _wifiOff ?: mpeiIcon("WifiOff") {
            strokePath {
                moveTo(2.23f, 10.87f)
                arcTo(12.4f, 12.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 5.25f, y1 = 8.1f)
                moveTo(9.42f, 6.37f)
                arcTo(12.4f, 12.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 21.77f, y1 = 10.87f)

                moveTo(5.57f, 13.1f)
                arcTo(8.4f, 8.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 8.19f, y1 = 11.02f)
                moveTo(13.02f, 10.16f)
                arcTo(8.4f, 8.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 18.43f, y1 = 13.1f)

                moveTo(8.75f, 15.25f)
                arcTo(4.6f, 4.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 11.12f, y1 = 13.98f)

                segment(4f, 4f, 20f, 20f)
            }
            fillPath {
                circle(12f, 18.5f, 1.15f)
            }
        }.also { _wifiOff = it }

    private var _location: ImageVector? = null
    public val Location: ImageVector
        get() = _location ?: mpeiIcon("Location") {
            strokePath {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 5.2f, 14.7f, 5.2f, 9.8f)
                arcTo(6.8f, 6.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = 18.8f, y1 = 9.8f)
                curveTo(18.8f, 14.7f, 12f, 21f, 12f, 21f)
                close()
                circle(12f, 9.8f, 2.5f)
            }
        }.also { _location = it }

    private var _zoomIn: ImageVector? = null
    public val ZoomIn: ImageVector
        get() = _zoomIn ?: mpeiIcon("ZoomIn") {
            strokePath {
                circle(10.8f, 10.8f, 6.6f)
                segment(15.5f, 15.5f, 20f, 20f)
                segment(10.8f, 8f, 10.8f, 13.6f)
                segment(8f, 10.8f, 13.6f, 10.8f)
            }
        }.also { _zoomIn = it }

    private var _zoomOut: ImageVector? = null
    public val ZoomOut: ImageVector
        get() = _zoomOut ?: mpeiIcon("ZoomOut") {
            strokePath {
                circle(10.8f, 10.8f, 6.6f)
                segment(15.5f, 15.5f, 20f, 20f)
                segment(8f, 10.8f, 13.6f, 10.8f)
            }
        }.also { _zoomOut = it }
}

private const val IconSizeDp = 24
private const val ViewportSize = 24f
private const val StrokeWidth = 1.85f

private inline fun mpeiIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = "MpeiIcons.$name",
    defaultWidth = IconSizeDp.dp,
    defaultHeight = IconSizeDp.dp,
    viewportWidth = ViewportSize,
    viewportHeight = ViewportSize,
).apply(block).build()

private fun ImageVector.Builder.strokePath(
    strokeLineWidth: Float = StrokeWidth,
    pathBuilder: PathBuilder.() -> Unit,
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeLineWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder,
    )
}

private fun ImageVector.Builder.fillPath(
    pathBuilder: PathBuilder.() -> Unit,
) {
    path(
        fill = SolidColor(Color.Black),
        stroke = null,
        pathBuilder = pathBuilder,
    )
}

private fun PathBuilder.segment(x1: Float, y1: Float, x2: Float, y2: Float) {
    moveTo(x1, y1)
    lineTo(x2, y2)
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        x1 = cx + r,
        y1 = cy,
    )
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = true,
        isPositiveArc = true,
        x1 = cx - r,
        y1 = cy,
    )
    close()
}

private fun PathBuilder.roundedRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float,
) {
    val r = radius.coerceAtMost((right - left) / 2f).coerceAtMost((bottom - top) / 2f)
    moveTo(left + r, top)
    lineTo(right - r, top)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = right, y1 = top + r)
    lineTo(right, bottom - r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = right - r, y1 = bottom)
    lineTo(left + r, bottom)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = left, y1 = bottom - r)
    lineTo(left, top + r)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = left + r, y1 = top)
    close()
}
