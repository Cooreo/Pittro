package app.pitto.data

import app.pitto.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Źródło danych: GitHub Pages + pamięć podręczna offline.
 * Każde poprawne pobranie nadpisuje cache, niepoprawne zostawia poprzednią wersję.
 */
class PittoRepository(
    private val api: PittoApi,
    private val cache: CacheStore
) {

    suspend fun cachedClasses(): List<ClassItem> {
        val raw = cache.readClassesJson() ?: return emptyList()
        return runCatching { DataMapper.parseClasses(raw) }.getOrDefault(emptyList())
    }

    suspend fun fetchClasses(): Result<List<ClassItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = api.getRaw(withCacheBuster(BuildConfig.DATA_BASE_URL + "klasy.json"))
                .use { it.string() }
            val classes = DataMapper.parseClasses(raw)
            if (classes.isEmpty()) {
                throw IOException("Lista klas jest pusta")
            }
            cache.saveClassesJson(raw)
            classes
        }
    }

    suspend fun cachedClass(): ClassPayload? {
        val cached = cache.readClass() ?: return null
        return runCatching {
            ClassPayload(
                snapshot = DataMapper.parseClassData(cached.raw),
                savedAtMillis = cached.savedAtMillis,
                file = cached.file
            )
        }.getOrNull()
    }

    suspend fun fetchClass(classId: String, knownClasses: List<ClassItem>): Result<ClassPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = knownClasses.firstOrNull { it.id.equals(classId, ignoreCase = true) }?.file
                    ?: "${classId.lowercase()}.json"
                val raw = api.getRaw(withCacheBuster(BuildConfig.DATA_BASE_URL + file))
                    .use { it.string() }
                val snapshot = DataMapper.parseClassData(raw)
                val savedAt = System.currentTimeMillis()
                cache.saveClassJson(file = file, raw = raw, savedAtMillis = savedAt)
                ClassPayload(snapshot = snapshot, savedAtMillis = savedAt, file = file)
            }
        }

    /** Dane z pamięci podręcznej – używane przez przypomnienia (bez sieci). */
    suspend fun cachedSnapshot(): ClassPayload? = cachedClass()

    /** Adres pliku klasy – pokazywany w Ustawieniach jako diagnostyka. */
    fun classUrl(classId: String, knownClasses: List<ClassItem>): String {
        val file = knownClasses.firstOrNull { it.id.equals(classId, ignoreCase = true) }?.file
            ?: "${classId.lowercase()}.json"
        return BuildConfig.DATA_BASE_URL + file
    }

    /**
     * Znacznik czasu w adresie omija pamięć podręczną CDN GitHub Pages,
     * dzięki czemu po aktualizacji danych aplikacja widzi nową wersję od razu.
     */
    private fun withCacheBuster(url: String): String {
        val separator = if (url.contains('?')) '&' else '?'
        return url + separator + "v=" + System.currentTimeMillis()
    }

    companion object {
        fun friendlyError(throwable: Throwable): String = when (throwable) {
            is UnknownHostException -> "Brak połączenia z internetem. Pokazuję ostatnio zapisane dane."
            is SocketTimeoutException -> "Serwer nie odpowiedział na czas. Spróbuj ponownie."
            is IOException -> "Nie udało się pobrać danych: ${throwable.message ?: "błąd sieci"}."
            else -> "Błąd danych: ${throwable.message ?: throwable::class.java.simpleName}."
        }
    }
}
