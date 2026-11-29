package com.allinone.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

// عداد الخطوات: خدمة شغالة في الخلفية من حساس الخطوات بتاع الموبايل
public class StepService extends Service implements SensorEventListener {
    static final String CH = "steps";
    static final int NID = 7100;
    private SensorManager sm;
    private boolean listening = false;
    private BroadcastReceiver dayReceiver;

    static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT < 29
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;
    }

    static void start(Context c) {
        try {
            SensorManager s = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
            if (!allowed(c) || s == null || s.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) return;
            ContextCompat.startForegroundService(c, new Intent(c, StepService.class));
        } catch (Exception e) { }
    }

    // نفس مخزن @capacitor/preferences عشان صفحة التطبيق تقراه
    private SharedPreferences prefs() {
        return getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE);
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private JSONObject days() {
        try { return new JSONObject(prefs().getString("steps_native", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH, "عداد الخطوات", NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            }
            dayReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) { refresh(); }
            };
            IntentFilter f = new IntentFilter(Intent.ACTION_DATE_CHANGED);
            f.addAction(Intent.ACTION_SCREEN_ON);
            ContextCompat.registerReceiver(this, dayReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception e) { }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(NID, build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
            else startForeground(NID, build());
        } catch (Exception e) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!listening) {
            sm = (SensorManager) getSystemService(SENSOR_SERVICE);
            Sensor s = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if (s != null) listening = sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL, 5000000);
            if (!prefs().contains("steps_native")) save(days());
        }
        return START_STICKY;
    }

    private void save(JSONObject d) {
        try {
            if (!d.has(today())) d.put(today(), 0);
            // بنحتفظ بآخر ٦٠ يوم بس
            ArrayList<String> keys = new ArrayList<>();
            for (Iterator<String> it = d.keys(); it.hasNext(); ) keys.add(it.next());
            Collections.sort(keys);
            for (int i = 0; i < keys.size() - 60; i++) d.remove(keys.get(i));
            prefs().edit().putString("steps_native", d.toString()).apply();
        } catch (Exception e) { }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        // الحساس بيدي مجموع الخطوات من ساعة تشغيل الموبايل، فبنحسب الفرق
        long v = (long) e.values[0];
        long last = prefs().getLong("steps_last", -1);
        long delta = last < 0 ? 0 : (v >= last ? v - last : v);
        prefs().edit().putLong("steps_last", v).apply();
        JSONObject d = days();
        try { d.put(today(), d.optLong(today(), 0) + delta); } catch (Exception ex) { }
        save(d);
        refresh();
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) { }

    private Notification build() {
        long n = days().optLong(today(), 0);
        long goal = 6000;
        double stride = 0.7;
        try {
            JSONObject cfg = new JSONObject(prefs().getString("steps_cfg", "{}"));
            goal = cfg.optLong("goal", 6000);
            stride = cfg.optDouble("stride", 0.7);
        } catch (Exception e) { }
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_stat_icon)
                .setContentTitle("👟 " + n + " خطوة النهارده")
                .setContentText("الهدف " + goal + " • " + String.format(Locale.US, "%.2f", n * stride / 1000) + " كم")
                .setProgress((int) Math.max(1, goal), (int) Math.min(n, goal), false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);
        Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (launch != null) b.setContentIntent(PendingIntent.getActivity(this, 1, launch, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return b.build();
    }

    private void refresh() {
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NID, build()); } catch (Exception e) { }
    }

    @Override
    public void onDestroy() {
        try { if (sm != null) sm.unregisterListener(this); } catch (Exception e) { }
        try { if (dayReceiver != null) unregisterReceiver(dayReceiver); } catch (Exception e) { }
        listening = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}
