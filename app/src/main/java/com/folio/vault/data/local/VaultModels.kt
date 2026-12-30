package com.folio.vault.data.local

enum class FolderColor(
    val displayName: String,
    val lightHex: Long,
    val darkHex: Long
) {
    BLUE("Blue", 0xFF007AFF, 0xFF0A84FF),
    GRAPHITE("Graphite", 0xFF8E8E93, 0xFF98989D),
    AMBER("Amber", 0xFFFF9500, 0xFFFF9F0A),
    MINT("Mint", 0xFF34C759, 0xFF30D158),
    ROSE("Rose", 0xFFFF2D55, 0xFFFF375F),
    LAVENDER("Lavender", 0xFFAF52DE, 0xFFBF5AF2);

    companion object {
        fun fromStorage(raw: String?): FolderColor? =
            raw?.let { name -> entries.firstOrNull { it.name.equals(name, ignoreCase = true) } }
    }
}

enum class SortField(val label: String) {
    NAME("Name"),
    DATE_MODIFIED("Date Modified"),
    DATE_ADDED("Date Added"),
    SIZE("Size"),
    TYPE("Kind")
}

enum class SortDirection(val label: String) {
    ASCENDING("Ascending"),
    DESCENDING("Descending")
}

enum class ViewMode(val label: String) {
    GRID("Grid"),
    LIST("List")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class FileCategory {
    FOLDER,
    IMAGE,
    PDF,
    TEXT,
    AUDIO,
    VIDEO,
    OTHER
}

fun VaultItemEntity.fileCategory(): FileCategory {
    if (isFolder) return FileCategory.FOLDER
    val mime = mimeType?.lowercase().orEmpty()
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif") ->
            FileCategory.IMAGE
        mime == "application/pdf" || ext == "pdf" ->
            FileCategory.PDF
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "webm", "m4v", "3gp") ->
            FileCategory.VIDEO
        mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "wav", "ogg", "flac", "aac") ->
            FileCategory.AUDIO
        mime.startsWith("text/") || mime == "application/json" || mime == "application/xml" ||
            ext in setOf(
                "txt", "md", "markdown", "json", "xml", "csv", "log", "kt", "java",
                "py", "js", "ts", "html", "css", "yaml", "yml", "ini", "conf", "sh"
            ) -> FileCategory.TEXT
        else -> FileCategory.OTHER
    }
}
