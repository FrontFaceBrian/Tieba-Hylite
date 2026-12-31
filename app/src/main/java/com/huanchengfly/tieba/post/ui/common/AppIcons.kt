package com.huanchengfly.tieba.post.ui.common

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Album2
import top.yukonga.miuix.kmp.icon.symbol.AuthenticityCheck
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Battery
import top.yukonga.miuix.kmp.icon.symbol.Blocklist
import top.yukonga.miuix.kmp.icon.symbol.CallOutMenu
import top.yukonga.miuix.kmp.icon.symbol.Camera1
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Close2
import top.yukonga.miuix.kmp.icon.symbol.Community
import top.yukonga.miuix.kmp.icon.symbol.Compass
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Schedule
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.DisplayBrightness
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.EditSelection
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.Face
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Feedback1
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.GesturePassword
import top.yukonga.miuix.kmp.icon.symbol.GoogleLens
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.JumpNext
import top.yukonga.miuix.kmp.icon.symbol.JumpPrevious
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Merge
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.NewMessage
import top.yukonga.miuix.kmp.icon.symbol.NotificationMuted
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.PadDevice
import top.yukonga.miuix.kmp.icon.symbol.PageUp
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Photos
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.PlaybackSpeed
import top.yukonga.miuix.kmp.icon.symbol.Privacy
import top.yukonga.miuix.kmp.icon.symbol.PrivacyProtectionWatermark
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.QuietMode
import top.yukonga.miuix.kmp.icon.symbol.Read
import top.yukonga.miuix.kmp.icon.symbol.Waiting
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.RemoveContact
import top.yukonga.miuix.kmp.icon.symbol.Report
import top.yukonga.miuix.kmp.icon.symbol.Rocket
import top.yukonga.miuix.kmp.icon.symbol.ScreenSize
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.SharedMembers
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.icon.symbol.SlowMotion
import top.yukonga.miuix.kmp.icon.symbol.Smile
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Starred
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Unstar
import top.yukonga.miuix.kmp.icon.symbol.UppercaseNumerals
import top.yukonga.miuix.kmp.icon.symbol.Video
import top.yukonga.miuix.kmp.icon.symbol.ZoomOut
import top.yukonga.miuix.kmp.icon.symbol.Custom
import top.yukonga.miuix.kmp.icon.symbol.Help
import top.yukonga.miuix.kmp.icon.symbol.Reply
import top.yukonga.miuix.kmp.icon.symbol.Save
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.NewWindow
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * Phase 341: app-wide icons, all Miuix Symbol
 * (miuix-icons-symbol, 0.9.5-rc06). Replaces the
 * Material icons and the old Miuix extended set;
 * each val keeps the old Material name so call
 * sites stay readable.
 */
