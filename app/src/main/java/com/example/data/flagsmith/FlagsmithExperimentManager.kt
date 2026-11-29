package com.example.data.flagsmith

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue

class FlagsmithExperimentManager(context: Context) {

    companion object {
        private const val TAG = "FlagsmithExperiment"
        private const val PREFS_NAME = "lastdrop_experiment_prefs"
        private const val KEY_USER_ID = "anonymous_user_id"
        private const val KEY_CACHED_VARIANT = "cached_reminder_variant"
        private const val KEY_CACHED_EXPOSURE_VARIANT = "cached_exposure_variant_key"
        private const val KEY_CACHED_EXPERIMENT_ID = "cached_experiment_id"

        const val FLAG_REMINDER_TYPE = "reminder_type"
        const val VARIANT_NORMAL = "normal-reminder"
        const val VARIANT_NOTES = "notes-reminder"

        const val EVENT_EXPOSURE = "\$flag_exposure"
        const val EVENT_TASK_COMPLETED = "cycle_task_completed"
        const val EVENT_REMINDER_DISMISSED = "reminder_dismissed"

        private const val SDK_VERSION = "flagsmith-java-sdk/8.2.0"
        private const val FLAGSMITH_API_BASE = "https://edge.api.flagsmith.com/api/v1"
        // Official Flagsmith Cloud Event Ingestion endpoint (from FlagsmithConfig.DEFAULT_EVENTS_URI + "v1/events")
        private const val FLAGSMITH_EVENTS_URL = "https://events.api.flagsmith.com/v1/events"
    }

    private data class EvaluatedFlagInfo(
        val uiVariant: String,          // e.g. "normal-reminder" or "notes-reminder" (from feature_state_value)
        val exposureVariantKey: String, // e.g. "control" or "notes-reminder" (from flag.variant)
        val featureId: Int?,            // e.g. 310162
        val experimentId: Int?,         // e.g. 3001 (from metadata.experiment.id)
        val inExperiment: Boolean       // from metadata.experiment.in_experiment
    )

    private data class QueuedEvent(
        val eventName: String,
        val featureName: String?,
        val identifier: String,
        val value: String?,
        val traits: Map<String, Any?>?,
        val metadata: Map<String, Any?>,
        val timestampMillis: Long
    )

    private data class HttpResult(
        val statusCode: Int,
        val responseBody: String,
        val isSuccess: Boolean
    )

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val envKey: String = BuildConfig.FLAGSMITH_ENV_KEY.ifBlank { "CwAHNNCijjeTzPMMTBZvQW" }

    private val eventBuffer = ConcurrentLinkedQueue<QueuedEvent>()

    private val _userId = MutableStateFlow(getOrCreateUserId())
    val userId: StateFlow<String> = _userId.asStateFlow()

    private val _variant = MutableStateFlow(
        prefs.getString(KEY_CACHED_VARIANT, VARIANT_NORMAL) ?: VARIANT_NORMAL
    )
    val variant: StateFlow<String> = _variant.asStateFlow()

    // Stores the exact "variant" key returned by Flagsmith (e.g. "control" or "notes-reminder")
    private val _exposureVariantKey = MutableStateFlow(
        prefs.getString(KEY_CACHED_EXPOSURE_VARIANT, null)
            ?: if (_variant.value == VARIANT_NOTES) VARIANT_NOTES else "control"
    )

    private val _featureId = MutableStateFlow<Int?>(null)
    private val _experimentId = MutableStateFlow<Int?>(
        prefs.getInt(KEY_CACHED_EXPERIMENT_ID, -1).takeIf { it > 0 }
    )
    private val _inExperiment = MutableStateFlow(true)

    private val _lastEventStatus = MutableStateFlow<String?>(null)
    val lastEventStatus: StateFlow<String?> = _lastEventStatus.asStateFlow()

    init {
        scope.launch {
            // Only fetch the reminder_type flag so the UI knows whether to show/hide the Task Note input.
            // Do NOT fire $flag_exposure on app launch.
            fetchFlag(FLAG_REMINDER_TYPE)
        }
    }

