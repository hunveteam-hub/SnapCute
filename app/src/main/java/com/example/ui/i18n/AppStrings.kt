package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.AppLanguage
import com.example.model.BoothLayout
import com.example.model.DoodleBrushType
import com.example.model.FlipbookSpeed
import com.example.model.FrameTheme
import com.example.model.GroupMode
import com.example.model.PhotoFilter
import com.example.model.PoseMood
import com.example.model.RestyleStyle
import com.example.ui.viewmodel.StudioTab

data class AppStrings(
    val language: AppLanguage,
    // Navigation
    val navLobby: String,
    val navBooth: String,
    val navGallery: String,
    val navSettings: String,
    // Lobby
    val lobbyTagline: String,
    val lobbyStartTitle: String,
    val lobbyGroupTitle: String,
    val lobbyCountdownTitle: String,
    val lobbyCtaStart: String,
    val lobbyRecentTitle: String,
    val lobbySeeAll: String,
    val lobbyEmptyRecent: String,
    val chipKiosk: String,
    val chipStickers: String,
    val chipPoseAi: String,
    val photosWord: String,
    val heroBadge: String,
    // Group Modes
    val groupSoloLabel: String,
    val groupSoloSub: String,
    val groupDuoLabel: String,
    val groupDuoSub: String,
    val groupSquadLabel: String,
    val groupSquadSub: String,
    val groupPartyLabel: String,
    val groupPartySub: String,
    val groupFramingHintSquad: String,
    val groupFramingHintParty: String,
    val groupTimerBoostedNote: String,
    // Booth
    val boothPoseButton: String,
    val boothPoseSheetTitle: String,
    val boothPoseSheetBody: (Int, String) -> String,
    val boothPoseGenerate: String,
    val boothPoseLoading: String,
    val boothRetakeBadge: (Int) -> String,
    val boothSlotProgress: (Int, Int) -> String,
    val boothSlotPrefix: String,
    val boothNextStudio: String,
    val boothClose: String,
    val boothCameraError: (String) -> String,
    val boothCaptureError: String,
    val permTitle: String,
    val permBody: String,
    val permDeniedTip: String,
    val permGrantBtn: String,
    val backLabel: String,
    val retryLabel: String,
    // Studio
    val studioTitle: String,
    val studioSave: String,
    val studioShare: String,
    val studioNextGroup: String,
    val studioDateStamp: String,
    val studioCaptionHint: String,
    val studioSubtitleHint: String,
    val studioStickerHint: String,
    val studioSizeLabel: String,
    val studioRotateLabel: String,
    val studioRemoveSticker: String,
    val studioDoodleHint: String,
    val studioSlotLabel: String,
    val studioAiLoading: String,
    val studioAiSeeResult: String,
    val studioAiSeeOriginal: String,
    val studioAiOriginalBtn: String,
    val studioAiRunBtn: (Int, String) -> String,
    val studioBoomerang: String,
    val studioGifLoading: String,
    val studioExportGif: String,
    val studioExportGifAgain: String,
    val studioSavedPhoneToast: String,
    val studioSavedAppToast: String,
    val studioGifExportedToast: String,
    val studioShareChooser: String,
    val studioShareGifChooser: String,
    // Gallery
    val galleryTitle: String,
    val galleryCountLabel: (Int) -> String,
    val galleryLocalBadge: String,
    val galleryFilterAll: String,
    val galleryEmptyTitle: String,
    val galleryEmptyBody: String,
    val galleryViewStrip: String,
    val galleryViewFlipbook: String,
    val gallerySaveBtn: String,
    val galleryShareBtn: String,
    val galleryShareGifBtn: String,
    val galleryRemixBtn: String,
    val galleryDeleteBtn: String,
    val galleryDeleteTitle: String,
    val galleryDeleteBody: String,
    val galleryCancelBtn: String,
    val galleryDeletedToast: String,
    val gallerySavedPhoneToast: String,
    // Settings
    val settingsTitle: String,
    val settingsSubtitle: String,
    val settingsLanguageSection: String,
    val settingsLanguageDesc: String,
    val settingsEnglishDesc: String,
    val settingsMalayDesc: String,
    val settingsGroupSection: String,
    val settingsGroupDesc: String,
    val settingsEventLabel: String,
    val settingsEventHint: String,
    val settingsBoothPrefsSection: String,
    val settingsDefaultTimer: String,
    val settingsAutoBoostTitle: String,
    val settingsAutoBoostDesc: String,
    val settingsRingFlashTitle: String,
    val settingsRingFlashDesc: String,
    val settingsSavedBadge: String,
    val settingsAiNoteTitle: String,
    val settingsAiNoteBody: String,
    // Party Room (Host/Server & Client Sync)
    val navPartyRoom: String,
    val lobbyPartyBannerTitle: String,
    val lobbyPartyBannerSub: String,
    val lobbyPartyBannerCta: String,
    val partyTitle: String,
    val partySubtitle: String,
    val partySignInTitle: String,
    val partySignInBody: String,
    val partySignInBtn: String,
    val partySignOutBtn: String,
    val partySignedInAs: (String) -> String,
    val partyNameLabel: String,
    val partyNameHint: String,
    val partyHostCardTitle: String,
    val partyHostCardBody: String,
    val partyCreateBtn: String,
    val partyJoinCardTitle: String,
    val partyJoinCardBody: String,
    val partyCodeInputLabel: String,
    val partyCodeInputHint: String,
    val partyJoinBtn: String,
    val partyMyActiveRooms: String,
    val partyRejoinBtn: String,
    val partyRoomCodeLabel: String,
    val partyCopyCode: String,
    val partyCodeCopied: String,
    val partyShareCode: String,
    val partyShareMessage: (String) -> String,
    val partyHostBadge: String,
    val partyClientBadge: String,
    val partyReadyLabel: String,
    val partyWaitingLabel: String,
    val partyToggleReady: String,
    val partyCancelReady: String,
    val partyStartTogetherBtn: String,
    val partyWaitingForHost: String,
    val partyParticipantsTitle: (Int) -> String,
    val partyLeaveBtn: String,
    val partyCloseRoomBtn: String,
    val partyBackToLobbyStatus: String,
    val partyRoomClosedNotice: String,
    val partyErrInvalidCode: String,
    val partyErrNotFound: String,
    val partyErrAlreadyStarted: String,
    val partyErrFull: String,
    val partyErrGeneric: String,
    val partySyncBanner: (String, Int, Int) -> String,
    val partySyncStarting: String,
    val partyDoneBadge: String
) {
    fun groupLabel(mode: GroupMode): String = when (mode) {
        GroupMode.SOLO -> groupSoloLabel
        GroupMode.DUO -> groupDuoLabel
        GroupMode.SQUAD -> groupSquadLabel
        GroupMode.PARTY -> groupPartyLabel
    }

    fun groupSub(mode: GroupMode): String = when (mode) {
        GroupMode.SOLO -> groupSoloSub
        GroupMode.DUO -> groupDuoSub
        GroupMode.SQUAD -> groupSquadSub
        GroupMode.PARTY -> groupPartySub
    }

    fun layoutLabel(layout: BoothLayout): String = when (layout) {
        BoothLayout.STRIP_3 -> if (language == AppLanguage.ENGLISH) "3-Shot Strip" else "Strip 3"
        BoothLayout.STRIP_4 -> if (language == AppLanguage.ENGLISH) "4-Shot Strip" else "Strip 4"
        BoothLayout.GRID_2X2 -> "Grid 2×2"
    }

    fun tabLabel(tab: StudioTab): String = when (language) {
        AppLanguage.ENGLISH -> when (tab) {
            StudioTab.FILTER -> "Filters"
            StudioTab.FRAME -> "Frames"
            StudioTab.STICKER -> "Stickers"
            StudioTab.DOODLE -> "Doodle"
            StudioTab.CAPTION -> "Caption"
            StudioTab.AI_MAGIC -> "AI Magic"
            StudioTab.FLIPBOOK -> "Flipbook"
        }
        AppLanguage.MALAY -> when (tab) {
            StudioTab.FILTER -> "Filter"
            StudioTab.FRAME -> "Bingkai"
            StudioTab.STICKER -> "Pelekat"
            StudioTab.DOODLE -> "Coretan"
            StudioTab.CAPTION -> "Kapsyen"
            StudioTab.AI_MAGIC -> "AI Magik"
            StudioTab.FLIPBOOK -> "Flipbook"
        }
    }

    fun filterLabel(filter: PhotoFilter): String = when (language) {
        AppLanguage.ENGLISH -> when (filter) {
            PhotoFilter.ORIGINAL -> "Original"
            PhotoFilter.PEACH_MILK -> "Peach Milk"
            PhotoFilter.LAVENDER_DREAM -> "Lavender"
            PhotoFilter.STRAWBERRY_SODA -> "Strawberry"
            PhotoFilter.MINT_FILM -> "Mint Film"
            PhotoFilter.SEPIA_90S -> "90s Sepia"
            PhotoFilter.MONO_CHIC -> "Mono Chic"
            PhotoFilter.DISCO_GLOW -> "Disco Glow"
        }
        AppLanguage.MALAY -> filter.label
    }

    fun frameLabel(frame: FrameTheme): String = when (language) {
        AppLanguage.ENGLISH -> when (frame) {
            FrameTheme.GINGHAM_PINK -> "Pink Gingham"
            FrameTheme.CLOUD_STAR -> "Cloud Stars"
            FrameTheme.CHERRY_PASTEL -> "Pastel Cherry"
            FrameTheme.MINT_HOLO -> "Mint Holo"
            FrameTheme.RETRO_CASSETTE -> "Retro Cassette"
            FrameTheme.MINIMAL_CREAM -> "Cream Minimal"
        }
        AppLanguage.MALAY -> frame.label
    }

    fun moodLabel(mood: PoseMood): String = when (language) {
        AppLanguage.ENGLISH -> when (mood) {
            PoseMood.BESTIES -> "Besties"
            PoseMood.CUTE_DUO -> "Cute Duo"
            PoseMood.SOLO_STAR -> "Y2K Star"
            PoseMood.FUNNY -> "Silly Faces"
            PoseMood.CLASSIC -> "Classic Chic"
        }
        AppLanguage.MALAY -> mood.label
    }

    fun restyleLabel(style: RestyleStyle): String = when (language) {
        AppLanguage.ENGLISH -> when (style) {
            RestyleStyle.ANIME_90S -> "90s Anime"
            RestyleStyle.COTTON_CLOUD -> "Cloud Candy"
            RestyleStyle.CHIBI_STICKER -> "Chibi Sticker"
            RestyleStyle.TOKYO_MAG -> "Tokyo Mag"
            RestyleStyle.WATERCOLOR -> "Watercolor"
        }
        AppLanguage.MALAY -> style.label
    }

    fun brushLabel(brush: DoodleBrushType): String = when (language) {
        AppLanguage.ENGLISH -> when (brush) {
            DoodleBrushType.SOLID -> "Pen"
            DoodleBrushType.PASTEL -> "Pastel"
            DoodleBrushType.NEON -> "Neon"
            DoodleBrushType.ERASER -> "Eraser"
        }
        AppLanguage.MALAY -> brush.label
    }

    fun speedLabel(speed: FlipbookSpeed): String = when (language) {
        AppLanguage.ENGLISH -> when (speed) {
            FlipbookSpeed.SLOW -> "Slow"
            FlipbookSpeed.NORMAL -> "Normal"
            FlipbookSpeed.FAST -> "Fast"
        }
        AppLanguage.MALAY -> speed.label
    }
}

