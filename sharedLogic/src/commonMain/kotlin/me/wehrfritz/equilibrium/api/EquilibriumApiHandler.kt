package me.wehrfritz.equilibrium.api

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRedirect
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Ported from `EquilibriumAPI/EquilibriumAPIHandler.swift`. */

/** Mirrors Swift's `EquilibriumAPIError` plus a wrapper for a thrown [HttpValidationError]. */
sealed class EquilibriumApiException(message: String?, cause: Throwable? = null) : Exception(message, cause) {

    class InvalidHostAndPort(hostAndPort: String) :
        EquilibriumApiException("Invalid host/port: $hostAndPort")

    class NoValidServerResponse :
        EquilibriumApiException("No valid server response")

    class UnexpectedServerResponse(val statusCode: Int, val response: String?) :
        EquilibriumApiException("Unexpected server response ($statusCode)" + (response?.let { ": $it" } ?: ""))

    /**
     * The request never got a response. Ktor's JS engine reports this (e.g. a CORS or connection
     * failure) as a plain `Error`, which `catch (e: Exception)` doesn't see, so it's wrapped here.
     */
    class Network(cause: Error) : EquilibriumApiException("Network request failed: ${cause.message}", cause)

    /** The server returned a FastAPI 422 body. */
    class Validation(val error: HttpValidationError) :
        EquilibriumApiException("Request validation failed: ${error.detail}")
}

/** JSON config shared by the Ktor client and the manual error-body parse. */
internal val equilibriumJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/**
 * For PATCH bodies. The hub treats a missing field as "leave unchanged" and an explicit null as "clear it", and
 * the apps send the whole edited object, so a field the user emptied has to be written out as null.
 */
@PublishedApi
internal val equilibriumPatchJson: Json = Json(equilibriumJson) {
    explicitNulls = true
    encodeDefaults = true
}

private val equilibriumClientConfig: HttpClientConfig<*>.() -> Unit = {
    install(ContentNegotiation) { json(equilibriumJson) }
    install(WebSockets)
    install(HttpRedirect) { checkHttpMethod = false }
    expectSuccess = false
}

/** Default client; picks the engine on the classpath for the current target. */
fun defaultEquilibriumHttpClient(): HttpClient = HttpClient(equilibriumClientConfig)

/** For tests: a client backed by an explicit engine (e.g. `MockEngine`). */
fun equilibriumHttpClient(engine: HttpClientEngine): HttpClient =
    HttpClient(engine, equilibriumClientConfig)

