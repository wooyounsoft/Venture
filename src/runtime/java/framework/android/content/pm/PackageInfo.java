package android.content.pm;
public class PackageInfo {
  public String packageName, versionName;
  public int versionCode;
  public ApplicationInfo applicationInfo;
  public ActivityInfo[] activities;
  public ProviderInfo[] providers;
  public ServiceInfo[] services;
  public static final int REQUESTED_PERMISSION_REQUIRED = 1, REQUESTED_PERMISSION_GRANTED = 2;
  public ActivityInfo[] receivers;
  public String[] requestedPermissions;
  public int[] requestedPermissionsFlags;
  public Signature[] signatures;
  /** The manifest's uses-feature entries (null without any). */
  public FeatureInfo[] reqFeatures;
  public SigningInfo signingInfo;
  public long firstInstallTime, lastUpdateTime;
  // AOSP's remaining public fields. A Quest install is one base APK: no splits
  // (an empty array, as AOSP reports for an app without splits), no shared user.
  public String[] splitNames = new String[0];
  public int[] splitRevisionCodes = new int[0];
  public int baseRevisionCode;
  public String sharedUserId;
  public int sharedUserLabel;
  public int[] gids;
  public PermissionInfo[] permissions;
  public ConfigurationInfo[] configPreferences;
  public static final int INSTALL_LOCATION_AUTO = 0, INSTALL_LOCATION_INTERNAL_ONLY = 1,
      INSTALL_LOCATION_PREFER_EXTERNAL = 2;
  public int installLocation = INSTALL_LOCATION_INTERNAL_ONLY;
  public boolean isApex;
  public long getLongVersionCode() {
    return Integer.toUnsignedLong(versionCode);
  }
  public void setLongVersionCode(long longVersionCode) {
    versionCode = (int) longVersionCode;
  }
}