val EnglishStrings = AppStrings(
    language = AppLanguage.ENGLISH,
    navLobby = "Lobby",
    navBooth = "Camera",
    navGallery = "Gallery",
    navSettings = "Settings",
    lobbyTagline = "Your Pastel Y2K group photobooth kiosk",
    lobbyStartTitle = "Pick Strip Layout",
    lobbyGroupTitle = "Who's Posing?",
    lobbyCountdownTitle = "Countdown",
    lobbyCtaStart = "Start Booth Session",
    lobbyRecentTitle = "Recent Strips",
    lobbySeeAll = "See All",
    lobbyEmptyRecent = "No strips yet. Grab your friends and snap your first!",
    chipKiosk = "Kiosk",
    chipStickers = "Stickers",
    chipPoseAi = "AI Pose",
    photosWord = "Shots",
    heroBadge = "Group • AI • GIF",
    groupSoloLabel = "Solo",
    groupSoloSub = "1 person",
    groupDuoLabel = "Duo",
    groupDuoSub = "2 people",
    groupSquadLabel = "Squad",
    groupSquadSub = "3–4 people",
    groupPartyLabel = "Party",
    groupPartySub = "5+ people",
    groupFramingHintSquad = "Squad frame ready! Pull shoulders close together",
    groupFramingHintParty = "Party mode! Back row tall, front row crouch in!",
    groupTimerBoostedNote = "5s+ recommended for groups",
    boothPoseButton = "AI Pose",
    boothPoseSheetTitle = "Smart AI Pose Coach",
    boothPoseSheetBody = { count, group ->
        "Pick your vibe for $group and AI will craft $count fun poses for each shutter shot."
    },
    boothPoseGenerate = "Generate Pose Plan",
    boothPoseLoading = "✨ AI Coach is crafting your group poses...",
    boothRetakeBadge = { slot -> "Retake Shot $slot" },
    boothSlotProgress = { current, total -> "Shot $current / $total" },
    boothSlotPrefix = "Shot",
    boothNextStudio = "Go to Studio",
    boothClose = "Close",
    boothCameraError = { detail -> "Couldn't start camera: $detail" },
    boothCaptureError = "Failed to capture image. Make sure your camera is ready.",
    permTitle = "Camera Access Needed",
    permBody = "SnapComel uses your live camera to run just like a real group photobooth kiosk.",
    permDeniedTip = "Camera permission was denied. Enable it in device settings to start snapping.",
    permGrantBtn = "Allow Camera",
    backLabel = "Back",
    retryLabel = "Retry",
    studioTitle = "Decorate Studio",
    studioSave = "Save",
    studioShare = "Share",
    studioNextGroup = "Next Group",
    studioDateStamp = "Film Date Stamp",
    studioCaptionHint = "Write a cute caption...",
    studioSubtitleHint = "Event or mini note...",
    studioStickerHint = "Tap any sticker to add it, then drag on the strip to position.",
    studioSizeLabel = "Size",
    studioRotateLabel = "Rotate",
    studioRemoveSticker = "Remove sticker",
    studioDoodleHint = "Drag your finger right across the strip preview to doodle.",
    studioSlotLabel = "Shot:",
    studioAiLoading = "✨ Restyling portrait with AI (30–60s)...",
    studioAiSeeResult = "View AI Result",
    studioAiSeeOriginal = "View Original",
    studioAiOriginalBtn = "Reset",
    studioAiRunBtn = { slot, style -> "Restyle Shot $slot ($style)" },
    studioBoomerang = "Boomerang",
    studioGifLoading = "🎞️ Encoding animated GIF...",
    studioExportGif = "Export GIF",
    studioExportGifAgain = "Re-export GIF",
    studioSavedPhoneToast = "Strip saved to album & phone!",
    studioSavedAppToast = "Strip saved to SnapComel gallery!",
    studioGifExportedToast = "Flipbook GIF exported & saved!",
    studioShareChooser = "Share SnapComel Strip",
    studioShareGifChooser = "Share Flipbook GIF",
    galleryTitle = "Memories Gallery",
    galleryCountLabel = { n -> if (n == 1) "1 strip saved on this device" else "$n strips saved on this device" },
    galleryLocalBadge = "On Device",
    galleryFilterAll = "All",
    galleryEmptyTitle = "Album is Empty",
    galleryEmptyBody = "Tap Camera below to snap your first cute solo or group strip!",
    galleryViewStrip = "View Strip",
    galleryViewFlipbook = "Play Flipbook",
    gallerySaveBtn = "Save",
    galleryShareBtn = "Share",
    galleryShareGifBtn = "Share GIF",
    galleryRemixBtn = "Remix",
    galleryDeleteBtn = "Delete",
    galleryDeleteTitle = "Delete This Strip?",
    galleryDeleteBody = "This removes the photo strip from your SnapComel album.",
    galleryCancelBtn = "Cancel",
    galleryDeletedToast = "Strip deleted from album.",
    gallerySavedPhoneToast = "Saved to phone gallery (Pictures/SnapComel)!",
    settingsTitle = "Settings",
    settingsSubtitle = "Language, group kiosk mode & booth defaults",
    settingsLanguageSection = "Language",
    settingsLanguageDesc = "English is prioritized as the default language. Switch anytime instantly.",
    settingsEnglishDesc = "Default • Full UI & AI poses in English",
    settingsMalayDesc = "Antaramuka penuh & cadangan pose AI Bahasa Melayu",
    settingsGroupSection = "Default Group Mode",
    settingsGroupDesc = "Great for parties! Adjusts framing guides & AI poses for multiple people.",
    settingsEventLabel = "Party / Event Caption",
    settingsEventHint = "e.g. Sarah's Birthday • Class of '26",
    settingsBoothPrefsSection = "Kiosk Preferences",
    settingsDefaultTimer = "Default Countdown",
    settingsAutoBoostTitle = "Smart Group Timer Boost",
    settingsAutoBoostDesc = "Automatically bump timer to 5s for Squad & Party groups.",
    settingsRingFlashTitle = "Pastel Ring-Light Flash",
    settingsRingFlashDesc = "Soft glowing screen border for brighter group selfies.",
    settingsSavedBadge = "Auto-saved",
    settingsAiNoteTitle = "AI & On-Device Privacy",
    settingsAiNoteBody = "All strips stay privately on your phone. AI poses & portrait restyles run via Firebase AI Logic (no API key needed).",
    navPartyRoom = "Party",
    lobbyPartyBannerTitle = "Multi-Device Party Room",
    lobbyPartyBannerSub = "Host a server room, share a special 6-char code & shoot together in sync!",
    lobbyPartyBannerCta = "Host / Join",
    partyTitle = "Party Room Sync",
    partySubtitle = "Connect multiple phones with a special room code",
    partySignInTitle = "Sign in to Connect Devices",
    partySignInBody = "Sign in with Google to host a photobooth room or enter your friend's 6-character code so all devices start together.",
    partySignInBtn = "Sign in with Google",
    partySignOutBtn = "Sign Out",
    partySignedInAs = { name -> "Connected as $name" },
    partyNameLabel = "Your Display Name",
    partyNameHint = "e.g. Aina, Rafiq, Bella...",
    partyHostCardTitle = "Create Room (Host)",
    partyHostCardBody = "Start a live room server, get a special 6-character code, and trigger the countdown for everyone.",
    partyCreateBtn = "Create Room & Get Code",
    partyJoinCardTitle = "Join Room (Client)",
    partyJoinCardBody = "Enter the 6-character room code from the host phone to jump in and pose together.",
    partyCodeInputLabel = "Special Room Code",
    partyCodeInputHint = "e.g. K7M9XP",
    partyJoinBtn = "Join Room",
    partyMyActiveRooms = "Your Active Rooms",
    partyRejoinBtn = "Rejoin",
    partyRoomCodeLabel = "ROOM CODE",
    partyCopyCode = "Copy",
    partyCodeCopied = "Room code copied!",
    partyShareCode = "Share Code",
    partyShareMessage = { code -> "Join my SnapComel photobooth party room! Enter code: $code" },
    partyHostBadge = "HOST",
    partyClientBadge = "GUEST",
    partyReadyLabel = "Ready",
    partyWaitingLabel = "Waiting",
    partyToggleReady = "I'm Ready!",
    partyCancelReady = "Not Ready",
    partyStartTogetherBtn = "Start Shoot Together!",
    partyWaitingForHost = "Waiting for host to press Start Together...",
    partyParticipantsTitle = { n -> "Connected Devices ($n / 12)" },
    partyLeaveBtn = "Leave Room",
    partyCloseRoomBtn = "End Room",
    partyBackToLobbyStatus = "New Round",
    partyRoomClosedNotice = "This party room has been closed by the host.",
    partyErrInvalidCode = "Enter a valid 6-character room code (letters & digits 2–9).",
    partyErrNotFound = "Room code not found. Double-check the code on the host's screen.",
    partyErrAlreadyStarted = "This room has already started shooting.",
    partyErrFull = "This room is full (max 12 devices).",
    partyErrGeneric = "Couldn't sync with Party Room. Please try again.",
    partySyncBanner = { code, done, total -> "Room $code • $done/$total done" },
    partySyncStarting = "Synced start! Pose together!",
    partyDoneBadge = "Done"
)

