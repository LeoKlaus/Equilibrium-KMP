package me.wehrfritz.equilibrium.hub

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import me.wehrfritz.equilibrium.api.EquilibriumApiHandler
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.equilibriumHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HubConnectionHandlerTest {

    private val recorded = mutableListOf<HttpRequestData>()

    private fun handlerWithHub(
        respond: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): HubConnectionHandler = HubConnectionHandler(
        store = InMemoryHubStore(DiscoveredService(name = "Hub", host = "hub.local", port = 8000)),
        apiHandlerFactory = { service ->
            EquilibriumApiHandler(
                service.host,
                service.port,
                equilibriumHttpClient(MockEngine { req -> recorded += req; respond(req) }),
            )
        },
    )

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun restoresApiHandlerFromStoreOnInit() {
        assertNotNull(handlerWithHub { json("[]") }.apiHandler.value)
    }

    @Test
    fun withoutHubMethodsThrowNoApiHandler() = runTest {
        val handler = HubConnectionHandler(store = InMemoryHubStore())
        assertNull(handler.apiHandler.value)
        assertFailsWith<HubConnectionException.NoApiHandler> { handler.getScenes() }
    }

    @Test
    fun getScenesCachesIntoStateFlowAndHitsEndpoint() = runTest {
        val handler = handlerWithHub { json("""[{"id":1,"name":"Movie"},{"id":2,"name":"Music"}]""") }

        val result = handler.getScenes()

        assertEquals(listOf("Movie", "Music"), result.map { it.name })
        assertEquals(result, handler.scenes.value)
        assertEquals("/scenes", recorded.single().url.encodedPath)
    }

    @Test
    fun getDevicesCachesIntoStateFlow() = runTest {
        val handler = handlerWithHub { json("""[{"name":"TV","type":"display"}]""") }

        handler.getDevices()

        assertEquals(listOf("TV"), handler.devices.value.map { it.name })
    }

    @Test
    fun updateSceneWithoutIdThrowsInvalidInput() = runTest {
        val handler = handlerWithHub { json("{}") }
        assertFailsWith<HubConnectionException.InvalidInput> {
            handler.updateScene(Scene(id = null, name = "x"))
        }
    }

    @Test
    fun sendCommandPostsToSendEndpoint() = runTest {
        val handler = handlerWithHub { respond("", HttpStatusCode.NoContent) }

        handler.sendCommand(42)

        assertEquals(HttpMethod.Post, recorded.single().method)
        assertEquals("/commands/42/send", recorded.single().url.encodedPath)
    }

    @Test
    fun switchToHubUpdatesHandlerAndPersists() {
        val store = InMemoryHubStore()
        val handler = HubConnectionHandler(
            store = store,
            apiHandlerFactory = { s ->
                EquilibriumApiHandler(s.host, s.port, equilibriumHttpClient(MockEngine { respond("") }))
            },
        )
        assertNull(handler.apiHandler.value)

        val service = DiscoveredService(name = "New", host = "10.0.0.5", port = 9000)
        handler.switchToHub(service)

        assertNotNull(handler.apiHandler.value)
        assertEquals(service, store.loadCurrentHub())
    }

    @Test
    fun discoveredServiceRawValueRoundTrips() {
        val service = DiscoveredService(name = "Living Room", host = "192.168.1.20", port = 8000)
        assertEquals(service, DiscoveredService.fromRawValue(service.toRawValue()))
        assertNull(DiscoveredService.fromRawValue("not json"))
    }
}
