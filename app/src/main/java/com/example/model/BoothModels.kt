package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class AppScreen {
    LOBBY,
    PARTY_ROOM,
    BOOTH,
    STUDIO,
    GALLERY,
    SETTINGS
}

enum class AppLanguage(val code: String, val nativeLabel: String, val shortLabel: String) {
    ENGLISH("en", "English", "EN"),
    MALAY("ms", "Bahasa Melayu", "BM");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class GroupMode(
    val id: String,
    val emoji: String,
    val recommendedCountdown: Int,
    val aiDescriptionEn: String,
    val aiDescriptionMs: String
) {
    SOLO(
        "solo",
        "🌟",
        3,
        "1 solo person taking a stylish selfie booth strip",
        "1 orang solo bergaya dengan penuh keyakinan"
    ),
    DUO(
        "duo",
        "💞",
        3,
        "2 people (couple or best friends) posing together close up",
        "2 orang (pasangan atau kawan rapat) bergaya rapat bersama"
    ),
    SQUAD(
        "squad",
        "👯",
        5,
        "a lively group of 3 to 4 friends fitting together in a tight photobooth frame",
        "sekumpulan 3 hingga 4 kawan yang ceria masuk bersama dalam satu bingkai"
    ),
    PARTY(
        "party",
        "🎉",
        5,
        "a big party crowd of 5 or more people stacked in front/back rows making energetic group poses",
        "kumpulan ramai 5 orang atau lebih tersusun baris depan dan belakang dengan gaya parti meriah"
    );

    companion object {
        fun fromId(id: String?): GroupMode = entries.firstOrNull { it.id == id } ?: SQUAD
    }
}

enum class BoothLayout(
    val id: String,
    val label: String,
    val shotCount: Int,
    val columns: Int,
    val rows: Int
) {
    STRIP_3("strip_3", "Strip 3", 3, 1, 3),
    STRIP_4("strip_4", "Strip 4", 4, 1, 4),
    GRID_2X2("grid_2x2", "Grid 2×2", 4, 2, 2);

    companion object {
        fun fromId(id: String): BoothLayout = entries.firstOrNull { it.id == id } ?: STRIP_4
    }
}

enum class PhotoFilter(
    val id: String,
    val label: String,
    val swatch: Color,
    val matrix: FloatArray?
) {
    ORIGINAL("original", "Asal", Color(0xFFF5E6EF), null),
    PEACH_MILK(
        "peach_milk",
        "Peach Milk",
        Color(0xFFFFC8B4),
        floatArrayOf(
            1.08f, 0.02f, 0f, 0f, 14f,
            0.01f, 1.02f, 0.01f, 0f, 8f,
            0f, 0.01f, 0.94f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    LAVENDER_DREAM(
        "lavender_dream",
        "Lavender",
        Color(0xFFD7C2FF),
        floatArrayOf(
            1.03f, 0f, 0.05f, 0f, 10f,
            0f, 0.96f, 0.04f, 0f, 4f,
            0.05f, 0.02f, 1.12f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    STRAWBERRY_SODA(
        "strawberry_soda",
        "Strawberry",
        Color(0xFFFF9EC4),
        floatArrayOf(
            1.14f, 0.02f, 0.03f, 0f, 16f,
            0f, 0.93f, 0.01f, 0f, 2f,
            0.04f, 0.02f, 1.02f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    MINT_FILM(
        "mint_film",
        "Mint Film",
        Color(0xFF9BF6D8),
        floatArrayOf(
            0.94f, 0.02f, 0.01f, 0f, 2f,
            0.02f, 1.09f, 0.02f, 0f, 12f,
            0.01f, 0.04f, 1.04f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    SEPIA_90S(
        "sepia_90s",
        "Sepia 90an",
        Color(0xFFD9B38C),
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 8f,
            0.349f, 0.686f, 0.168f, 0f, 4f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    MONO_CHIC(
        "mono_chic",
        "Mono Chic",
        Color(0xFFBDB3BC),
        floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, 6f,
            0.33f, 0.59f, 0.11f, 0f, 6f,
            0.33f, 0.59f, 0.11f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    DISCO_GLOW(
        "disco_glow",
        "Disco Glow",
        Color(0xFF8EE3FF),
        floatArrayOf(
            1.12f, 0.04f, 0.06f, 0f, 8f,
            0.02f, 1.05f, 0.08f, 0f, 6f,
            0.08f, 0.06f, 1.18f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        )
    );

    companion object {
        fun fromId(id: String): PhotoFilter = entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}

enum class FrameTheme(
    val id: String,
    val label: String,
    val bgColor: Int,
    val patternColor: Int,
    val borderColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val patternType: String
) {
    GINGHAM_PINK(
        "gingham_pink",
        "Gingham Pink",
        0xFFFFE5F0.toInt(),
        0xFFFFC1DC.toInt(),
        0xFFFF85B5.toInt(),
        0xFF5A1635.toInt(),
        0xFFE03E80.toInt(),
        "gingham"
    ),
    CLOUD_STAR(
        "cloud_star",
        "Awan Bintang",
        0xFFEEE8FF.toInt(),
        0xFFD6C5FF.toInt(),
        0xFFB091F5.toInt(),
        0xFF2D175D.toInt(),
        0xFF7B52D1.toInt(),
        "stars"
    ),
    CHERRY_PASTEL(
        "cherry_pastel",
        "Ceri Pastel",
        0xFFFFF3E8.toInt(),
        0xFFFFCBD6.toInt(),
        0xFFFF7AA2.toInt(),
        0xFF5C152B.toInt(),
        0xFFE03E6D.toInt(),
        "cherries"
    ),
    MINT_HOLO(
        "mint_holo",
        "Pudina Holo",
        0xFFE0FFF3.toInt(),
        0xFFB6F7DF.toInt(),
        0xFF5EE0B8.toInt(),
        0xFF0A4735.toInt(),
        0xFF0E9F72.toInt(),
        "diagonal"
    ),
    RETRO_CASSETTE(
        "retro_cassette",
        "Kaset Retro",
        0xFF2B1933.toInt(),
        0xFF472A54.toInt(),
        0xFFFF85B5.toInt(),
        0xFFFFF4FA.toInt(),
        0xFFFFD84D.toInt(),
        "grid"
    ),
    MINIMAL_CREAM(
        "minimal_cream",
        "Krim Minimal",
        0xFFFFFCF7.toInt(),
        0xFFF2E6EC.toInt(),
        0xFFE8D5DF.toInt(),
        0xFF331830.toInt(),
        0xFFE03E80.toInt(),
        "dots"
    );

    companion object {
        fun fromId(id: String): FrameTheme = entries.firstOrNull { it.id == id } ?: GINGHAM_PINK
    }
}

enum class PoseMood(val label: String, val emoji: String, val promptDesc: String) {
    BESTIES("Sahabat Karib", "👯", "dua atau lebih kawan baik yang ceria dan penuh tenaga"),
    CUTE_DUO("Pasangan Comel", "💞", "pasangan atau kawan rapat dengan gaya manis dan comel"),
    SOLO_STAR("Solo Y2K", "🌟", "gaya solo bintang pop Y2K yang yakin dan bergaya"),
    FUNNY("Aksi Lawak", "😜", "ekspresi muka kelakar, terkejut dan mencuit hati"),
    CLASSIC("Klasik Elegan", "🎀", "gaya majalah Korea minimalis yang kemas dan estetik")
}

data class PosePromptItem(
    val slotNumber: Int,
    val title: String,
    val tip: String,
    val badge: String
)

enum class RestyleStyle(val label: String, val emoji: String, val promptInstruction: String) {
    ANIME_90S(
        "Anime 90-an",
        "🌸",
        "Transform this portrait into dreamy 1990s pastel Japanese anime cel-shaded illustration style with soft pink-lavender lighting, twinkling eyes, clean delicate lineart, keeping the exact person's pose, hair silhouette, and joyful expression."
    ),
    COTTON_CLOUD(
        "Gula Awan",
        "☁️",
        "Restyle this photo into a dreamy pastel Y2K cotton-candy studio portrait with soft glowing pink and sky-blue rim lighting, tiny sparkling stars, subtle film grain, glossy soft skin highlights, keeping the exact person's face, identity, and pose natural."
    ),
    CHIBI_STICKER(
        "Stiker Chibi",
        "🧸",
        "Transform this portrait into an adorable kawaii Y2K chibi die-cut sticker art style with pastel outlines, sparkly blush cheeks, tiny floating hearts, and clean soft cream backdrop, preserving the person's hairstyle and expression."
    ),
    TOKYO_MAG(
        "Majalah Tokyo",
        "📸",
        "Restyle this photo like a trendy early-2000s Harajuku Tokyo pop fashion magazine photo shoot with bright soft pastel flash, colorful playful framing sparkles, crisp analog film texture, preserving the person's real face and pose."
    ),
    WATERCOLOR(
        "Cat Air Manis",
        "🎨",
        "Transform this portrait into a delicate pastel watercolor sketchbook painting with blooming blush pink, lavender, and buttercream yellow washes, expressive soft pencil accents, keeping the person's likeness and happy expression."
    )
}

enum class DoodleBrushType(val label: String) {
    SOLID("Pen"),
    PASTEL("Pastel"),
    NEON("Neon"),
    ERASER("Padam")
}

data class NormalizedPoint(val x: Float, val y: Float)

data class DoodleStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<NormalizedPoint>,
    val colorArgb: Int,
    val strokeWidthRatio: Float,
    val brushType: DoodleBrushType
)

data class StickerItem(
    val id: String = UUID.randomUUID().toString(),
    val glyph: String,
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f
)

val StickerPalette: List<String> = listOf(
    "💖", "✨", "🎀", "🦋", "🌸", "⭐",
    "👑", "🫧", "🍒", "🍓", "🌈", "💌",
    "🐱", "🧸", "💫", "🩷", "🪩", "☁️",
    "✌️", "🫶", "🌷", "🎶", "🍰", "💎"
)

val DoodleColors: List<Int> = listOf(
    0xFFFFFFFF.toInt(),
    0xFFFF6BA8.toInt(),
    0xFFE03E80.toInt(),
    0xFFB892FF.toInt(),
    0xFF6EE7B7.toInt(),
    0xFFFFE066.toInt(),
    0xFF7ADFFF.toInt(),
    0xFF331830.toInt()
)

enum class FlipbookSpeed(val label: String, val frameDelayMs: Long) {
    SLOW("Perlahan", 650L),
    NORMAL("Sederhana", 380L),
    FAST("Pantas", 190L)
}

enum class FilmDateColor(val label: String, val argb: Int) {
    AMBER("Oren Filem", 0xFFFF9248.toInt()),
    PINK("Pink Neon", 0xFFFF6BA8.toInt()),
    MINT("Pudina", 0xFF4CE5B2.toInt()),
    WHITE("Putih", 0xFFFFFFFF.toInt())
}

sealed interface AsyncState<out T> {
    data object Idle : AsyncState<Nothing>
    data object Loading : AsyncState<Nothing>
    data class Success<T>(val data: T) : AsyncState<T>
    data class Error(val message: String) : AsyncState<Nothing>
}
