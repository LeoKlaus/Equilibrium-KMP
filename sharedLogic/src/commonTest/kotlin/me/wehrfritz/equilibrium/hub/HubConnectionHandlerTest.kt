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
import me.wehrfritz.equilibrium.api.Device
import me.wehrfritz.equilibrium.api.DeviceType
import me.wehrfritz.equilibrium.api.EquilibriumApiHandler
import me.wehrfritz.equilibrium.api.Layout
import me.wehrfritz.equilibrium.api.LayoutPage
import me.wehrfritz.equilibrium.api.Scene
import me.wehrfritz.equilibrium.api.equilibriumHttpClient
import me.wehrfritz.equilibrium.storage.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HubConnectionHandlerTest {

    private val recorded = mutableListOf<HttpRequestData>()

    private fun handler(
        repository: HubRepository,
        respond: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): HubConnectionHandler = HubConnectionHandler(
        repository = repository,
        apiHandlerFactory = { service ->
            EquilibriumApiHandler(
                service.host,
                service.port,
                equilibriumHttpClient(MockEngine { req -> recorded += req; respond(req) }),
            )
        },
    )

    private fun repoWithSelectedHub(): HubRepository = HubRepository(InMemoryKeyValueStore()).apply {
        selectHub(DiscoveredService(name = "Hub", host = "hub.local", port = 8000))
    }

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun restoresApiHandlerFromSelectedHubOnInit() {
        assertNotNull(handler(repoWithSelectedHub()) { json("[]") }.apiHandler.value)
    }

    @Test
    fun withoutHubMethodsThrowNoApiHandler() = runTest {
        val h = handler(HubRepository(InMemoryKeyValueStore())) { json("[]") }
        assertNull(h.apiHandler.value)
        assertFailsWith<HubConnectionException.NoApiHandler> { h.getScenes() }
    }

    @Test
    fun getScenesCachesIntoStateFlowAndHitsEndpoint() = runTest {
        val h = handler(repoWithSelectedHub()) {
            json("""[{"id":1,"name":"Movie"},{"id":2,"name":"Music"}]""")
        }

        val result = h.getScenes()

        assertEquals(listOf("Movie", "Music"), result.map { it.name })
        assertEquals(result, h.scenes.value)
        assertEquals("/scenes/", recorded.single().url.encodedPath)
    }

    @Test
    fun switchingHubClearsCachedScenesAndDevices() = runTest {
        val h = handler(repoWithSelectedHub()) { json("""[{"id":1,"name":"Movie","type":"display"}]""") }
        h.getScenes()
        h.getDevices()

        h.switchToHub(DiscoveredService(name = "Other", host = "other.local", port = 8000))

        assertEquals(emptyList(), h.scenes.value)
        assertEquals(emptyList(), h.devices.value)
    }

    @Test
    fun getDevicesCachesIntoStateFlow() = runTest {
        val h = handler(repoWithSelectedHub()) { json("""[{"name":"TV","type":"display"}]""") }

        h.getDevices()

        assertEquals(listOf("TV"), h.devices.value.map { it.name })
    }

    @Test
    fun createSceneAppendsToScenesFlow() = runTest {
        val h = handler(repoWithSelectedHub()) { req ->
            if (req.method == HttpMethod.Get) json("""[{"id":1,"name":"Movie"}]""")
            else json("""{"id":2,"name":"Music"}""")
        }
        h.getScenes()

        val created = h.createScene(Scene(name = "Music"))

        assertEquals(2, created.id)
        assertEquals(listOf("Movie", "Music"), h.scenes.value.map { it.name })
    }

    @Test
    fun deleteSceneRemovesFromScenesFlow() = runTest {
        val h = handler(repoWithSelectedHub()) { req ->
            if (req.method == HttpMethod.Get) json("""[{"id":1,"name":"Movie"},{"id":2,"name":"Music"}]""")
            else respond("", HttpStatusCode.NoContent)
        }
        h.getScenes()

        h.deleteScene(1)

        assertEquals(listOf("Music"), h.scenes.value.map { it.name })
    }

    @Test
    fun updateSceneReplacesEntryInScenesFlow() = runTest {
        val h = handler(repoWithSelectedHub()) { req ->
            if (req.method == HttpMethod.Get) json("""[{"id":1,"name":"Movie"},{"id":2,"name":"Music"}]""")
            else json("""{"id":2,"name":"Jazz"}""")
        }
        h.getScenes()

        h.updateScene(Scene(id = 2, name = "Jazz"))

        assertEquals(listOf("Movie", "Jazz"), h.scenes.value.map { it.name })
    }

    @Test
    fun deviceMutationsKeepDevicesFlowInSync() = runTest {
        val h = handler(repoWithSelectedHub()) { req ->
            when (req.method) {
                HttpMethod.Get -> json("""[{"id":1,"name":"TV","type":"display"}]""")
                HttpMethod.Post -> json("""{"id":2,"name":"Amp","type":"amplifier"}""")
                HttpMethod.Patch -> json("""{"id":2,"name":"Receiver","type":"amplifier"}""")
                else -> respond("", HttpStatusCode.NoContent)
            }
        }
        h.getDevices()

        h.createDevice(Device(name = "Amp", type = DeviceType.AMPLIFIER))
        assertEquals(listOf("TV", "Amp"), h.devices.value.map { it.name })

        h.updateDevice(Device(id = 2, name = "Receiver", type = DeviceType.AMPLIFIER))
        assertEquals(listOf("TV", "Receiver"), h.devices.value.map { it.name })

        h.deleteDevice(1)
        assertEquals(listOf("Receiver"), h.devices.value.map { it.name })
    }

    @Test
    fun updateSceneWithoutIdThrowsInvalidInput() = runTest {
        val h = handler(repoWithSelectedHub()) { json("{}") }
        assertFailsWith<HubConnectionException.InvalidInput> {
            h.updateScene(Scene(id = null, name = "x"))
        }
    }

    @Test
    fun sendCommandPostsToSendEndpoint() = runTest {
        val h = handler(repoWithSelectedHub()) { respond("", HttpStatusCode.NoContent) }

        h.sendCommand(42)

        assertEquals(HttpMethod.Post, recorded.single().method)
        assertEquals("/commands/42/send", recorded.single().url.encodedPath)
    }

    @Test
    fun switchToHubConnectsAndPersistsToRepository() {
        val repo = HubRepository(InMemoryKeyValueStore())
        val h = handler(repo) { respond("") }
        assertNull(h.apiHandler.value)

        val service = DiscoveredService(name = "New", host = "10.0.0.5", port = 9000)
        h.switchToHub(service)

        assertNotNull(h.apiHandler.value)
        assertEquals(service, repo.currentHub.value)
        assertEquals(listOf(service), repo.hubs.value)
    }

    @Test
    fun repositorySurvivesReconstructionFromSameStore() {
        val store = InMemoryKeyValueStore()
        val a = DiscoveredService(name = "A", host = "10.0.0.1", port = 8000)
        val b = DiscoveredService(name = "B", host = "10.0.0.2", port = 8000)
        HubRepository(store).apply { addHub(a); selectHub(b) }

        val reloaded = HubRepository(store)

        assertEquals(listOf(a, b), reloaded.hubs.value)
        assertEquals(b, reloaded.currentHub.value)
    }

    @Test
    fun testConnectionHitsInfoWithoutSelecting() = runTest {
        val repo = HubRepository(InMemoryKeyValueStore())
        val h = handler(repo) { json("""{"version":"0.9.5"}""") }

        val info = h.testConnection(DiscoveredService(name = "H", host = "hub.local", port = 8000))

        assertEquals("0.9.5", info.version)
        assertEquals("/info", recorded.single().url.encodedPath)
        assertNull(repo.currentHub.value)
        assertEquals(emptyList(), repo.hubs.value)
    }

    @Test
    fun removeCurrentHubClearsSelection() {
        val repo = HubRepository(InMemoryKeyValueStore())
        val service = DiscoveredService(name = "A", host = "10.0.0.1", port = 8000)
        repo.selectHub(service)

        repo.removeHub(service)

        assertNull(repo.currentHub.value)
        assertEquals(emptyList(), repo.hubs.value)
    }

    private val layoutResponse = """{"is_default":true,"layout":{"columns":5,"pages":[{"id":"page-1","rows":1,"cells":[]}]}}"""

    @Test
    fun layoutMethodsUseTheDeviceAndSceneLayoutEndpoints() = runTest {
        val h = handler(repoWithSelectedHub()) { json(layoutResponse) }
        val layout = Layout(columns = 5, pages = listOf(LayoutPage("page-1", 1)))

        h.getDeviceLayout(1)
        h.saveDeviceLayout(1, layout)
        h.resetDeviceLayout(1)
        h.getSceneLayout(2)
        h.saveSceneLayout(2, layout)
        h.resetSceneLayout(2)

        assertEquals(
            listOf(
                HttpMethod.Get to "/devices/1/layout", HttpMethod.Put to "/devices/1/layout",
                HttpMethod.Delete to "/devices/1/layout", HttpMethod.Get to "/scenes/2/layout",
                HttpMethod.Put to "/scenes/2/layout", HttpMethod.Delete to "/scenes/2/layout",
            ),
            recorded.map { it.method to it.url.encodedPath },
        )
    }

    @Test
    fun layoutCatalogIsFetchedFromTheComponentsEndpoint() = runTest {
        val h = handler(repoWithSelectedHub()) {
            json("""{"max_columns":12,"max_rows":30,"max_pages":8,"components":[]}""")
        }

        assertEquals(12, h.getLayoutCatalog().maxColumns)
        assertEquals("/layout/components", recorded.single().url.encodedPath)
    }
}
