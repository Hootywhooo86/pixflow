package io.github.aedev.flow.ui.pixel

/** One icon's bitmaps. [outline] is what the Outlined family shows, where solid and outline tell states apart. */
private class Glyphs(
    val solid: () -> PixelGlyph,
    val outline: () -> PixelGlyph = solid,
)

private fun art(rows: String) = Glyphs({ PixelGlyph.parse(rows) })

private fun art(
    solid: String,
    outline: String,
) = Glyphs({ PixelGlyph.parse(solid) }, { PixelGlyph.parse(outline) })

private fun ring(mark: String): PixelGlyph = PixelGlyph.parse(PixelArt.RING).with(PixelGlyph.parse(mark))

private fun disc(mark: String): PixelGlyph = PixelGlyph.parse(PixelArt.DISC).without(PixelGlyph.parse(mark))

/** A badge that is a disc when solid and a ring when outlined. */
private fun badge(mark: String) = Glyphs({ disc(mark) }, { ring(mark) })

/** Hand-drawn glyphs by Material icon name, without the style family. */
private val HAND_DRAWN: Map<String, Glyphs> =
    buildMap {
        // Transport
        put("PlayArrow", art(PixelArt.PLAY))
        put("Pause", art(PixelArt.PAUSE))
        put("SkipNext", art(PixelArt.SKIP_NEXT))
        put("SkipPrevious", Glyphs({ PixelGlyph.parse(PixelArt.SKIP_NEXT).mirrored() }))
        put("FastForward", art(PixelArt.FAST_FORWARD))
        put("FastRewind", Glyphs({ PixelGlyph.parse(PixelArt.FAST_FORWARD).mirrored() }))
        put("Shuffle", art(PixelArt.SHUFFLE))
        put("Repeat", art(PixelArt.REPEAT))
        put("RepeatOne", art(PixelArt.REPEAT_ONE))
        put("Replay", Glyphs({ PixelGlyph.parse(PixelArt.REFRESH).mirrored() }))
        put("Replay10", art(PixelArt.REPLAY_10))
        put("Forward10", art(PixelArt.FORWARD_10))
        put("VolumeUp", art(PixelArt.VOLUME_UP))
        put("VolumeDown", art(PixelArt.VOLUME_DOWN))
        put("VolumeMute", art(PixelArt.VOLUME_MUTE))
        put("VolumeOff", art(PixelArt.VOLUME_OFF))
        put("Fullscreen", art(PixelArt.FULLSCREEN))
        put("PlayCircle", badge(PixelArt.MARK_PLAY))
        put("PauseCircle", badge(PixelArt.MARK_PAUSE))

        // Arrows
        val back = art(PixelArt.ARROW_BACK)
        val up = Glyphs({ back.solid().turned() })
        put("ArrowBack", back)
        put("ArrowForward", Glyphs({ back.solid().mirrored() }))
        put("ArrowUpward", up)
        put("ArrowDownward", Glyphs({ up.solid().upsideDown() }))
        val right = art(PixelArt.CHEVRON_RIGHT)
        val left = Glyphs({ right.solid().mirrored() })
        val chevronDown = Glyphs({ right.solid().turned() })
        val chevronUp = Glyphs({ chevronDown.solid().upsideDown() })
        put("ChevronRight", right)
        put("KeyboardArrowRight", right)
        put("ChevronLeft", left)
        put("KeyboardArrowLeft", left)
        put("ExpandMore", chevronDown)
        put("KeyboardArrowDown", chevronDown)
        put("ExpandLess", chevronUp)
        put("KeyboardArrowUp", chevronUp)
        put("SwapVert", Glyphs({ PixelGlyph.parse(PixelArt.SWAP).turned() }))
        put("Refresh", art(PixelArt.REFRESH))
        put("Sync", art(PixelArt.SYNC))
        put("OpenInNew", art(PixelArt.OPEN_IN_NEW))

        // Marks and actions
        put("Close", art(PixelArt.CLOSE))
        put("Check", art(PixelArt.CHECK))
        put("Add", art(PixelArt.ADD))
        put("Remove", art(PixelArt.REMOVE))
        put("AddCircle", badge(PixelArt.MARK_ADD))
        put("AddCircleOutline", Glyphs({ ring(PixelArt.MARK_ADD) }))
        put("RemoveCircleOutline", Glyphs({ ring(PixelArt.MARK_REMOVE) }))
        put("Cancel", badge(PixelArt.MARK_CLOSE))
        put("CheckCircle", badge(PixelArt.MARK_CHECK))
        put("CheckBox", art(PixelArt.CHECK_BOX))
        put("RadioButtonChecked", Glyphs({ ring(PixelArt.MARK_DOT) }))
        put("Info", badge(PixelArt.MARK_INFO))
        put("Error", badge(PixelArt.MARK_ERROR))
        put("ErrorOutline", Glyphs({ ring(PixelArt.MARK_ERROR) }))
        put("Warning", art(PixelArt.WARNING, PixelArt.WARNING_OUTLINE))
        put("WarningAmber", art(PixelArt.WARNING_OUTLINE))
        val block = Glyphs({ PixelGlyph.parse(PixelArt.RING).struckThrough() })
        put("Block", block)
        put("NotInterested", block)
        put("MoreVert", art(PixelArt.MORE_VERT))
        put("MoreHoriz", Glyphs({ PixelGlyph.parse(PixelArt.MORE_VERT).turned() }))
        put("Menu", art(PixelArt.MENU))
        put("Search", art(PixelArt.SEARCH))
        put("Download", art(PixelArt.DOWNLOAD))
        put("FileDownload", art(PixelArt.DOWNLOAD))
        put("DownloadDone", art(PixelArt.DOWNLOAD_DONE))
        put("Upload", art(PixelArt.UPLOAD))
        put("FileUpload", art(PixelArt.UPLOAD))
        put("Delete", art(PixelArt.DELETE, PixelArt.DELETE_OUTLINE))
        put("Share", art(PixelArt.SHARE))
        put("ContentCopy", art(PixelArt.COPY))
        put("Edit", art(PixelArt.EDIT))
        put("Link", art(PixelArt.LINK))

        // State pairs
        put("Favorite", art(PixelArt.HEART))
        put("FavoriteBorder", art(PixelArt.HEART_OUTLINE))
        val thumb = art(PixelArt.THUMB_UP, PixelArt.THUMB_UP_OUTLINE)
        put("ThumbUp", thumb)
        put("ThumbUpOffAlt", Glyphs(thumb.outline))
        put("ThumbDown", Glyphs({ thumb.solid().upsideDown().mirrored() }, { thumb.outline().upsideDown().mirrored() }))
        put("ThumbDownOffAlt", Glyphs({ thumb.outline().upsideDown().mirrored() }))
        put("Bookmark", art(PixelArt.BOOKMARK))
        put("BookmarkBorder", art(PixelArt.BOOKMARK_OUTLINE))
        put("Star", art(PixelArt.STAR))
        put("StarBorder", art(PixelArt.STAR_OUTLINE))
        put("Notifications", art(PixelArt.BELL, PixelArt.BELL_OUTLINE))
        put("NotificationsNone", art(PixelArt.BELL_OUTLINE))
        put("NotificationsActive", art(PixelArt.BELL_ACTIVE, PixelArt.BELL_ACTIVE_OUTLINE))
        put(
            "NotificationsOff",
            Glyphs({ PixelGlyph.parse(PixelArt.BELL).struckThrough() }, { PixelGlyph.parse(PixelArt.BELL_OUTLINE).struckThrough() }),
        )
        put("Visibility", art(PixelArt.EYE, PixelArt.EYE_OUTLINE))
        put(
            "VisibilityOff",
            Glyphs({ PixelGlyph.parse(PixelArt.EYE).struckThrough() }, { PixelGlyph.parse(PixelArt.EYE_OUTLINE).struckThrough() }),
        )

        // Places and things
        put("Home", art(PixelArt.HOME, PixelArt.HOME_OUTLINE))
        put("Settings", art(PixelArt.GEAR, PixelArt.GEAR_OUTLINE))
        put("Subscriptions", art(PixelArt.SUBSCRIPTIONS, PixelArt.SUBSCRIPTIONS_OUTLINE))
        put("VideoLibrary", art(PixelArt.VIDEO_LIBRARY, PixelArt.VIDEO_LIBRARY_OUTLINE))
        put("Explore", badge(PixelArt.MARK_NEEDLE))
        put("Person", art(PixelArt.PERSON, PixelArt.PERSON_OUTLINE))
        put("AccountCircle", art(PixelArt.ACCOUNT, PixelArt.ACCOUNT_OUTLINE))
        put("Folder", art(PixelArt.FOLDER, PixelArt.FOLDER_OUTLINE))
        put("Lock", art(PixelArt.LOCK, PixelArt.LOCK_OUTLINE))
        put("LockOpen", art(PixelArt.LOCK_OPEN))
        put("Key", art(PixelArt.KEY))
        put("History", art(PixelArt.HISTORY))
        put("Schedule", Glyphs({ ring(PixelArt.MARK_CLOCK) }))
        put("WatchLater", badge(PixelArt.MARK_CLOCK))
        put("Bedtime", Glyphs({ PixelGlyph.parse(PixelArt.MOON) }, { PixelGlyph.parse(PixelArt.MOON).hollow() }))
        put("MusicNote", art(PixelArt.MUSIC_NOTE))
        put("QueueMusic", art(PixelArt.QUEUE_MUSIC))
        put("PlaylistPlay", art(PixelArt.PLAYLIST_PLAY))
        put("PlaylistAdd", art(PixelArt.PLAYLIST_ADD))
        put("List", art(PixelArt.LIST))
        put("ViewList", art(PixelArt.LIST))
        put("Mic", art(PixelArt.MIC, PixelArt.MIC_OUTLINE))
        put(
            "MicOff",
            Glyphs({ PixelGlyph.parse(PixelArt.MIC).struckThrough() }, { PixelGlyph.parse(PixelArt.MIC_OUTLINE).struckThrough() }),
        )
        put("Headphones", art(PixelArt.HEADPHONES, PixelArt.HEADPHONES_OUTLINE))
        put("Storage", art(PixelArt.STORAGE))
        put("Dns", art(PixelArt.STORAGE, PixelArt.STORAGE_OUTLINE))
        put("Cloud", art(PixelArt.CLOUD, PixelArt.CLOUD_OUTLINE))
        put("CloudUpload", art(PixelArt.CLOUD_UPLOAD))
    }

private val MATERIAL_FAMILIES = setOf("Filled", "Outlined", "Rounded", "Sharp", "TwoTone")

internal val handDrawnNames: Set<String> get() = HAND_DRAWN.keys

/**
 * The hand-drawn glyph for a Material icon's [name], which looks like `Rounded.PlayArrow` or
 * `AutoMirrored.Outlined.ArrowBack`. Null for other icons and for vectors from elsewhere.
 */
internal fun handDrawnGlyph(name: String): PixelGlyph? {
    val parts = name.removePrefix("AutoMirrored.").split('.')
    if (parts.size != 2 || parts[0] !in MATERIAL_FAMILIES) return null
    val glyphs = HAND_DRAWN[parts[1]] ?: return null
    return if (parts[0] == "Outlined") glyphs.outline() else glyphs.solid()
}
