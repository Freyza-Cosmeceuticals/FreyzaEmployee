package com.freyza.employee.core.util

import android.os.SystemClock
import com.freyza.employee.core.AppConfig
import com.freyza.employee.core.Constants
import com.freyza.employee.core.network.safeApiCall
import com.freyza.employee.data.local.dao.AppMetaDao
import com.freyza.employee.data.local.entities.AppMetaEntity
import com.freyza.employee.data.network.dto.ServerStatusDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Server synchronized time singleton. Stores offset and provides accurate server time.
 */
class ServerTime(
  private val httpClient: HttpClient? = null,
  private val appConfig: AppConfig? = null,
  private val appMetaDao: AppMetaDao? = null,
) {
  @Volatile
  private var serverOffset: Long = 0L

  private val _isSynced = MutableStateFlow(false)
  val isSynced = _isSynced.asStateFlow()

  private val syncMutex = Mutex()
  private val initMutex = Mutex()
  private var isInitialized = false

  companion object {
    private const val TAG = "ServerTime"
  }

  suspend fun initialize() {
    if (isInitialized) return
    initMutex.withLock {
      if (isInitialized) return
      val meta = appMetaDao?.getAppMeta()
      if (meta?.serverTimeOffset != null && meta.serverTimeOffset != 0L) {
        setServerOffset(meta.serverTimeOffset)
        Logger.d(TAG, "Restored stored serverOffset: ${meta.serverTimeOffset} ms")
      }

      isInitialized = true
    }
  }

  /**
   * Syncs time with server by making an API call and calculating rtt and offset.
   */
  suspend fun syncTime(forceRefresh: Boolean = false) {
    syncMutex.withLock {
      initialize()

      val meta = appMetaDao?.getAppMeta() ?: AppMetaEntity()

      val nowMs = System.currentTimeMillis()

      if (!forceRefresh && meta.lastTimeSyncAt > 0L && (nowMs - meta.lastTimeSyncAt) < Constants.TTL_TIME_SYNC_MS) {
        if (serverOffset == 0L && meta.serverTimeOffset != 0L) {
          setServerOffset(meta.serverTimeOffset)
        } else if (serverOffset != 0L) {
          _isSynced.value = true
        }
        Logger.d(TAG, "Skipping network time sync; stored offset is within TTL")
        return
      }

      if (httpClient == null || appConfig == null) return

      safeApiCall(TAG) {
        val startTime = SystemClock.elapsedRealtime()
        val response: ServerStatusDto = httpClient.get("${appConfig.apiUrl}/api/version").body()
        val endTime = SystemClock.elapsedRealtime()

        val serverInstant = Instant.parse(response.serverTime)
        val midpoint = startTime + ((endTime - startTime) / 2)

        val calculatedOffset = serverInstant.toEpochMilliseconds() - midpoint

        setServerOffset(calculatedOffset)

        appMetaDao?.upsertAppMeta(
          meta.copy(
            serverTimeOffset = calculatedOffset,
            lastTimeSyncAt = nowMs
          )
        )

        Logger.d(
          TAG,
          "Time synced with server. RTT: ${endTime - startTime} ms, Offset: $serverOffset ms. Now is: ${now()}"
        )
      }
    }
  }

  private fun setServerOffset(offset: Long) {
    serverOffset = offset
    _isSynced.value = true
  }

  /**
   * Returns current time Instant
   */
  fun now(): Instant {
    if (!_isSynced.value) {
      return Clock.System.now()
    }
    val currentTimeMillis = SystemClock.elapsedRealtime() + serverOffset
    return Instant.fromEpochMilliseconds(currentTimeMillis)
  }

  /**
   * Returns current time LocalDateTime
   */
  fun nowLocalDateTime(
    timeZone: TimeZone = TimeZone.of(Constants.TIMEZONE),
  ): LocalDateTime {
    return now().toLocalDateTime(timeZone)
  }

  /**
   * Returns current time LocalDate in the given timezone.
   */
  fun todayIn(
    timeZone: TimeZone = TimeZone.of(Constants.TIMEZONE),
  ): LocalDate {
    return now().toLocalDateTime(timeZone).date
  }
}
