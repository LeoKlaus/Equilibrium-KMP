package me.wehrfritz.equilibrium.api

/**
 * The state of the "new command" form for one button of a device. Both apps fill in the fields that match
 * [type] and call [toCommand]; [isValid] says whether the form can be saved yet.
 *
 * An infrared command has no extra fields: the hub records its signal from the original remote after the
 * command is sent to it (see [IrResponse]).
 */
class CommandDraft(var deviceId: Int?, var group: CommandGroupType, var button: RemoteButton) {
    var id: Int? = null
    var name: String = ""
    var type: CommandType = CommandType.IR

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
            CommandType.IR -> true
            CommandType.SCRIPT -> false
        }

    fun toCommand(): Command {
        require(isValid) { "Incomplete $type command" }
        val base = Command(id = id, name = resolvedName, button = button, type = type, commandGroup = group, deviceId = deviceId)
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
            CommandType.IR -> base
            CommandType.SCRIPT -> error("unreachable")
        }
    }

    companion object {
        fun from(command: Command): CommandDraft = CommandDraft(command.deviceId ?: command.device?.id, command.commandGroup, command.button).apply {
            id = command.id
            name = command.name
            type = command.type

            command.btMediaAction?.let { wire ->
                btKeyIsMedia = true
                BluetoothMediaKey.fromWireValue(wire)?.let { btMediaKey = it }
            }
            command.btAction?.let { wire ->
                val known = CommonBluetoothKey.fromWireValue(wire)
                btKey = known ?: CommonBluetoothKey.OTHER
                if (known == null) btCustomKey = wire
            }

            host = command.host.orEmpty()
            method = command.method ?: HttpMethod.GET
            body = command.body.orEmpty()
            headers = command.headers.orEmpty().toCustomHeaders()

            command.integrationAction?.let { integrationAction = it }
            integrationEntity = command.integrationEntity.orEmpty()
        }

        private val methodsWithBody = setOf(HttpMethod.POST, HttpMethod.PATCH, HttpMethod.PUT)
    }
}
