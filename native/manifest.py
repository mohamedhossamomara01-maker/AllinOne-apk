# بيضيف الأذونات والمكونات في AndroidManifest وقت البناء
import sys
p = sys.argv[1]
s = open(p, encoding="utf-8").read()
for name in ["ACTIVITY_RECOGNITION", "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_HEALTH"]:
    s = s.replace("</manifest>", '<uses-permission android:name="android.permission.%s"/></manifest>' % name)
app = """
<receiver android:name=".PrayerWidget" android:exported="true">
  <intent-filter>
    <action android:name="android.appwidget.action.APPWIDGET_UPDATE"/>
    <action android:name="android.intent.action.BOOT_COMPLETED"/>
    <action android:name="android.intent.action.TIME_SET"/>
    <action android:name="android.intent.action.TIMEZONE_CHANGED"/>
  </intent-filter>
  <meta-data android:name="android.appwidget.provider" android:resource="@xml/prayer_widget_info"/>
</receiver>
<service android:name=".StepService" android:exported="false" android:foregroundServiceType="health"/>
<receiver android:name=".BootReceiver" android:exported="true">
  <intent-filter>
    <action android:name="android.intent.action.BOOT_COMPLETED"/>
    <action android:name="android.intent.action.MY_PACKAGE_REPLACED"/>
  </intent-filter>
</receiver>
"""
assert s.count("</application>") == 1
s = s.replace("</application>", app + "</application>")
s = s.replace("</manifest>", '<uses-permission android:name="com.google.android.gms.permission.ACTIVITY_RECOGNITION"/></manifest>')
open(p, "w", encoding="utf-8").write(s)
# مكتبة التعرف على النشاط (عشان خطوات العربية ما تتحسبش)
g = p.replace("src/main/AndroidManifest.xml", "build.gradle")
assert g != p
with open(g, "a", encoding="utf-8") as f:
    f.write("\ndependencies { implementation 'com.google.android.gms:play-services-location:21.0.1' }\n")
