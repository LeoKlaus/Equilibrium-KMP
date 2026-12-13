package me.wehrfritz.equilibrium.api

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EquilibriumApiHandlerTest {

    private val recorded = mutableListOf<HttpRequestData>()

    private fun handler(
        response: MockRequestHandleScope.(HttpRequestData) -> io.ktor.client.request.HttpResponseData,
    ): EquilibriumApiHandler {
        val engine = MockEngine { request ->
            recorded += request
            response(request)
        }
        return EquilibriumApiHandler("hub.local", 8000, equilibriumHttpClient(engine))
    }

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    @Test
    fun getAsDecodesListAndUsesEndpointPath() = runTest {
        val api = handler { json("""[{"name":"TV","type":"display"},{"name":"Amp","type":"amplifier"}]""") }

        val devices = api.getAs<List<Device>>(ApiEndpoint.Devices)

        assertEquals(listOf("TV", "Amp"), devices.map { it.name })
        assertEquals(HttpMethod.Get, recorded.single().method)
        assertEquals("/devices/", recorded.single().url.encodedPath)
    }

    @Test
    fun postWithBodySerializesAndReturnsDecoded() = runTest {
        val api = handler { req ->
            val sent = (req.body as TextContent).text
            json(sent, HttpStatusCode.Created) // echo the request body back
        }
        val newDevice = Device(name = "Blu-ray", type = DeviceType.PLAYER)

        val created = api.post<Device>(ApiEndpoint.Devices, newDevice)

        assertEquals(newDevice, created)
        val sent = (recorded.single().body as TextContent)
        assertEquals(HttpMethod.Post, recorded.single().method)
        assertTrue(sent.contentType.match("application/json"))
        assertTrue("\"name\":\"Blu-ray\"" in sent.text)
        assertTrue("\"manufacturer\"" !in sent.text) // explicitNulls = false drops nulls
    }

    @Test
    fun patchSendsPatchMethod() = runTest {
        val api = handler { req -> json((req.body as TextContent).text) }

        api.patch<Device>(ApiEndpoint.Device(3), Device(id = 3, name = "TV", type = DeviceType.DISPLAY))

        assertEquals(HttpMethod.Patch, recorded.single().method)
        assertEquals("/devices/3", recorded.single().url.encodedPath)
    }

    @Test
    fun patchSendsClearedFieldsAsExplicitNulls() = runTest {
        val api = handler { req -> json((req.body as TextContent).text) }

        api.patch<Device>(ApiEndpoint.Device(3), Device(id = 3, name = "TV", type = DeviceType.DISPLAY))

        val sent = (recorded.single().body as TextContent).text
        assertTrue("\"symbol\":null" in sent, sent)
        assertTrue("\"bluetooth_address\":null" in sent, sent)
        assertTrue("\"image_id\":null" in sent, sent)
    }

    @Test
    fun postStillOmitsNulls() = runTest {
        val api = handler { req -> json((req.body as TextContent).text) }

        api.post<Device>(ApiEndpoint.Devices, Device(name = "TV", type = DeviceType.DISPLAY))

        assertTrue("symbol" !in (recorded.single().body as TextContent).text)
    }

    @Test
    fun putSendsTheBodyAndDecodesADifferentResponseType() = runTest {
        val api = handler { json("""{"is_default":false,"layout":{"pages":[{"id":"p","columns":5,"rows":1}]}}""") }
        val layout = Layout(pages = listOf(LayoutPage("p", 5, 1)))

        val response: LayoutResponse = api.put(ApiEndpoint.DeviceLayout(3), layout)

        assertEquals(layout, response.layout)
        assertEquals(HttpMethod.Put, recorded.single().method)
        assertEquals("/devices/3/layout", recorded.single().url.encodedPath)
        assertTrue("\"columns\":5" in (recorded.single().body as TextContent).text)
    }

    @Test
    fun deleteAsDecodesTheResponseBody() = runTest {
        val api = handler { json("""{"is_default":true,"layout":{"pages":[{"id":"p","columns":5,"rows":1}]}}""") }

        val response = api.deleteAs<LayoutResponse>(ApiEndpoint.SceneLayout(2))

        assertTrue(response.isDefault)
        assertEquals(HttpMethod.Delete, recorded.single().method)
        assertEquals("/scenes/2/layout", recorded.single().url.encodedPath)
    }

    @Test
    fun transportErrorsThatAreNotExceptionsBecomeNetworkExceptions() = runTest {
        val api = handler { throw Error("Fail to fetch") }

        val ex = assertFailsWith<EquilibriumApiException.Network> { api.getAs<List<Device>>(ApiEndpoint.Devices) }

        assertEquals("Network request failed: Fail to fetch", ex.message)
    }

    @Test
    fun postWithoutBodyHitsSendEndpoint() = runTest {
        val api = handler { respond("", HttpStatusCode.NoContent) }

        api.post(ApiEndpoint.SendCommand(42))

        assertEquals(HttpMethod.Post, recorded.single().method)
        assertEquals("/commands/42/send", recorded.single().url.encodedPath)
    }

    @Test
    fun validationErrorBodyBecomesValidationException() = runTest {
        val api = handler {
            json(
                """{"detail":[{"type":"missing","loc":["body","name"],"msg":"field required"}]}""",
                HttpStatusCode.UnprocessableEntity,
            )
        }

        val ex = assertFailsWith<EquilibriumApiException.Validation> {
            api.getAs<Device>(ApiEndpoint.Device(1))
        }
        assertEquals("field required", ex.error.detail.single().msg)
        assertEquals(listOf("body", "name"), ex.error.detail.single().loc)
    }

    @Test
    fun otherErrorStatusBecomesUnexpectedServerResponse() = runTest {
        val api = handler { respond("boom", HttpStatusCode.InternalServerError) }

        val ex = assertFailsWith<EquilibriumApiException.UnexpectedServerResponse> {
            api.get(ApiEndpoint.Commands)
        }
        assertEquals(500, ex.statusCode)
        assertEquals("boom", ex.response)
    }

    @Test
    fun testConnectionDecodesServerInfo() = runTest {
        val engine = MockEngine { request ->
            recorded += request
            respond("""{"version":"0.9.5"}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }

        val info = EquilibriumApiHandler.testConnection("hub.local", 8000, equilibriumHttpClient(engine))

        assertEquals("0.9.5", info.version)
        assertEquals("/info", recorded.single().url.encodedPath)
    }

    @Test
    fun blankHostIsRejected() {
        assertFailsWith<EquilibriumApiException.InvalidHostAndPort> {
            EquilibriumApiHandler("", 8000)
        }
    }
}
