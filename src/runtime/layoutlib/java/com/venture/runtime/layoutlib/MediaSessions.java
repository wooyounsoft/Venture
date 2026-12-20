package com.venture.runtime.layoutlib;

import android.app.PendingIntent;
import android.content.Context;
import android.media.MediaFrameworkPlatformInitializer;
import android.media.MediaMetadata;
import android.media.MediaServiceManager;
import android.media.session.ISession;
import android.media.session.ISessionController;
import android.media.session.ISessionControllerCallback;
import android.media.session.ISessionManager;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Binder;
import android.os.Bundle;
import android.os.RemoteException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;

/**
 * The media session service (Context.MEDIA_SESSION_SERVICE), served in process.
 * A player activity creates an android.media.session.MediaSession for its own
 * playback (Media3 and MediaSessionCompat do, as Disney+ 26.23's playback
 * activity does when it opens); AOSP's MediaSession asks this service for the
 * session and its controller. There is no other app, lock screen or media key
 * dispatcher on the other side, so a session keeps what its app publishes and
 * hands it back to the app's own controllers.
 */
final class MediaSessions {
  private MediaSessions() {}

  static MediaSessionManager manager(Context context) {
    // MediaSessionManager's constructor reads the registered media services;
    // system_server registers them on a device.
    if (MediaFrameworkPlatformInitializer.getMediaServiceManager() == null)
      MediaFrameworkPlatformInitializer.setMediaServiceManager(new MediaServiceManager());
    MediaSessionManager manager = new MediaSessionManager(context);
    ISessionManager service = local(ISessionManager.class, "android.media.session.ISessionManager",
        (method, args) -> method.getName().equals("createSession") ? session(context, args) : null);
    try {
      Field field = MediaSessionManager.class.getDeclaredField("mService");
      field.setAccessible(true);
      field.set(manager, service);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("MediaSessionManager has no field mService", e);
    }
    return manager;
  }

  /** What one session's app has published. */
  private static final class State {
    volatile long flags;
    volatile int ratingType;
    volatile PlaybackState playback;
    volatile MediaMetadata metadata;
    volatile Bundle extras;
    volatile CharSequence queueTitle;
    volatile PendingIntent launch;
    final List<ISessionControllerCallback> callbacks = new CopyOnWriteArrayList<>();
  }

  private interface Notice { void send(ISessionControllerCallback callback) throws RemoteException; }

  private static void tell(State state, Notice notice) {
    for (ISessionControllerCallback callback : state.callbacks) {
      try { notice.send(callback); } catch (RemoteException | RuntimeException e) { state.callbacks.remove(callback); }
    }
  }

  // ISessionManager.createSession(packageName, callback, tag, sessionInfo, userId).
  private static ISession session(Context context, Object[] args) {
    String tag = args.length > 2 && args[2] instanceof String text ? text : "";
    Bundle info = null;
    for (Object arg : args) if (arg instanceof Bundle bundle) info = bundle;
    final Bundle sessionInfo = info;
    State state = new State();
    ISessionController controller = local(ISessionController.class, "android.media.session.ISessionController",
        (method, a) -> switch (method.getName()) {
          case "getPackageName" -> context.getPackageName();
          case "getTag" -> tag;
          case "getSessionInfo" -> sessionInfo;
          case "getLaunchPendingIntent" -> state.launch;
          case "getFlags" -> state.flags;
          case "getMetadata" -> state.metadata;
          case "getPlaybackState" -> state.playback;
          case "getQueueTitle" -> state.queueTitle;
          case "getExtras" -> state.extras;
          case "getRatingType" -> state.ratingType;
          case "registerCallback" -> {
            for (Object arg : a) if (arg instanceof ISessionControllerCallback callback) state.callbacks.add(callback);
            yield null;
          }
          case "unregisterCallback" -> {
            for (Object arg : a) state.callbacks.remove(arg);
            yield null;
          }
          default -> null;
        });
    return local(ISession.class, "android.media.session.ISession", (method, a) -> {
      Object first = a.length > 0 ? a[0] : null;
      switch (method.getName()) {
        case "getController": return controller;
        case "getBinderForSetQueue": return new Binder();
        case "setFlags": if (first instanceof Integer flags) state.flags = flags; break;
        case "setRatingType": if (first instanceof Integer type) state.ratingType = type; break;
        case "setLaunchPendingIntent": state.launch = (PendingIntent) first; break;
        case "setMetadata":
          state.metadata = (MediaMetadata) first;
          tell(state, callback -> callback.onMetadataChanged(state.metadata));
          break;
        case "setPlaybackState":
          state.playback = (PlaybackState) first;
          tell(state, callback -> callback.onPlaybackStateChanged(state.playback));
          break;
        case "setQueueTitle":
          state.queueTitle = (CharSequence) first;
          tell(state, callback -> callback.onQueueTitleChanged(state.queueTitle));
          break;
        case "setExtras":
          state.extras = (Bundle) first;
          tell(state, callback -> callback.onExtrasChanged(state.extras));
          break;
        case "destroySession":
          tell(state, ISessionControllerCallback::onSessionDestroyed);
          state.callbacks.clear();
          break;
        default: break;
      }
      return null;
    });
  }

  /**
   * A Binder interface answered in this process. Its binder names it as its local
   * interface, so a token or controller that crosses a Parcel comes back as the
   * same object (Stub.asInterface) and tokens compare equal.
   */
  private static <T> T local(Class<T> type, String descriptor, BiFunction<Method, Object[], Object> calls) {
    Binder binder = new Binder();
    Object made = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> {
      if (method.getDeclaringClass() == Object.class) {
        return switch (method.getName()) {
          case "hashCode" -> System.identityHashCode(self);
          case "equals" -> self == args[0];
          default -> type.getSimpleName() + "@venture";
        };
      }
      if (method.getName().equals("asBinder")) return binder;
      Object result = calls.apply(method, args == null ? new Object[0] : args);
      if (result != null) return result;
      Class<?> returns = method.getReturnType();
      if (returns == boolean.class) return false;
      if (returns == int.class) return 0;
      if (returns == long.class) return 0L;
      if (returns == float.class) return 0f;
      if (returns == List.class) return new ArrayList<>();
      return null;
    });
    binder.attachInterface((android.os.IInterface) made, descriptor);
    return type.cast(made);
  }
}
