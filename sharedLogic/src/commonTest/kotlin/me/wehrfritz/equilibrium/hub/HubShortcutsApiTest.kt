package me.wehrfritz.equilibrium.hub

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import me.wehrfritz.equilibrium.api.EquilibriumApiHandler
import me.wehrfritz.equilibrium.api.equilibriumHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals

class HubShortcutsApiTest {

    private val recorded = mutableListOf<HttpRequestData>()

    private fun api(body: String = "[]") = HubShortcutsApi(
        EquilibriumApiHandler(
            "hub.local",
            8000,
            equilibriumHttpClient(
                MockEngine { req ->
                    recorded += req
                    respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
                },
            ),
        ),
    )

    @Test
    fun postsStartStopAndSendToTheirEndpoints() = runTest {
        val api = api()
        api.startScene(3)
        api.stopCurrentScene()
        api.sendCommand(9)

        assertEquals(listOf(HttpMethod.Post, HttpMethod.Post, HttpMethod.Post), recorded.map { it.method })
        assertEquals(
            listOf("/scenes/3/start", "/scenes/stop", "/commands/9/send"),
            recorded.map { it.url.encodedPath },
        )
    }

    @Test
    fun standaloneCommandsLeaveOutDeviceCommands() = runTest {
        val body = """[
            {"id":1,"name":"Lights","button":"power_toggle","type":"ir","command_group":"colored_buttons"},
            {"id":2,"name":"Vol","button":"power_toggle","type":"ir","command_group":"colored_buttons","device_id":5}
        ]"""
        assertEquals(listOf(1), api(body).standaloneCommands().map { it.id })
    }
}
