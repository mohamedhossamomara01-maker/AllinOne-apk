package com.allinone.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// يشغّل عداد الخطوات تاني بعد إعادة تشغيل الموبايل أو تحديث التطبيق
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a)) {
            // الحساس بيبدأ من الصفر بعد التشغيل
            c.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE).edit().putLong("steps_last", 0).apply();
        }
        StepService.start(c);
    }
}
