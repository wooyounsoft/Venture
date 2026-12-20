package horizonos.supplement.hzplatformclientcore;

// What HorizonPlatformCore.popMessage returns. The Horizon Platform SDK for
// Android (Disney+ 26.23, HzPlatformJavaBridge) reads these fields directly;
// Unity clients read the same names through AndroidJavaObject.Get.
public class Message {
    public final long requestId;
    public final int statusCode, cookie;
    public final String statusMessage, data;
    public Message(long requestId, int statusCode, int cookie, String statusMessage, String data) {
        this.requestId = requestId; this.statusCode = statusCode; this.cookie = cookie;
        this.statusMessage = statusMessage; this.data = data;
    }
}