class EquilibriumApiHandler(
    host: String,
    port: Int,
    @PublishedApi internal val client: HttpClient = defaultEquilibriumHttpClient(),
) {
    @PublishedApi internal val baseUrl: String = "http://$host:$port"
    private val wsHost: String = "$host:$port"

    init {
        if (host.isBlank() || port !in 1..65535 || host.any { it.isWhitespace() }) {
            throw EquilibriumApiException.InvalidHostAndPort(wsHost)
        }
    }

    // --- Swift: get(endpoint:) async throws -> Data ---
    @Throws(CancellationException::class, Exception::class)
    suspend fun get(endpoint: ApiEndpoint): ByteArray =
        executeRequest(endpoint, HttpMethod.Get).body()

    // --- Swift: get<T: Decodable>(endpoint:) async throws -> T ---
    suspend inline fun <reified T> getAs(endpoint: ApiEndpoint): T =
        executeRequest(endpoint, HttpMethod.Get).body()

    /** GET `/info` — the instance-side health check (see also [Companion.testConnection]). */
    @Throws(CancellationException::class, Exception::class)
    suspend fun serverInfo(): ServerInfo = getAs(ApiEndpoint.Info)

    // --- Swift: patch<T: Codable>(endpoint:, object:) async throws -> T ---
    suspend inline fun <reified T> patch(endpoint: ApiEndpoint, body: T): T =
        executeRequest(endpoint, HttpMethod.Patch) {
            setBody(TextContent(equilibriumPatchJson.encodeToString(body), ContentType.Application.Json))
        }.body()

    suspend inline fun <reified B, reified R> put(endpoint: ApiEndpoint, body: B): R =
        executeRequest(endpoint, HttpMethod.Put) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()

    // --- Swift: post(endpoint:) async throws ---
    @Throws(CancellationException::class, Exception::class)
    suspend fun post(endpoint: ApiEndpoint) {
        executeRequest(endpoint, HttpMethod.Post)
    }

    // --- Swift: post<T: Codable>(endpoint:, object:) async throws -> T ---
    suspend inline fun <reified T> post(endpoint: ApiEndpoint, body: T): T =
        executeRequest(endpoint, HttpMethod.Post) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.body()

    // --- Swift: delete(endpoint:) async throws ---
    @Throws(CancellationException::class, Exception::class)
    suspend fun delete(endpoint: ApiEndpoint) {
        executeRequest(endpoint, HttpMethod.Delete)
    }

    suspend inline fun <reified T> deleteAs(endpoint: ApiEndpoint): T =
        executeRequest(endpoint, HttpMethod.Delete).body()

    /**
     * Swift takes a `fileURL: URL` and reads it; `commonMain` has no filesystem, so the
     * caller supplies the bytes. Field name is `file`, matching the Swift implementation.
     */
    suspend inline fun <reified T> postMultipartForm(
        endpoint: ApiEndpoint,
        fileName: String,
        fileContentType: String,
        fileBytes: ByteArray,
    ): T = executeRequest(endpoint, HttpMethod.Post) {
        setBody(
            MultiPartFormDataContent(
                formData {
                    append(
                        key = "file",
                        value = fileBytes,
                        headers = Headers.build {
                            append(HttpHeaders.ContentType, fileContentType)
                            append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                        },
                    )
                },
            ),
        )
    }.body()

    /**
     * Swift returns a `URLSessionWebSocketTask`; the Ktor equivalent is an open session.
     * Caller drives `incoming` / `send` and is responsible for closing it.
     */
    @Throws(CancellationException::class, Exception::class)
    suspend fun openWebSocket(endpoint: ApiEndpoint): DefaultClientWebSocketSession =
        reachable { client.webSocketSession { url("ws://$wsHost${endpoint.path}") } }

    /** Closes the underlying client. Do not call when a shared client was injected. */
    fun close() = client.close()

    @PublishedApi
    internal suspend fun executeRequest(
        endpoint: ApiEndpoint,
        method: HttpMethod,
        configure: HttpRequestBuilder.() -> Unit = {},
    ): HttpResponse {
        val response = reachable {
            client.request(baseUrl + endpoint.path) {
                this.method = method
                configure()
            }
        }
        if (response.status.isSuccess()) return response

        val body = runCatching { response.bodyAsText() }.getOrNull()
        if (body != null) {
            runCatching { equilibriumJson.decodeFromString<HttpValidationError>(body) }
                .getOrNull()
                ?.let { throw EquilibriumApiException.Validation(it) }
        }
        throw EquilibriumApiException.UnexpectedServerResponse(response.status.value, body)
    }

    companion object {
        // --- Swift: static testConnection(host:port:) async throws -> ServerInfo ---
        @Throws(CancellationException::class, Exception::class)
        suspend fun testConnection(
            host: String,
            port: Int,
            client: HttpClient? = null,
        ): ServerInfo {
            val http = client ?: defaultEquilibriumHttpClient()
            return try {
                reachable { http.get("http://$host:$port${ApiEndpoint.Info.path}").body() }
            } finally {
                if (client == null) http.close()
            }
        }
    }
}

private inline fun <T> reachable(request: () -> T): T = try {
    request()
} catch (e: Error) {
    throw EquilibriumApiException.Network(e)
}
