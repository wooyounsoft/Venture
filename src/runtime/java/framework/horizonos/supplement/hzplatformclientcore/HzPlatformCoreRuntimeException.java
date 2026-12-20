package horizonos.supplement.hzplatformclientcore;

// Thrown by HorizonPlatformCore on a headset; the Horizon Platform SDK for
// Android catches it by name and reads getCode() and getMessage().
public class HzPlatformCoreRuntimeException extends RuntimeException {
    private final int code;
    public HzPlatformCoreRuntimeException(int code, String message) {
        super(message);
        this.code = code;
    }
    public int getCode() { return code; }
}
