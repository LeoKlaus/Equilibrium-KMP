package me.wehrfritz.equilibrium.api

/**
 * The state of the "new command" form for one button of a device. Both apps fill in the fields that match
 * [type] and call [toCommand]; [isValid] says whether the form can be saved yet.
 *
 * Infrared commands are recorded through the hub rather than built from a form, so [type] doesn't cover them here.
 */
class CommandDraft(val deviceId: Int, val group: CommandGroupType, val button: RemoteButton) {
    var name: String = ""
    var type: CommandType = CommandType.BLUETOOTH

    var btKeyIsMedia: Boolean = false
    var btKey: CommonBluetoothKey = CommonBluetoothKey.UP
    var btMediaKey: BluetoothMediaKey = BluetoothMediaKey.PLAY
    /** The key code used when [btKey] is [CommonBluetoothKey.OTHER]. */
    var btCustomKey: String = ""

    var host: String = ""
    var method: HttpMethod = HttpMethod.GET
    var body: String = ""
    var headers: List<CustomHeader> = emptyList()

    var integrationAction: IntegrationAction = IntegrationAction.TOGGLE_LIGHT
    var integrationEntity: String = ""

    /** What the command is called: the typed name, else the button's. */
    val resolvedName: String get() = name.trim().ifEmpty { button.displayName }

    val usesBody: Boolean get() = method in methodsWithBody

    val needsEntity: Boolean get() = integrationAction == IntegrationAction.TOGGLE_LIGHT

    private val usesCustomKey: Boolean get() = !btKeyIsMedia && btKey == CommonBluetoothKey.OTHER

    val isValid: Boolean
        get() = when (type) {
            CommandType.BLUETOOTH -> !usesCustomKey || btCustomKey.isNotBlank()
            CommandType.NETWORK -> host.isNotBlank()
            CommandType.INTEGRATION -> !needsEntity || integrationEntity.isNotBlank()
            CommandType.IR, CommandType.SCRIPT -> false
        }

    fun toCommand(): Command {
        require(isValid) { "Incomplete $type command" }
        val base = Command(name = resolvedName, button = button, type = type, commandGroup = group, deviceId = deviceId)
        return when (type) {
            CommandType.BLUETOOTH ->
                if (btKeyIsMedia) base.copy(btMediaAction = btMediaKey.wireValue)
                else base.copy(btAction = if (usesCustomKey) btCustomKey.trim().uppercase() else btKey.wireValue)
            CommandType.NETWORK -> base.copy(
                host = host.trim(),
                method = method,
                body = if (usesBody) body else null,
                headers = headers.filter { it.header.isNotBlank() }.toHeaderMap(),
            )
            CommandType.INTEGRATION -> base.copy(
                integrationAction = integrationAction,
                integrationEntity = if (needsEntity) integrationEntity.trim() else null,
            )
            CommandType.IR, CommandType.SCRIPT -> error("unreachable")
        }
    }

    companion object {
        private val methodsWithBody = setOf(HttpMethod.POST, HttpMethod.PATCH, HttpMethod.PUT)
    }
}
