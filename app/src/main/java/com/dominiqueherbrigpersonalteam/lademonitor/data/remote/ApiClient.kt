package com.dominiqueherbrigpersonalteam.lademonitor.data.remote

import org.json.JSONObject
import com.dominiqueherbrigpersonalteam.lademonitor.LademonitorApp
import com.dominiqueherbrigpersonalteam.lademonitor.R
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DataQualityReport
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.AccountDeletePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.AuthCredentials
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.AuthResponse
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingCurveProfile
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.SessionChargeCurve
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.AuthUser
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingLocation
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingSession
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingSessionPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.CombustionVehicleOut
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.CombustionVehiclePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DeletionsResponse
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DriveBreakdownStats
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.EmailUpdatePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.GeocodeResult
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.LocationPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.NotificationSettingsPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.PasswordChangePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.PasswordResetRequestPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.Provider
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ProviderFee
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ProviderFeePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ProviderPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.RegisterCredentials
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ReimbursementRate
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ReimbursementRatePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.StatsSummary
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TemperatureStats
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.BatteryStats
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ActiveCharging
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TireComparison
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TireOverview
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TireSet
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TireSetPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.Reminder
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ReminderPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TireTreadMeasurement
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.TreadMeasurementPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.Vehicle
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.VehicleCost
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.VehicleCostPayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.VehicleOwnership
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.VehiclePayload
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.VehicleReimbursement
import com.dominiqueherbrigpersonalteam.lademonitor.data.session.SessionManager
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.AppSettings
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.TokenStore
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.lang.reflect.Type
import java.net.URLEncoder
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Hand-rolled REST client, a close port of the iOS `APIClient`: it attaches the bearer token to
 * authenticated calls, extracts `{"detail": ...}` error messages, and on a 401 for an
 * authenticated request invalidates the session (kicking the user back to login).
 *
 * All work happens on [Dispatchers.IO]; callers just `await` the suspend functions.
 */
object ApiClient {

    private val jsonMedia = "application/json".toMediaType()

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun listType(elem: Type): Type = Types.newParameterizedType(List::class.java, elem)

    // MARK: - Request plumbing

    private fun buildRequest(
        path: String,
        method: String,
        body: String?,
        authenticated: Boolean,
        idempotencyKey: String? = null
    ): Request {
        val base = AppSettings.serverUrl() ?: throw ApiException.NotConfigured
        val url = (base + path).toHttpUrlOrNull() ?: throw ApiException.InvalidResponse
        val builder = Request.Builder().url(url).header("Content-Type", "application/json")
        if (authenticated) {
            TokenStore.readToken()?.let { builder.header("Authorization", "Bearer $it") }
        }
        // Lokale ID beim Anlegen: kommt die Antwort nicht an und der Sync
        // wiederholt das POST, liefert der Server (ab 0.51.0) die schon angelegte
        // Zeile statt einer Dublette. Aeltere Server ignorieren den Header.
        idempotencyKey?.let { builder.header("Idempotency-Key", it) }
        val requestBody = when (method) {
            "GET", "DELETE" -> if (body != null) body.toRequestBody(jsonMedia) else null
            else -> (body ?: "").toRequestBody(jsonMedia)
        }
        builder.method(method, requestBody)
        return builder.build()
    }