    private fun getOrCreateUserId(): String {
        val existing = prefs.getString(KEY_USER_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "user_" + UUID.randomUUID().toString().replace("-", "").take(12)
        prefs.edit().putString(KEY_USER_ID, generated).apply()
        return generated
    }

    /**
     * Generates a new random UUID, evaluates its flag on Flagsmith Cloud until we get a genuine
     * server-evaluated identity (preferring the opposite variant bucket for live A/B comparison),
     * and saves it to SharedPreferences WITHOUT firing $flag_exposure.
     * Exposure is recorded strictly when an experiment-eligible reminder actually triggers.
     */
    suspend fun simulateNewUser(): Pair<String, String> = withContext(Dispatchers.IO) {
        val previousVariant = _variant.value
        var selectedUserId = "user_" + UUID.randomUUID().toString().replace("-", "").take(12)
        var evaluatedInfo: EvaluatedFlagInfo? = null

        // Try up to 12 fresh UUIDs against Flagsmith Cloud so we find a real server-assigned
        // identity in the other variant bucket without ever faking/overriding the server's bucket.
        for (attempt in 0 until 12) {
            val candidateId = "user_" + UUID.randomUUID().toString().replace("-", "").take(12)
            val info = fetchRemoteFlagInfoFromFlagsmith(candidateId)
            selectedUserId = candidateId
            if (info != null) {
                evaluatedInfo = info
                if (info.uiVariant != previousVariant) {
                    break
                }
            }
        }

        val finalUiVariant = evaluatedInfo?.uiVariant ?: VARIANT_NORMAL
        val finalExposureKey = evaluatedInfo?.exposureVariantKey
            ?: if (finalUiVariant == VARIANT_NOTES) VARIANT_NOTES else "control"
        val finalExpId = evaluatedInfo?.experimentId ?: _experimentId.value

        applyEvaluatedState(
            userId = selectedUserId,
            uiVariant = finalUiVariant,
            exposureVariantKey = finalExposureKey,
            featureId = evaluatedInfo?.featureId,
            experimentId = finalExpId,
            inExperiment = evaluatedInfo?.inExperiment ?: true
        )

        Log.d(
            TAG,
            "Switched to simulated identity $selectedUserId (variant=$finalUiVariant). " +
                "Exposure ($EVENT_EXPOSURE) deferred until an eligible reminder triggers."
        )

        Pair(selectedUserId, finalUiVariant)
    }

    /**
     * Fetches the flag value from Flagsmith Cloud for the current identity so the UI knows
     * whether to show or hide the Task Note input, WITHOUT recording $flag_exposure.
     */
    suspend fun fetchFlag(flagName: String = FLAG_REMINDER_TYPE): String = withContext(Dispatchers.IO) {
        val currentId = _userId.value
        val remoteInfo = fetchRemoteFlagInfoFromFlagsmith(currentId)

        val activeUiVariant = remoteInfo?.uiVariant ?: _variant.value
        val activeExposureKey = remoteInfo?.exposureVariantKey ?: _exposureVariantKey.value
        val activeExpId = remoteInfo?.experimentId ?: _experimentId.value
        val isEnrolled = remoteInfo?.inExperiment ?: _inExperiment.value

        applyEvaluatedState(
            userId = currentId,
            uiVariant = activeUiVariant,
            exposureVariantKey = activeExposureKey,
            featureId = remoteInfo?.featureId ?: _featureId.value,
            experimentId = activeExpId,
            inExperiment = isEnrolled
        )

        activeUiVariant
    }

    /**
     * Explicitly enqueues and flushes a $flag_exposure event ONLY when an experiment-eligible
     * reminder actually triggers for the user.
     */
    suspend fun recordExposure(flagName: String = FLAG_REMINDER_TYPE) = withContext(Dispatchers.IO) {
        val currentId = _userId.value
        // Ensure we have latest remote experiment metadata if not yet loaded
        if (_experimentId.value == null) {
            fetchFlag(flagName)
        }

        if (!_inExperiment.value) {
            Log.i(TAG, "Not recording exposure for feature $flagName: identity $currentId is not enrolled in a running experiment.")
            return@withContext
        }

        val activeExposureKey = _exposureVariantKey.value
        val activeExpId = _experimentId.value

        Log.d(
            TAG,
            "Recording explicit $EVENT_EXPOSURE for identity=$currentId, flag=$flagName, " +
                "variantKey=$activeExposureKey, experimentId=$activeExpId"
        )

        enqueueExposureEvent(
            flagName = flagName,
            identifier = currentId,
            exposureVariantKey = activeExposureKey,
            experimentId = activeExpId
        )
        flushEvents()
    }

    private fun enqueueExposureEvent(
        flagName: String,
        identifier: String,
        exposureVariantKey: String,
        experimentId: Int?
    ) {
        val metadata = LinkedHashMap<String, Any?>()
        metadata["sdk_version"] = SDK_VERSION
        if (experimentId != null) {
            metadata["experiment_id"] = experimentId
        }

        eventBuffer.add(
            QueuedEvent(
                eventName = EVENT_EXPOSURE,
                featureName = flagName,
                identifier = identifier,
                value = exposureVariantKey,
                traits = null,
                metadata = metadata,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    /**
     * Tracks a conversion or guardrail event (e.g. cycle_task_completed or reminder_dismissed)
     * using the exact Flagsmith EventProcessor schema and flushes immediately.
     */
    fun trackEvent(eventName: String, properties: Map<String, String> = emptyMap()) {
        val currentId = _userId.value
        val metadata = LinkedHashMap<String, Any?>()
        metadata["sdk_version"] = SDK_VERSION

        val traitsMap: Map<String, Any?>? = properties.takeIf { it.isNotEmpty() }

        eventBuffer.add(
            QueuedEvent(
                eventName = eventName,
                featureName = null,
                identifier = currentId,
                value = null,
                traits = traitsMap,
                metadata = metadata,
                timestampMillis = System.currentTimeMillis()
            )
        )

        scope.launch {
            flushEvents()
        }
    }

    private fun applyEvaluatedState(
        userId: String,
        uiVariant: String,
        exposureVariantKey: String,
        featureId: Int?,
        experimentId: Int?,
        inExperiment: Boolean
    ) {
        _userId.value = userId
        _variant.value = uiVariant
        _exposureVariantKey.value = exposureVariantKey
        if (featureId != null) _featureId.value = featureId
        if (experimentId != null) _experimentId.value = experimentId
        _inExperiment.value = inExperiment

        prefs.edit().apply {
            putString(KEY_USER_ID, userId)
            putString(KEY_CACHED_VARIANT, uiVariant)
            putString(KEY_CACHED_EXPOSURE_VARIANT, exposureVariantKey)
            if (experimentId != null) {
                putInt(KEY_CACHED_EXPERIMENT_ID, experimentId)
            }
            apply()
        }
    }

    private fun fetchRemoteFlagInfoFromFlagsmith(identifier: String): EvaluatedFlagInfo? {
        var connection: HttpURLConnection? = null
        return try {
            val encodedId = URLEncoder.encode(identifier, "UTF-8")
            val endpoint = "$FLAGSMITH_API_BASE/identities/?identifier=$encodedId"
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("X-Environment-Key", envKey)
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", SDK_VERSION)
                setRequestProperty("Flagsmith-SDK-User-Agent", SDK_VERSION)
            }

            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            Log.d(TAG, "GET $endpoint -> HTTP $code | Response: $body")

            if (code in 200..299) {
                val root = JSONObject(body)
                val flagsArray = root.optJSONArray("flags") ?: JSONArray()

                for (i in 0 until flagsArray.length()) {
                    val flagObj = flagsArray.getJSONObject(i)
                    val featureObj = flagObj.optJSONObject("feature")
                    val featureName = featureObj?.optString("name").orEmpty()
                    if (featureName == FLAG_REMINDER_TYPE) {
                        val featId = featureObj?.optInt("id")
                        val rawFeatureValue = flagObj.optString("feature_state_value", "")
                        val rawVariantKey = if (flagObj.has("variant") && !flagObj.isNull("variant")) {
                            flagObj.optString("variant", "")
                        } else {
                            ""
                        }

                        val metadataObj = flagObj.optJSONObject("metadata")
                        val expObj = metadataObj?.optJSONObject("experiment")
                        val expId = if (expObj != null && expObj.has("id") && !expObj.isNull("id")) {
                            expObj.optInt("id")
                        } else {
                            null
                        }
                        val inExp = expObj?.optBoolean("in_experiment", true) ?: true

                        val uiVariant = normalizeUiVariant(rawFeatureValue.ifBlank { rawVariantKey })
                        val exposureKey = rawVariantKey.ifBlank {
                            if (uiVariant == VARIANT_NOTES) VARIANT_NOTES else "control"
                        }

                        Log.d(
                            TAG,
                            "Evaluated $FLAG_REMINDER_TYPE for $identifier -> uiVariant=$uiVariant, " +
                                "exposureVariantKey=$exposureKey, experimentId=$expId, inExperiment=$inExp"
                        )

                        return EvaluatedFlagInfo(
                            uiVariant = uiVariant,
                            exposureVariantKey = exposureKey,
                            featureId = featId,
                            experimentId = expId,
                            inExperiment = inExp
                        )
                    }
                }
                null
            } else {
                Log.e(TAG, "Failed to fetch identity flags for $identifier: HTTP $code | $body")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception fetching identity flags for $identifier", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun normalizeUiVariant(raw: String): String {
        return when (raw.trim().lowercase(Locale.US)) {
            VARIANT_NOTES -> VARIANT_NOTES
            VARIANT_NORMAL, "control" -> VARIANT_NORMAL
            else -> if (raw.contains("note", ignoreCase = true)) VARIANT_NOTES else VARIANT_NORMAL
        }
    }

    /**
     * Immediately flushes all buffered exposure and conversion events to
     * https://events.api.flagsmith.com/v1/events using the exact Flagsmith EventProcessor JSON schema.
     */
    suspend fun flushEvents() = withContext(Dispatchers.IO) {
        if (eventBuffer.isEmpty()) return@withContext

        val batch = mutableListOf<QueuedEvent>()
        while (true) {
            val item = eventBuffer.poll() ?: break
            batch.add(item)
        }
        if (batch.isEmpty()) return@withContext

        val eventsJsonArray = JSONArray()
        batch.forEach { ev ->
            val metadataObj = JSONObject()
            ev.metadata.forEach { (k, v) ->
                if (v != null) metadataObj.put(k, v)
            }

            val traitsVal: Any = if (ev.traits != null) {
                JSONObject().apply {
                    ev.traits.forEach { (k, v) -> put(k, v) }
                }
            } else {
                JSONObject.NULL
            }

            // Exact schema produced by com.flagsmith.threads.EventProcessor.bufferEvent
            val evObj = JSONObject().apply {
                put("event", ev.eventName)
                put("feature_name", ev.featureName ?: JSONObject.NULL)
                put("identifier", ev.identifier)
                put("value", ev.value ?: JSONObject.NULL)
                put("traits", traitsVal)
                put("metadata", metadataObj)
                put("timestamp", ev.timestampMillis)
            }
            eventsJsonArray.put(evObj)
        }

        val payload = JSONObject().apply {
            put("events", eventsJsonArray)
        }.toString()

        val result = postJson(FLAGSMITH_EVENTS_URL, payload)
        val eventNames = batch.joinToString(", ") { "${it.eventName}(id=${it.identifier}, val=${it.value})" }

        if (result.isSuccess) {
            _lastEventStatus.value = "HTTP ${result.statusCode} ${result.responseBody} → $eventNames"
        } else {
            _lastEventStatus.value = "HTTP ${result.statusCode} ERROR (${result.responseBody}) → $eventNames"
        }

        // Also send flag analytics counter if we have the feature ID and an exposure occurred
        val featId = _featureId.value
        if (featId != null && batch.any { it.eventName == EVENT_EXPOSURE }) {
            val analyticsPayload = JSONObject().apply {
                put(featId.toString(), 1)
            }.toString()
            postJson("$FLAGSMITH_API_BASE/analytics/flags/", analyticsPayload)
        }
    }

    private fun postJson(endpointUrl: String, jsonBody: String): HttpResult {
        var connection: HttpURLConnection? = null
        return try {
            Log.d(TAG, "POST $endpointUrl | Payload: $jsonBody")
            val url = URL(endpointUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("X-Environment-Key", envKey)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", SDK_VERSION)
                setRequestProperty("Flagsmith-SDK-User-Agent", SDK_VERSION)
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = connection.responseCode
            val responseBody = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            if (code in 200..299) {
                Log.d(TAG, "POST $endpointUrl -> HTTP $code | Response: $responseBody")
            } else {
                Log.e(TAG, "POST $endpointUrl -> HTTP $code | Error Response: $responseBody")
            }

            HttpResult(
                statusCode = code,
                responseBody = responseBody,
                isSuccess = code in 200..299
            )
        } catch (e: Exception) {
            Log.e(TAG, "POST $endpointUrl failed with exception: ${e.message}", e)
            HttpResult(
                statusCode = -1,
                responseBody = e.message ?: "Network error",
                isSuccess = false
            )
        } finally {
            connection?.disconnect()
        }
    }
}
