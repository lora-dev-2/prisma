package app.prisma.tv.core;

/** Regras das entradas HDMI (TvInputManager), sem Android. Lógica do Free My TV (MIT). */
public final class InputRule {
    /** TvInputManager.INPUT_STATE_CONNECTED / CONNECTED_STANDBY. */
    static final int CONNECTED = 0, STANDBY = 1;
    /** TvInputInfo.TYPE_HDMI. */
    static final int TYPE_HDMI = 1007;

    private InputRule() {}

    /** A TCL marca toda porta como "standby"; nela só "conectado" conta. */
    public static boolean isConnected(int state, boolean isTcl) {
        return state == CONNECTED || (!isTcl && state == STANDBY);
    }

    /** Só portas HDMI de verdade (um aparelho CEC ligado nela tem a porta como "pai"). */
    public static boolean keep(int type, String parentId) {
        return type == TYPE_HDMI && parentId == null;
    }
}
