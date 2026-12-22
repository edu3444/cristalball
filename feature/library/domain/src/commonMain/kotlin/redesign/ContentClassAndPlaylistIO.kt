package exhale.redesign.library

/**
 * Fase 1 — Tres clases de contenido siempre diferenciadas.
 * Permite que la app respete permisos, disponibilidad sin conexión y limpieza automática.
 */
enum class ContentClass {
    /** Archivos propios del usuario (almacenamiento local / red privada). */
    USER_OWNED,

    /** Descarga interna de un proveedor externo (solo reproducible dentro de la app). */
    PROVIDER_OFFLINE_DOWNLOAD,

    /** Archivo que el usuario puede exportar legalmente fuera de la app. */
    EXPORTABLE
}

/**
 * Referencia persistente de una canción en una lista.
 * Si el archivo o la pista deja de estar disponible, la referencia se conserva
 * y permite proponer alternativas avisando de diferencias.
 */
data class PlaylistEntryRef(
    val id: String,
    val title: String,
    val artist: String,
    val uri: String,
    val durationMs: Long?,
    val contentClass: ContentClass,
    val isAvailable: Boolean = true,
    val isPinned: Boolean = false,
    val protectedFromCleanup: Boolean = false,
    val note: String? = null
)

/**
 * Alternativa propuesta cuando una canción deja de estar disponible.
 */
data class TrackAlternative(
    val entryId: String,
    val candidateTitle: String,
    val candidateArtist: String,
    val durationDifferenceMs: Long,
    val editionDifference: String? = null,
    val recordingDifference: String? = null
)

/**
 * Exportación e importación de listas en formatos abiertos (M3U, CSV, JSON)
 * sin perder referencias ni notas del usuario.
 */
object OpenPlaylistExporter {

    fun toM3u(playlistName: String, entries: List<PlaylistEntryRef>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        sb.appendLine("#PLAYLIST:$playlistName")
        for (entry in entries) {
            val seconds = ((entry.durationMs ?: 0L) / 1000L).coerceAtLeast(0L)
            sb.appendLine("#EXTINF:$seconds,${entry.artist} - ${entry.title}")
            if (!entry.note.isNullOrBlank()) {
                sb.appendLine("#EXTNOTE:${entry.note.replace("\n", " ")}")
            }
            sb.appendLine(entry.uri)
        }
        return sb.toString()
    }

    fun toCsv(entries: List<PlaylistEntryRef>): String {
        val sb = StringBuilder()
        sb.appendLine("id,title,artist,uri,duration_ms,content_class,available,pinned,protected,note")
        for (e in entries) {
            sb.appendLine(
                listOf(
                    escapeCsv(e.id),
                    escapeCsv(e.title),
                    escapeCsv(e.artist),
                    escapeCsv(e.uri),
                    e.durationMs?.toString().orEmpty(),
                    e.contentClass.name,
                    e.isAvailable.toString(),
                    e.isPinned.toString(),
                    e.protectedFromCleanup.toString(),
                    escapeCsv(e.note.orEmpty())
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
