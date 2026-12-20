package metavr.os;

/**
 * Meta VR OS SDK version (JSDK metavr.os.Build). Horizon OS supplies this class at run time;
 * games that check the OS version read it, directly or through Meta's utility library
 * (metavrx.os.MetaVrOsSdkVersion), and without it a game took the headset for one that
 * needs a system update (Starworn). The older names, horizonos.os.Build and
 * vros.os.VrosBuild, report the same number.
 */
public final class Build {
    /**
     * The floor of what this framework reports. A headset's OS runs ahead of the SDK Meta
     * has published on Maven (207 when Disney+ 26.23 already asked for 209 and showed
     * "update your device" below it), so this is the newest version a game is known to need.
     */
    public static final int KNOWN_SDK_VERSION = 209;
    /**
     * The Meta VR OS SDK version reported: the newest the launcher found published
     * (VENTURE_METAVR_OS_SDK, from Maven's listing of Meta's VR OS Java SDK), or the
     * newest this framework knows, whichever is higher.
     */
    public static final int SDK_VERSION = sdkVersion(System.getenv("VENTURE_METAVR_OS_SDK"));
    /** Opaque user-facing OS label; apps are told not to parse it. */
    public static final String DISPLAY_NAME = "v" + SDK_VERSION;

    private Build() {}

    static int sdkVersion(String published) {
        try {
            return published == null ? KNOWN_SDK_VERSION : Math.max(KNOWN_SDK_VERSION, Integer.parseInt(published.trim()));
        } catch (NumberFormatException e) {
            return KNOWN_SDK_VERSION;
        }
    }

    public static final class Version {
        private Version() {}
        public static int getApiVersion() { return SDK_VERSION; }
        public static String getDisplayName() { return DISPLAY_NAME; }
    }
}