    private suspend fun <T> send(
        path: String,
        method: String = "GET",
        body: String? = null,
        authenticated: Boolean = true,
        idempotencyKey: String? = null,
        type: Type
    ): T = withContext(Dispatchers.IO) {
        val request = buildRequest(path, method, body, authenticated, idempotencyKey)
        val response = try {
            http.newCall(request).execute()
        } catch (e: Exception) {
            throw ApiException.Network(e)
        }
        response.use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                if (resp.code == 401) {
                    SessionManager.invalidateSessionIfCurrent(
                        request.header("Authorization")?.removePrefix("Bearer ")
                    )
                }
                throw ApiException.Server(resp.code, messageFrom(raw))
            }
            try {
                @Suppress("UNCHECKED_CAST")
                Json.moshi.adapter<Any>(type).fromJson(raw) as T
            } catch (e: Exception) {
                throw ApiException.Decoding(e)
            }
        }
    }

    private suspend fun sendNoContent(
        path: String,
        method: String,
        body: String? = null,
        authenticated: Boolean = true,
        idempotencyKey: String? = null
    ) = withContext(Dispatchers.IO) {
        val request = buildRequest(path, method, body, authenticated, idempotencyKey)
        val response = try {
            http.newCall(request).execute()
        } catch (e: Exception) {
            throw ApiException.Network(e)
        }
        response.use { resp ->
            if (!resp.isSuccessful) {
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    SessionManager.invalidateSessionIfCurrent(
                        request.header("Authorization")?.removePrefix("Bearer ")
                    )
                }
                throw ApiException.Server(resp.code, messageFrom(raw))
            }
        }
    }

    private fun messageFrom(raw: String): String {
        if (raw.isBlank()) return LademonitorApp.appContext.getString(R.string.api_error_unknown)
        return try {
            val map = Json.moshi.adapter<Map<String, Any>>(
                Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            ).fromJson(raw)
            (map?.get("detail") as? String)?.takeIf { it.isNotEmpty() } ?: raw
        } catch (_: Exception) {
            raw
        }
    }

    private inline fun <reified T> encode(value: T): String =
        Json.moshi.adapter(T::class.java).toJson(value)

    /**
     * Like [encode], but keeps `null` fields in the JSON. Needed where the server distinguishes
     * "field absent" from "field explicitly null" - removing the e-mail address is exactly that.
     */
    private inline fun <reified T> encodeKeepingNulls(value: T): String =
        Json.moshi.adapter(T::class.java).serializeNulls().toJson(value)

    // MARK: - Auth

    suspend fun register(username: String, password: String, email: String? = null): AuthResponse =
        send(
            "/api/auth/register", "POST",
            encode(RegisterCredentials(username, password, email)),
            authenticated = false, type = AuthResponse::class.java
        )

    /**
     * [identifier] is the username OR the e-mail address. The JSON field is still called
     * `username` server-side (see `schemas.LoginRequest`) - the name was deliberately kept so
     * existing clients keep working.
     */
    suspend fun login(identifier: String, password: String): AuthResponse =
        send(
            "/api/auth/login", "POST",
            encode(AuthCredentials(identifier, password)),
            authenticated = false, type = AuthResponse::class.java
        )

    suspend fun logout() = sendNoContent("/api/auth/logout", "POST")

    suspend fun fetchMe(): AuthUser = send("/api/auth/me", type = AuthUser::class.java)

    // MARK: - Account (server 0.14.0 and newer)

    /**
     * Changes the own password and returns the new session.
     *
     * The server drops ALL sessions of the user - the own one included - and immediately issues a
     * new one. Since server 0.14.1 it ships that token in the response (like login and
     * registration); before that a bearer client had to sign in a second time.
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): AuthResponse =
        send(
            "/api/auth/password", "PUT",
            encode(PasswordChangePayload(currentPassword, newPassword)),
            type = AuthResponse::class.java
        )

    /**
     * Sets or removes (`email == null`) the own address. A changed address counts as unconfirmed
     * afterwards; the server automatically sends a confirmation link if mail delivery is set up.
     */
    suspend fun updateEmail(email: String?, currentPassword: String): AuthUser =
        send(
            "/api/auth/email", "PUT",
            encodeKeepingNulls(EmailUpdatePayload(email, currentPassword)),
            type = AuthUser::class.java
        )

    suspend fun resendEmailVerification() =
        sendNoContent("/api/auth/email/verify/resend", "POST")

    /**
     * Deletes the own account irrevocably, including all own data on the server (vehicles,
     * charging sessions, providers, charging locations, ...).
     */
    suspend fun deleteAccount(currentPassword: String) =
        sendNoContent("/api/auth/me", "DELETE", encode(AccountDeletePayload(currentPassword)))

    suspend fun updateNotifications(payload: NotificationSettingsPayload): AuthUser =
        send("/api/auth/notifications", "PUT", encode(payload), type = AuthUser::class.java)

    /**
     * Requests a reset link. The server answers with 204 ON PURPOSE - also for an unknown account,
     * a missing or an unconfirmed address. Any distinction would be a directory of all usernames
     * and addresses of this server. So the app must not derive anything from it and shows the same
     * message in every case.
     */
    suspend fun requestPasswordReset(identifier: String) =
        sendNoContent(
            "/api/auth/password-reset/request", "POST",
            encode(PasswordResetRequestPayload(identifier)),
            authenticated = false
        )

    suspend fun checkHealth(): Boolean {
        val map: Map<String, Any> = send(
            "/health", authenticated = false,
            type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
        return map["status"] == "ok"
    }

    /** Version des Servers aus `/health` (seit jeher Teil der Antwort), fuer ServerCapabilities. */
    suspend fun fetchServerVersion(): String? {
        val map: Map<String, Any> = send(
            "/health", authenticated = false,
            type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
        return map["version"] as? String
    }

    // MARK: - Vehicles

    suspend fun fetchVehicles(): List<Vehicle> =
        send("/api/vehicles", type = listType(Vehicle::class.java))

    suspend fun createVehicle(payload: VehiclePayload, idempotencyKey: String? = null): Vehicle =
        send("/api/vehicles", "POST", vehicleBody(payload), idempotencyKey = idempotencyKey, type = Vehicle::class.java)

    suspend fun updateVehicle(id: String, payload: VehiclePayload): Vehicle =
        send("/api/vehicles/$id", "PATCH", vehicleBody(payload), type = Vehicle::class.java)

    /**
     * Die Fahrzeugfelder ohne null (null = unveraendert, ein geleerter Name waere ein Fehler),
     * die Kauf-/Leasingangaben und die Dienstwagen-Angaben dagegen MIT null - sonst liesse sich
     * z.B. ein fester Wertverlust oder ein Kennzeichen nie wieder entfernen. Alles wird zu einem
     * JSON-Objekt zusammengelegt. Ein Server vor 0.32.0 bzw. 0.35.0 ignoriert die unbekannten
     * Felder.
     */
    private fun vehicleBody(payload: VehiclePayload): String {
        if (payload.ownership == null && payload.reimbursement == null) return encode(payload)
        @Suppress("UNCHECKED_CAST")
        val base = Json.moshi.adapter(VehiclePayload::class.java).toJsonValue(payload) as? Map<String, Any?>
            ?: emptyMap()
        val merged = LinkedHashMap<String, Any?>(base)
        payload.ownership?.let { ownership ->
            @Suppress("UNCHECKED_CAST")
            val extra = Json.moshi.adapter(VehicleOwnership::class.java).serializeNulls()
                .toJsonValue(ownership) as? Map<String, Any?> ?: emptyMap()
            merged.putAll(extra)
        }
        payload.reimbursement?.let { reimbursement ->
            @Suppress("UNCHECKED_CAST")
            val extra = Json.moshi.adapter(VehicleReimbursement::class.java).serializeNulls()
                .toJsonValue(reimbursement) as? Map<String, Any?> ?: emptyMap()
            merged.putAll(extra)
        }
        return Json.moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        ).serializeNulls().toJson(merged)
    }

    suspend fun deleteVehicle(id: String) = sendNoContent("/api/vehicles/$id", "DELETE")

    // MARK: - Reifen

    /**
     * Reifensaetze, neueste Montage zuerst. Nur im Server-Modus - Reifen sind
     * bewusst nicht Teil des lokalen Spiegels (siehe Models.kt).
     */
    suspend fun fetchTireSets(vehicleId: String? = null): List<TireSet> =
        send("/api/tires" + query(vehicleId), type = listType(TireSet::class.java))

    /**
     * `encodeKeepingNulls`, nicht `encode`: der Server wendet `exclude_unset`
     * an, ein fehlendes Feld liesse den alten Wert stehen - eine geleerte
     * Marke waere also nicht zu loeschen.
     */
    suspend fun createTireSet(payload: TireSetPayload, idempotencyKey: String? = null): TireSet =
        send("/api/tires", "POST", encodeKeepingNulls(payload), idempotencyKey = idempotencyKey, type = TireSet::class.java)

    suspend fun updateTireSet(id: String, payload: TireSetPayload): TireSet =
        send("/api/tires/$id", "PATCH", encodeKeepingNulls(payload), type = TireSet::class.java)

    suspend fun deleteTireSet(id: String) = sendNoContent("/api/tires/$id", "DELETE")

    /** Profilmessungen, neueste zuerst (Server ab 0.30.0). */
    suspend fun fetchTreadMeasurements(vehicleId: String? = null): List<TireTreadMeasurement> =
        send("/api/tires/tread" + query(vehicleId), type = listType(TireTreadMeasurement::class.java))

    suspend fun createTreadMeasurement(tireSetId: String, payload: TreadMeasurementPayload, idempotencyKey: String? = null): TireTreadMeasurement =
        send("/api/tires/$tireSetId/tread", "POST", encode(payload), idempotencyKey = idempotencyKey, type = TireTreadMeasurement::class.java)

    suspend fun deleteTreadMeasurement(id: String) = sendNoContent("/api/tires/tread/$id", "DELETE")

    /** Bodies genau wie oben kodiert - fuer die Warteschlange, die den fertigen Request speichert. */
    fun tireSetBody(payload: TireSetPayload): String = encodeKeepingNulls(payload)
    fun treadBody(payload: TreadMeasurementPayload): String = encode(payload)

    /** Spielt einen gespeicherten Request aus der Warteschlange ab (TireOutbox). */
    suspend fun sendQueued(method: String, path: String, body: String?, idempotencyKey: String?) =
        sendNoContent(path, method, body, idempotencyKey = idempotencyKey)

    /** Laufleistung, Dauer und Alter je Montage und je Satz. */
    suspend fun fetchTireOverview(vehicleId: String? = null): TireOverview =
        send("/api/tires/overview" + query(vehicleId), type = TireOverview::class.java)

    /** Temperaturbereinigter Verbrauchsvergleich der Saetze. */
    suspend fun fetchTireComparison(vehicleId: String? = null): TireComparison =
        send("/api/tires/comparison" + query(vehicleId), type = TireComparison::class.java)

    private fun query(vehicleId: String?): String =
        if (vehicleId == null) "" else "?vehicle_id=$vehicleId"

    // MARK: - Providers

    suspend fun fetchProviders(): List<Provider> =
        send("/api/providers", type = listType(Provider::class.java))

    suspend fun createProvider(payload: ProviderPayload, idempotencyKey: String? = null): Provider =
        send("/api/providers", "POST", encode(payload), idempotencyKey = idempotencyKey, type = Provider::class.java)

    suspend fun updateProvider(id: String, payload: ProviderPayload): Provider =
        send("/api/providers/$id", "PATCH", encode(payload), type = Provider::class.java)

    suspend fun deleteProvider(id: String) = sendNoContent("/api/providers/$id", "DELETE")

    // MARK: - Grundgebuehren (Server ab 0.27.0)
    //
    // Ein aelterer Server antwortet hier mit 404 - der SyncService faengt das ab und laesst die
    // Gebuehren dann lokal liegen, statt den Sync scheitern zu lassen.

    suspend fun fetchProviderFees(): List<ProviderFee> =
        send("/api/provider-fees", type = listType(ProviderFee::class.java))

    /** `encodeKeepingNulls`: ein geleertes Enddatum (Kuendigung aufgehoben) muss als null ankommen. */
    suspend fun createProviderFee(payload: ProviderFeePayload, idempotencyKey: String? = null): ProviderFee =
        send("/api/provider-fees", "POST", encodeKeepingNulls(payload), idempotencyKey = idempotencyKey, type = ProviderFee::class.java)

    suspend fun updateProviderFee(id: String, payload: ProviderFeePayload): ProviderFee =
        send("/api/provider-fees/$id", "PATCH", encodeKeepingNulls(payload), type = ProviderFee::class.java)

    suspend fun deleteProviderFee(id: String) = sendNoContent("/api/provider-fees/$id", "DELETE")

    // MARK: - Fahrzeugkosten (Server ab 0.32.0)
    //
    // Wie bei den Grundgebuehren: ein aelterer Server antwortet mit 404, der SyncService laesst
    // die Kosten dann lokal liegen.

    suspend fun fetchVehicleCosts(): List<VehicleCost> =
        send("/api/vehicle-costs", type = listType(VehicleCost::class.java))

    /** `encodeKeepingNulls`: Enddatum, km-Stand, Bezeichnung und Notiz muessen sich leeren lassen. */
    suspend fun createVehicleCost(payload: VehicleCostPayload, idempotencyKey: String? = null): VehicleCost =
        send("/api/vehicle-costs", "POST", encodeKeepingNulls(payload), idempotencyKey = idempotencyKey, type = VehicleCost::class.java)

    suspend fun updateVehicleCost(id: String, payload: VehicleCostPayload): VehicleCost =
        send("/api/vehicle-costs/$id", "PATCH", encodeKeepingNulls(payload), type = VehicleCost::class.java)

    suspend fun deleteVehicleCost(id: String) = sendNoContent("/api/vehicle-costs/$id", "DELETE")

    // MARK: - Erstattungssaetze Dienstwagen (Server ab 0.35.0)
    //
    // Wie bei den Fahrzeugkosten: ein aelterer Server antwortet mit 404, der SyncService laesst
    // die Saetze dann lokal liegen. Den Bericht selbst (`/api/reimbursement/report`) rechnet die
    // App immer lokal, damit beide Modi gleich aussehen.

    suspend fun fetchReimbursementRates(): List<ReimbursementRate> =
        send("/api/reimbursement/rates", type = listType(ReimbursementRate::class.java))

    suspend fun createReimbursementRate(payload: ReimbursementRatePayload, idempotencyKey: String? = null): ReimbursementRate =
        send("/api/reimbursement/rates", "POST", encode(payload), idempotencyKey = idempotencyKey, type = ReimbursementRate::class.java)

    suspend fun updateReimbursementRate(id: String, payload: ReimbursementRatePayload): ReimbursementRate =
        send("/api/reimbursement/rates/$id", "PATCH", encode(payload), type = ReimbursementRate::class.java)

    suspend fun deleteReimbursementRate(id: String) = sendNoContent("/api/reimbursement/rates/$id", "DELETE")

    // MARK: - Vergleichsfahrzeug (Server ab 0.36.0)
    //
    // Ein aelterer Server antwortet mit 404 - der SyncService ueberspringt den Abgleich dann still
    // und laesst den lokalen Stand dirty.

    suspend fun fetchCombustionVehicle(): CombustionVehicleOut =
        send("/api/combustion-vehicle", type = CombustionVehicleOut::class.java)

    suspend fun updateCombustionVehicle(payload: CombustionVehiclePayload): CombustionVehicleOut =
        send("/api/combustion-vehicle", "PUT", encode(payload), type = CombustionVehicleOut::class.java)

    // MARK: - Erinnerungen (Server ab 0.33.0)
    //
    // Wie bei den Fahrzeugkosten: ein aelterer Server antwortet mit 404, der SyncService laesst
    // die Erinnerungen dann lokal liegen. "Erledigt" rechnet die App selbst und schickt die neuen
    // Werte per PATCH - `/complete` wird bewusst nicht benutzt, damit beide Modi gleich rechnen.

    suspend fun fetchReminders(): List<Reminder> =
        send("/api/reminders", type = listType(Reminder::class.java))

    /** `encodeKeepingNulls`: Faelligkeit, Wiederholung, Bezeichnung und Notiz muessen sich leeren lassen. */
    suspend fun createReminder(payload: ReminderPayload, idempotencyKey: String? = null): Reminder =
        send("/api/reminders", "POST", encodeKeepingNulls(payload), idempotencyKey = idempotencyKey, type = Reminder::class.java)

    suspend fun updateReminder(id: String, payload: ReminderPayload): Reminder =
        send("/api/reminders/$id", "PATCH", encodeKeepingNulls(payload), type = Reminder::class.java)

    suspend fun deleteReminder(id: String) = sendNoContent("/api/reminders/$id", "DELETE")

    // MARK: - Locations

    suspend fun fetchLocations(): List<ChargingLocation> =
        send("/api/locations", type = listType(ChargingLocation::class.java))

    suspend fun createLocation(payload: LocationPayload, idempotencyKey: String? = null): ChargingLocation =
        send("/api/locations", "POST", encode(payload), idempotencyKey = idempotencyKey, type = ChargingLocation::class.java)

    suspend fun updateLocation(id: String, payload: LocationPayload): ChargingLocation =
        send("/api/locations/$id", "PATCH", encode(payload), type = ChargingLocation::class.java)

    suspend fun deleteLocation(id: String) = sendNoContent("/api/locations/$id", "DELETE")

    // MARK: - Geocoding (server proxy to Nominatim)

    suspend fun forwardGeocode(query: String): List<GeocodeResult> {
        val base = AppSettings.serverUrl() ?: throw ApiException.NotConfigured
        val url = "$base/api/geocode/forward".toHttpUrlOrNull()
            ?.newBuilder()?.addQueryParameter("query", query)?.build()
            ?: throw ApiException.InvalidResponse
        return withContext(Dispatchers.IO) {
            // The token is attached explicitly, like everywhere else: the endpoint sits behind
            // the sign-in requirement. Without the header the call would usually still work via
            // the session cookie - and that implicit side path fails as soon as the cookie store
            // is empty, without the 401 handling in [send] kicking in.
            val builder = Request.Builder().url(url).header("Content-Type", "application/json")
            TokenStore.readToken()?.let { builder.header("Authorization", "Bearer $it") }
            val request = builder.get().build()
            val response = try {
                http.newCall(request).execute()
            } catch (e: Exception) {
                throw ApiException.Network(e)
            }
            response.use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw ApiException.Server(resp.code, messageFrom(raw))
                try {
                    Json.moshi.adapter<List<GeocodeResult>>(listType(GeocodeResult::class.java))
                        .fromJson(raw) ?: emptyList()
                } catch (e: Exception) {
                    throw ApiException.Decoding(e)
                }
            }
        }
    }

    // MARK: - Sessions

    suspend fun fetchSessions(
        vehicleId: String? = null,
        needsReview: Boolean? = null
    ): List<ChargingSession> {
        val query = buildList {
            vehicleId?.let { add("vehicle_id=$it") }
            needsReview?.let { add("needs_review=$it") }
        }
        val path = "/api/sessions" + if (query.isNotEmpty()) "?" + query.joinToString("&") else ""
        return send(path, type = listType(ChargingSession::class.java))
    }

    suspend fun createSession(payload: ChargingSessionPayload, idempotencyKey: String? = null): ChargingSession =
        send("/api/sessions", "POST", encode(payload), idempotencyKey = idempotencyKey, type = ChargingSession::class.java)

    suspend fun updateSession(id: String, payload: ChargingSessionPayload): ChargingSession =
        send("/api/sessions/$id", "PATCH", encode(payload), type = ChargingSession::class.java)

    suspend fun deleteSession(id: String) = sendNoContent("/api/sessions/$id", "DELETE")

    // MARK: - Sync

    /**
     * Serverseitige Loeschungen seit [since] (der `server_time`-Wert des vorherigen Aufrufs,
     * roh durchgereicht — siehe [DeletionsResponse]). Ohne [since] kommen alle; das ist der
     * erste Abgleich eines Geraets.
     */
    suspend fun fetchDeletions(since: String? = null): DeletionsResponse {
        val path = "/api/sync/deletions" +
            if (since.isNullOrEmpty()) "" else "?since=" + URLEncoder.encode(since, "UTF-8")
        return send(path, type = DeletionsResponse::class.java)
    }

    // MARK: - Stats (server-side; the app normally computes stats locally)

    suspend fun fetchStatsSummary(vehicleId: String? = null): StatsSummary {
        val path = "/api/stats/summary" + if (vehicleId != null) "?vehicle_id=$vehicleId" else ""
        return send(path, type = StatsSummary::class.java)
    }

    /**
     * Verbrauch gegen Aussentemperatur (Streudiagramm, Klassenmittel, Ausgleichsgerade,
     * Jahreszeiten). Nur im Server-Modus verfuegbar — die Rechnung liegt bewusst allein auf
     * dem Server, siehe [TemperatureStats].
     *
     * Der Zeitraumfilter geht hier als `start_date`/`end_date` mit (reines Datum, keine
     * Uhrzeit) — anders als bei der Zusammenfassung, die aus dem lokalen Spiegel kommt und
     * dort gefiltert wird.
     */
    /** Mehrverbrauch je Fahrt nach Tempo und Temperatur (Server ab 0.47.0), nur Server-Modus. */
    suspend fun fetchDriveBreakdown(vehicleId: String): DriveBreakdownStats =
        send("/api/stats/drive-breakdown?vehicle_id=$vehicleId", type = DriveBreakdownStats::class.java)

    suspend fun fetchTemperatureStats(
        vehicleId: String? = null,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null
    ): TemperatureStats {
        val params = buildList {
            if (vehicleId != null) add("vehicle_id=$vehicleId")
            if (startDate != null) add("start_date=$startDate")
            if (endDate != null) add("end_date=$endDate")
        }
        val path = "/api/stats/temperature" + if (params.isEmpty()) "" else "?" + params.joinToString("&")
        return send(path, type = TemperatureStats::class.java)
    }

    /** Akku-Index und Ladeverluste je Fahrzeug (Server ab 0.28.0). Nur im Server-Modus. */
    suspend fun fetchBatteryStats(): BatteryStats =
        send("/api/stats/battery", type = BatteryStats::class.java)

    /**
     * Ladekurve eines Vorgangs (Server ab 0.60.0). `null`, wenn der Vorgang keine hat (404) - der
     * Normalfall bei Handeintraegen und BMW.
     */
    suspend fun fetchSessionCurve(sessionId: String): SessionChargeCurve? =
        try {
            send("/api/sessions/$sessionId/curve", type = SessionChargeCurve::class.java)
        } catch (e: ApiException.Server) {
            if (e.statusCode == 404) null else throw e
        }

    /** Leistung ueber dem Akkustand aus allen Ladekurven (Server ab 0.60.0). */
    suspend fun fetchChargingCurveProfile(vehicleId: String? = null): ChargingCurveProfile =
        send(
            "/api/stats/charging-curve" + (vehicleId?.let { "?vehicle_id=$it" } ?: ""),
            type = ChargingCurveProfile::class.java
        )

    // MARK: - Datenqualitaet (Server ab 0.59.0)

    suspend fun fetchDataQuality(): DataQualityReport =
        send("/api/data-quality", type = DataQualityReport::class.java)

    /** "Als geprüft markieren": merkt sich die aktuellen Funde einer Pruefung. */
    suspend fun markDataQualityReviewed(check: String) =
        sendNoContent("/api/data-quality/$check/review", "POST")

    /** Hebt "geprüft" fuer eine Pruefung wieder auf. */
    suspend fun unmarkDataQualityReviewed(check: String) =
        sendNoContent("/api/data-quality/$check/review", "DELETE")

    /**
     * Fuehrt zwei Vorgaenge zusammen; [dropId] wird auf dem Server geloescht (Grabstein, der
     * naechste Sync raeumt ihn auch lokal weg).
     */
    suspend fun mergeDuplicateSessions(keepId: String, dropId: String) =
        sendNoContent(
            "/api/data-quality/merge", "POST",
            JSONObject(mapOf("keep_id" to keepId, "drop_id" to dropId)).toString()
        )

    suspend fun undoDataQualityMerge(id: String) =
        sendNoContent("/api/data-quality/merge/$id/undo", "POST")

    /** Verwirft den offenen Vorgang einer Quelle bzw. die HA-Startmeldung. */
    suspend fun discardOpenSession(source: String, vehicleId: String) =
        sendNoContent(
            "/api/data-quality/discard-open", "POST",
            JSONObject(mapOf("source" to source, "vehicle_id" to vehicleId)).toString()
        )

    /** Laufende Ladevorgaenge (Server ab 0.45.0), nur im Server-Modus - siehe [ActiveCharging]. */
    suspend fun fetchActiveSessions(): List<ActiveCharging> =
        send("/api/sessions/active", type = listType(ActiveCharging::class.java))
}
