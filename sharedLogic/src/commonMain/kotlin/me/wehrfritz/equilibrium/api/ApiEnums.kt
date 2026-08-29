package me.wehrfritz.equilibrium.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ported from `EquilibriumAPI/Enums`. Wire values are the `@SerialName`s. */

@Serializable
enum class CommandType {
    @SerialName("ir") IR,
    @SerialName("bluetooth") BLUETOOTH,
    @SerialName("network") NETWORK,
    @SerialName("script") SCRIPT,
    @SerialName("integration") INTEGRATION,
}

@Serializable
enum class CommandGroupType {
    @SerialName("power") POWER,
    @SerialName("volume") VOLUME,
    @SerialName("navigation") NAVIGATION,
    @SerialName("transport") TRANSPORT,
    @SerialName("colored_buttons") COLORED_BUTTONS,
    @SerialName("channel") CHANNEL,
    @SerialName("numeric") NUMERIC,
    @SerialName("input") INPUT,
    @SerialName("other") OTHER,
}

@Serializable
enum class DeviceType {
    @SerialName("display") DISPLAY,
    @SerialName("amplifier") AMPLIFIER,
    @SerialName("player") PLAYER,
    @SerialName("integration") INTEGRATION,
    @SerialName("other") OTHER,
}

@Serializable
enum class HttpMethod {
    @SerialName("get") GET,
    @SerialName("post") POST,
    @SerialName("delete") DELETE,
    @SerialName("head") HEAD,
    @SerialName("patch") PATCH,
    @SerialName("put") PUT,
}

@Serializable
enum class IntegrationAction {
    @SerialName("toggle_light") TOGGLE_LIGHT,
    @SerialName("brightness_up") BRIGHTNESS_UP,
    @SerialName("brightness_down") BRIGHTNESS_DOWN,
}

@Serializable
enum class SceneStatus {
    @SerialName("starting") STARTING,
    @SerialName("active") ACTIVE,
    @SerialName("stopping") STOPPING,
}

@Serializable
enum class BleCommand {
    @SerialName("advertise") ADVERTISE,
    @SerialName("connect") CONNECT,
    @SerialName("devices") DEVICES,
    @SerialName("disconnect") DISCONNECT,
}

@Serializable
enum class IrResponse {
    @SerialName("press_key") PRESS_KEY,
    @SerialName("repeat_key") REPEAT_KEY,
    @SerialName("short_code") SHORT_CODE,
    @SerialName("done") DONE,
    @SerialName("cancelled") CANCELLED,
    @SerialName("too_many_retries") TOO_MANY_RETRIES,
}