val MalayStrings = AppStrings(
    language = AppLanguage.MALAY,
    navLobby = "Lobi",
    navBooth = "Kamera",
    navGallery = "Galeri",
    navSettings = "Tetapan",
    lobbyTagline = "Kiosk photobooth Pastel Y2K untuk solo & ramai",
    lobbyStartTitle = "Pilih Susun Atur",
    lobbyGroupTitle = "Berapa Ramai Bergambar?",
    lobbyCountdownTitle = "Kiraan Detik",
    lobbyCtaStart = "Mula Rakam Sekarang",
    lobbyRecentTitle = "Kenangan Terkini",
    lobbySeeAll = "Lihat Semua",
    lobbyEmptyRecent = "Belum ada strip lagi. Jom ajak kawan-kawan bergambar!",
    chipKiosk = "Kiosk",
    chipStickers = "Pelekat",
    chipPoseAi = "Pose AI",
    photosWord = "Foto",
    heroBadge = "Ramai • AI • GIF",
    groupSoloLabel = "Solo",
    groupSoloSub = "1 orang",
    groupDuoLabel = "Duo",
    groupDuoSub = "2 orang",
    groupSquadLabel = "Skuad",
    groupSquadSub = "3–4 orang",
    groupPartyLabel = "Parti",
    groupPartySub = "5+ orang",
    groupFramingHintSquad = "Bingkai skuad sedia! Rapatkan bahu supaya semua muat",
    groupFramingHintParty = "Mod ramai! Baris belakang tinggi, depan tunduk rapat!",
    groupTimerBoostedNote = "5s+ disyorkan untuk ramai",
    boothPoseButton = "Pose AI",
    boothPoseSheetTitle = "Jurulatih Pose Pintar AI",
    boothPoseSheetBody = { count, group ->
        "Pilih suasana untuk $group dan AI akan merancang $count pose comel untuk setiap slot kamera."
    },
    boothPoseGenerate = "Jana Pelan Pose",
    boothPoseLoading = "✨ Jurulatih AI sedang mencipta idea pose ramai...",
    boothRetakeBadge = { slot -> "Rakam Semula Slot $slot" },
    boothSlotProgress = { current, total -> "Foto $current / $total" },
    boothSlotPrefix = "Slot",
    boothNextStudio = "Terus ke Studio",
    boothClose = "Tutup",
    boothCameraError = { detail -> "Tidak dapat memulakan kamera: $detail" },
    boothCaptureError = "Gagal merakam imej dari kamera. Sila pastikan kamera tersedia.",
    permTitle = "Akses Kamera Diperlukan",
    permBody = "SnapComel memerlukan kamera langsung untuk berfungsi seperti kiosk photobooth sebenar.",
    permDeniedTip = "Kebenaran kamera ditolak. Sila aktifkan di tetapan peranti untuk mula merakam.",
    permGrantBtn = "Benarkan Kamera",
    backLabel = "Kembali",
    retryLabel = "Cuba",
    studioTitle = "Studio Hiasan",
    studioSave = "Simpan",
    studioShare = "Kongsi",
    studioNextGroup = "Grup Seterusnya",
    studioDateStamp = "Tarikh Filem",
    studioCaptionHint = "Tulis kapsyen comel anda...",
    studioSubtitleHint = "Nama majlis atau nota kecil...",
    studioStickerHint = "Ketik mana-mana pelekat untuk tambah, kemudian seret pada strip untuk ubah kedudukan.",
    studioSizeLabel = "Saiz",
    studioRotateLabel = "Putar",
    studioRemoveSticker = "Buang pelekat",
    studioDoodleHint = "Seret jari terus pada pratonton strip di atas untuk melukis coretan comel.",
    studioSlotLabel = "Slot:",
    studioAiLoading = "✨ Menjana gaya AI (anggaran 30–60s)...",
    studioAiSeeResult = "Lihat Hasil AI",
    studioAiSeeOriginal = "Lihat Asal",
    studioAiOriginalBtn = "Asal",
    studioAiRunBtn = { slot, style -> "Gayakan Slot $slot ($style)" },
    studioBoomerang = "Boomerang",
    studioGifLoading = "🎞️ Sedang mengekod animasi GIF...",
    studioExportGif = "Eksport GIF",
    studioExportGifAgain = "Eksport Semula GIF",
    studioSavedPhoneToast = "Strip berjaya disimpan ke album & telefon!",
    studioSavedAppToast = "Strip berjaya disimpan ke galeri SnapComel!",
    studioGifExportedToast = "GIF Flipbook berjaya dieksport & disimpan!",
    studioShareChooser = "Kongsi Strip SnapComel",
    studioShareGifChooser = "Kongsi Flipbook GIF",
    galleryTitle = "Galeri Kenangan",
    galleryCountLabel = { n -> "$n strip disimpan secara setempat" },
    galleryLocalBadge = "Setempat",
    galleryFilterAll = "Semua",
    galleryEmptyTitle = "Album Masih Kosong",
    galleryEmptyBody = "Tekan butang Kamera di bawah untuk mula merakam strip solo atau ramai pertama anda.",
    galleryViewStrip = "Lihat Strip",
    galleryViewFlipbook = "Main Flipbook",
    gallerySaveBtn = "Simpan",
    galleryShareBtn = "Kongsi",
    galleryShareGifBtn = "Kongsi GIF",
    galleryRemixBtn = "Sunting",
    galleryDeleteBtn = "Padam",
    galleryDeleteTitle = "Padam Strip Ini?",
    galleryDeleteBody = "Tindakan ini akan membuang strip dari album aplikasi SnapComel.",
    galleryCancelBtn = "Batal",
    galleryDeletedToast = "Strip telah dipadam dari album.",
    gallerySavedPhoneToast = "Berjaya disimpan ke album telefon (Pictures/SnapComel)!",
    settingsTitle = "Tetapan",
    settingsSubtitle = "Bahasa, mod ramai & tetapan kiosk",
    settingsLanguageSection = "Bahasa",
    settingsLanguageDesc = "Bahasa Inggeris diutamakan sebagai lalai. Anda boleh tukar ke Bahasa Melayu bila-bila masa.",
    settingsEnglishDesc = "Lalai • Antaramuka penuh & pose AI Bahasa Inggeris",
    settingsMalayDesc = "Antaramuka penuh & cadangan pose AI Bahasa Melayu",
    settingsGroupSection = "Mod Kumpulan Lalai",
    settingsGroupDesc = "Sesuai untuk ramai! Melaraskan panduan bingkai & pose AI mengikut bilangan orang.",
    settingsEventLabel = "Tajuk Majlis / Acara",
    settingsEventHint = "cth. Hari Jadi Sarah • Geng Kelas '26",
    settingsBoothPrefsSection = "Keutamaan Kiosk",
    settingsDefaultTimer = "Kiraan Detik Lalai",
    settingsAutoBoostTitle = "Tambah Masa Automatik (Ramai)",
    settingsAutoBoostDesc = "Naikkan pemasa kepada 5s secara automatik untuk mod Skuad & Parti.",
    settingsRingFlashTitle = "Lampu Kilat Skrin Pastel",
    settingsRingFlashDesc = "Sempadan skrin bercahaya lembut untuk swafoto berkumpulan lebih terang.",
    settingsSavedBadge = "Disimpan",
    settingsAiNoteTitle = "Privasi & AI",
    settingsAiNoteBody = "Semua strip disimpan secara peribadi dalam peranti anda. Pose AI & gaya potret dijana melalui Firebase AI Logic (tanpa kunci API).",
    navPartyRoom = "Parti",
    lobbyPartyBannerTitle = "Bilik Parti Berbilang Peranti",
    lobbyPartyBannerSub = "Cipta bilik serve, kongsi kod khas 6 aksara & mula bergambar serentak!",
    lobbyPartyBannerCta = "Serve / Masuk",
    partyTitle = "Bilik Parti Serentak",
    partySubtitle = "Sambung peranti lain guna kod khas bilik",
    partySignInTitle = "Log Masuk Untuk Sambung",
    partySignInBody = "Log masuk dengan Google untuk cipta bilik serve atau masukkan kod khas 6 aksara supaya semua peranti mula bersama.",
    partySignInBtn = "Log Masuk dengan Google",
    partySignOutBtn = "Log Keluar",
    partySignedInAs = { name -> "Disambung sebagai $name" },
    partyNameLabel = "Nama Paparan Anda",
    partyNameHint = "cth. Aina, Rafiq, Bella...",
    partyHostCardTitle = "Cipta Bilik (Host / Serve)",
    partyHostCardBody = "Buka bilik serve langsung, dapatkan kod khas 6 aksara, dan mulakan kiraan detik untuk semua peranti.",
    partyCreateBtn = "Cipta Bilik & Kod Khas",
    partyJoinCardTitle = "Masuk Bilik (Client)",
    partyJoinCardBody = "Masukkan kod khas 6 aksara daripada peranti host untuk masuk dan bergambar bersama.",
    partyCodeInputLabel = "Kod Khas Bilik",
    partyCodeInputHint = "cth. K7M9XP",
    partyJoinBtn = "Masuk Bilik",
    partyMyActiveRooms = "Bilik Aktif Anda",
    partyRejoinBtn = "Masuk Semula",
    partyRoomCodeLabel = "KOD BILIK",
    partyCopyCode = "Salin",
    partyCodeCopied = "Kod bilik disalin!",
    partyShareCode = "Kongsi Kod",
    partyShareMessage = { code -> "Jom masuk bilik photobooth SnapComel saya! Masukkan kod: $code" },
    partyHostBadge = "HOST",
    partyClientBadge = "TETAMU",
    partyReadyLabel = "Sedia",
    partyWaitingLabel = "Menunggu",
    partyToggleReady = "Saya Sedia!",
    partyCancelReady = "Belum Sedia",
    partyStartTogetherBtn = "Mula Bergambar Bersama!",
    partyWaitingForHost = "Menunggu host menekan Mula Bersama...",
    partyParticipantsTitle = { n -> "Peranti Disambung ($n / 12)" },
    partyLeaveBtn = "Keluar Bilik",
    partyCloseRoomBtn = "Tutup Bilik",
    partyBackToLobbyStatus = "Pusingan Baru",
    partyRoomClosedNotice = "Bilik parti ini telah ditutup oleh host.",
    partyErrInvalidCode = "Masukkan kod 6 aksara yang sah (huruf & nombor 2–9).",
    partyErrNotFound = "Kod bilik tidak dijumpai. Semak semula kod pada skrin host.",
    partyErrAlreadyStarted = "Bilik ini sudah mula merakam.",
    partyErrFull = "Bilik ini telah penuh (maks 12 peranti).",
    partyErrGeneric = "Gagal menyambung ke Bilik Parti. Sila cuba lagi.",
    partySyncBanner = { code, done, total -> "Bilik $code • $done/$total siap" },
    partySyncStarting = "Mula serentak! Pose bersama!",
    partyDoneBadge = "Siap"
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.MALAY) MalayStrings else EnglishStrings

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