object AppIcons {
    val AccountCircleIcon: ImageVector by lazy { MiuixIcons.Symbol.ContactsCircle.toImageVector() }
    val AccountTreeIcon: ImageVector by lazy { MiuixIcons.Symbol.Merge.toImageVector() }
    val AddCircleOutlineIcon: ImageVector by lazy { MiuixIcons.Symbol.AddCircle.toImageVector() }
    val AddIcon: ImageVector by lazy { MiuixIcons.Symbol.Add.toImageVector() }
    val AddModeratorIcon: ImageVector by lazy { MiuixIcons.Symbol.Privacy.toImageVector() }
    val AlignVerticalTopIcon: ImageVector by lazy { MiuixIcons.Symbol.PageUp.toImageVector() }
    val AppsIcon: ImageVector by lazy { MiuixIcons.Symbol.GridView.toImageVector() }
    val ArrowBackIcon: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector() }
    val ArrowDropDownIcon: ImageVector by lazy { MiuixIcons.Symbol.ExpandList.toImageVector() }
    val BatteryAlertIcon: ImageVector by lazy { MiuixIcons.Symbol.Battery.toImageVector() }
    val BlockIcon: ImageVector by lazy { MiuixIcons.Symbol.Blocklist.toImageVector() }
    val BlurOffIcon: ImageVector by lazy { MiuixIcons.Symbol.Hide.toImageVector() }
    val BlurOnIcon: ImageVector by lazy { MiuixIcons.Symbol.Show.toImageVector() }
    val BorderColorIcon: ImageVector by lazy { MiuixIcons.Symbol.EditSelection.toImageVector() }
    val BrandingWatermarkIcon: ImageVector by lazy { MiuixIcons.Symbol.PrivacyProtectionWatermark.toImageVector() }
    val BrowseGalleryIcon: ImageVector by lazy { MiuixIcons.Symbol.Album1.toImageVector() }
    val BugReportIcon: ImageVector by lazy { MiuixIcons.Symbol.Feedback1.toImageVector() }
    val CalendarViewDayIcon: ImageVector by lazy { MiuixIcons.Symbol.Schedule.toImageVector() }
    val CancelIcon: ImageVector by lazy { MiuixIcons.Symbol.Close2.toImageVector() }
    // Phase 402: dropdown affordance, Light weight as in Miuix DropdownArrowEndAction.
    val CallOutMenuIcon: ImageVector by lazy { MiuixIcons.Symbol.CallOutMenu.toImageVector(weight = SymbolWeights.Light) }
    val ChatBubbleIcon: ImageVector by lazy { MiuixIcons.Symbol.Messages.toImageVector() }
    val ChatBubbleOutlineIcon: ImageVector by lazy { MiuixIcons.Symbol.NewMessage.toImageVector() }
    val CheckCircleIcon: ImageVector by lazy { MiuixIcons.Symbol.AuthenticityCheck.toImageVector() }
    val CheckIcon: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector() }
    val ChevronRightIcon: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val ChromeReaderModeIcon: ImageVector by lazy { MiuixIcons.Symbol.Read.toImageVector() }
    val ClearIcon: ImageVector by lazy { MiuixIcons.Symbol.Clear.toImageVector() }
    val CloseIcon: ImageVector by lazy { MiuixIcons.Symbol.Close1.toImageVector() }
    val ColorLensIcon: ImageVector by lazy { MiuixIcons.Symbol.Theme.toImageVector() }
    val CommunityIcon: ImageVector by lazy { MiuixIcons.Symbol.Community.toImageVector() }
    val ContactsCircleIcon: ImageVector by lazy { MiuixIcons.Symbol.ContactsCircle.toImageVector() }
    val ContentCopyIcon: ImageVector by lazy { MiuixIcons.Symbol.Copy.toImageVector() }
    val DeleteIcon: ImageVector by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val DownloadIcon: ImageVector by lazy { MiuixIcons.Symbol.Download.toImageVector() }
    val EditIcon: ImageVector by lazy { MiuixIcons.Symbol.Edit.toImageVector() }
    val EmojiEmotionsIcon: ImageVector by lazy { MiuixIcons.Symbol.Smile.toImageVector() }
    val ExitToAppIcon: ImageVector by lazy { MiuixIcons.Symbol.Forward.toImageVector() }
    val ExpandLessIcon: ImageVector by lazy { MiuixIcons.Symbol.ExpandLess.toImageVector() }
    val ExpandMoreIcon: ImageVector by lazy { MiuixIcons.Symbol.ExpandList.toImageVector() }
    val ExploreIcon: ImageVector by lazy { MiuixIcons.Symbol.Compass.toImageVector() }
    val Face6Icon: ImageVector by lazy { MiuixIcons.Symbol.Face.toImageVector() }
    val FaceRetouchingOffIcon: ImageVector by lazy { MiuixIcons.Symbol.Profile.toImageVector() }
    // 634: JumpNext/JumpPrevious glyphs point opposite to
    // their names on device (user-verified), so swap them.
    val FastForwardIcon: ImageVector by lazy { MiuixIcons.Symbol.JumpPrevious.toImageVector() }
    val FastRewindIcon: ImageVector by lazy { MiuixIcons.Symbol.JumpNext.toImageVector() }
    val OkSignIcon: ImageVector by lazy { MiuixIcons.Symbol.Schedule.toImageVector() }
    val FavoriteBorderIcon: ImageVector by lazy { MiuixIcons.Symbol.Favorites.toImageVector() }
    val FavoriteIcon: ImageVector by lazy { MiuixIcons.Symbol.FavoritesFill.toImageVector() }
    val FollowedOnlyIcon: ImageVector by lazy { MiuixIcons.Symbol.SharedMembers.toImageVector() }
    val FontDownloadIcon: ImageVector by lazy { MiuixIcons.Symbol.UppercaseNumerals.toImageVector() }
    val FormatListBulletedIcon: ImageVector by lazy { MiuixIcons.Symbol.ListView.toImageVector() }
    val FullscreenExitIcon: ImageVector by lazy { MiuixIcons.Symbol.ZoomOut.toImageVector() }
    val FullscreenIcon: ImageVector by lazy { MiuixIcons.Symbol.ScreenSize.toImageVector() }
    val HideSourceIcon: ImageVector by lazy { MiuixIcons.Symbol.Hide.toImageVector() }
    val ProfileHiddenIcon: ImageVector by lazy { MiuixIcons.Symbol.Hide.toImageVector() }
    val HomeIcon: ImageVector by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector() }
    val ImageIcon: ImageVector by lazy { MiuixIcons.Symbol.Image.toImageVector() }
    val ImageSearchIcon: ImageVector by lazy { MiuixIcons.Symbol.GoogleLens.toImageVector() }
    val InfoIcon: ImageVector by lazy { MiuixIcons.Symbol.Info.toImageVector() }
    val InsertPhotoIcon: ImageVector by lazy { MiuixIcons.Symbol.Photos.toImageVector() }
    val KeyboardArrowDownIcon: ImageVector by lazy { MiuixIcons.Symbol.ExpandList.toImageVector() }
    val KeyboardArrowRightIcon: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val KeyboardVoiceIcon: ImageVector by lazy { MiuixIcons.Symbol.Mic.toImageVector() }
    val LinkIcon: ImageVector by lazy { MiuixIcons.Symbol.Link.toImageVector() }
    val MessagesIcon: ImageVector by lazy { MiuixIcons.Symbol.Messages.toImageVector() }
    val MoreVertIcon: ImageVector by lazy { MiuixIcons.Symbol.More.toImageVector() }
    val NightsStayIcon: ImageVector by lazy { MiuixIcons.Symbol.QuietMode.toImageVector() }
    val NoAccountsIcon: ImageVector by lazy { MiuixIcons.Symbol.RemoveContact.toImageVector() }
    val OfflineBoltIcon: ImageVector by lazy { MiuixIcons.Symbol.Clear.toImageVector() }
    val OfflinePinIcon: ImageVector by lazy { MiuixIcons.Symbol.Pin.toImageVector() }
    val OndemandVideoIcon: ImageVector by lazy { MiuixIcons.Symbol.Video.toImageVector() }
    val OpenInBrowserIcon: ImageVector by lazy { MiuixIcons.Symbol.OpenWithOtherApp.toImageVector() }
    val PauseIcon: ImageVector by lazy { MiuixIcons.Symbol.Pause.toImageVector() }
    val PhotoCameraIcon: ImageVector by lazy { MiuixIcons.Symbol.Camera1.toImageVector() }
    val PhotoIcon: ImageVector by lazy { MiuixIcons.Symbol.Photos.toImageVector() }
    val PhotoLibraryIcon: ImageVector by lazy { MiuixIcons.Symbol.Album2.toImageVector() }
    val PhotoSizeSelectActualIcon: ImageVector by lazy { MiuixIcons.Symbol.Album1.toImageVector() }
    val PlayArrowIcon: ImageVector by lazy { MiuixIcons.Symbol.Play.toImageVector() }
    val PushPinIcon: ImageVector by lazy { MiuixIcons.Symbol.Pin.toImageVector() }
    val RefreshIcon: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val ReportIcon: ImageVector by lazy { MiuixIcons.Symbol.Report.toImageVector() }
    val RestoreIcon: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val RocketLaunchIcon: ImageVector by lazy { MiuixIcons.Symbol.Rocket.toImageVector() }
    val SearchIcon: ImageVector by lazy { MiuixIcons.Symbol.Search.toImageVector() }
    val SecurityUpdateWarningIcon: ImageVector by lazy { MiuixIcons.Symbol.Security2.toImageVector() }
    val SendIcon: ImageVector by lazy { MiuixIcons.Symbol.Send.toImageVector() }
    val SentimentSatisfiedAltIcon: ImageVector by lazy { MiuixIcons.Symbol.Smile.toImageVector() }
    val ShareIcon: ImageVector by lazy { MiuixIcons.Symbol.Share.toImageVector() }
    val SlowMotionVideoIcon: ImageVector by lazy { MiuixIcons.Symbol.SlowMotion.toImageVector() }
    val SortIcon: ImageVector by lazy { MiuixIcons.Symbol.Sort1.toImageVector() }
    val SpeakerNotesOffIcon: ImageVector by lazy { MiuixIcons.Symbol.NotificationMuted.toImageVector() }
    val SpeedIcon: ImageVector by lazy { MiuixIcons.Symbol.PlaybackSpeed.toImageVector() }
    val StarBorderIcon: ImageVector by lazy { MiuixIcons.Symbol.Unstar.toImageVector() }
    val StarIcon: ImageVector by lazy { MiuixIcons.Symbol.Starred.toImageVector() }
    val StarOutlineIcon: ImageVector by lazy { MiuixIcons.Symbol.Unstar.toImageVector() }
    val SupervisedUserCircleIcon: ImageVector by lazy { MiuixIcons.Symbol.Profile.toImageVector() }
    val SwapCallsIcon: ImageVector by lazy { MiuixIcons.Symbol.Share.toImageVector() }
    val TabletAndroidIcon: ImageVector by lazy { MiuixIcons.Symbol.PadDevice.toImageVector() }
    val TouchAppIcon: ImageVector by lazy { MiuixIcons.Symbol.GesturePassword.toImageVector() }
    val VerifiedIcon: ImageVector by lazy { MiuixIcons.Symbol.AuthenticityCheck.toImageVector() }
    val VerticalAlignTopIcon: ImageVector by lazy { MiuixIcons.Symbol.PageUp.toImageVector() }
    val VideocamOffIcon: ImageVector by lazy { MiuixIcons.Symbol.Video.toImageVector() }
    val ViewAgendaIcon: ImageVector by lazy { MiuixIcons.Symbol.ListView.toImageVector() }
    // Phase 522: Waiting (outline clock) instead of Recent
    // (solid disc), matching the outline rows on the me page.
    val WatchLaterIcon: ImageVector by lazy { MiuixIcons.Symbol.Waiting.toImageVector() }
    // Phase 368: last vectorResource drawables -> Symbol.
    val BrushIcon: ImageVector by lazy { MiuixIcons.Symbol.Tune.toImageVector() }
    val DashboardCustomizeIcon: ImageVector by lazy { MiuixIcons.Symbol.Custom.toImageVector() }
    val HelpOutlineIcon: ImageVector by lazy { MiuixIcons.Symbol.Help.toImageVector() }
    val SettingsIcon: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
    val ReplyIcon: ImageVector by lazy { MiuixIcons.Symbol.Reply.toImageVector() }
    val SaveIcon: ImageVector by lazy { MiuixIcons.Symbol.Save.toImageVector() }
    val CollapseAllIcon: ImageVector by lazy { MiuixIcons.Symbol.CollapseList.toImageVector() }
    val CustomTabsIcon: ImageVector by lazy { MiuixIcons.Symbol.NewWindow.toImageVector() }
    // Phase 372: theme page appearance row.
    val DisplayBrightnessIcon: ImageVector by lazy { MiuixIcons.Symbol.DisplayBrightness.toImageVector() }
}
