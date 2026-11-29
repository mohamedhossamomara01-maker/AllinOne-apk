package com.allinone.app;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import com.getcapacitor.BridgeActivity;
import java.util.ArrayList;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(WidgetPin.class);
        super.onCreate(savedInstanceState);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                Uri u = Uri.parse("android.resource://" + getPackageName() + "/raw/adhan");
                AudioAttributes aa = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                NotificationChannel ch = new NotificationChannel("adhan_alarm", "الأذان (منبّه)", NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("صوت الأذان وقت الصلاة، بيرن حتى لو الموبايل صامت");
                ch.setSound(u, aa);
                ch.enableVibration(true);
                ch.setLockscreenVisibility(1);
                nm.createNotificationChannel(ch);
            }
        } catch (Exception e) { }
        askPermissions();
    }

    // أول ما التطبيق يفتح: إذن الإشعارات وإذن النشاط البدني (للخطوات)
    private void askPermissions() {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                ArrayList<String> need = new ArrayList<>();
                if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED)
                    need.add(Manifest.permission.ACTIVITY_RECOGNITION);
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    need.add(Manifest.permission.POST_NOTIFICATIONS);
                if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), 7001);
            }
        } catch (Exception e) { }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        StepService.start(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        StepService.start(this);
    }
}
