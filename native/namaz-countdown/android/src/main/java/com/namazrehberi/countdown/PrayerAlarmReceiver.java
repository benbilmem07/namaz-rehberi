package com.namazrehberi.countdown;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Vakit alarmı, telefonun yeniden başlaması, uygulamanın güncellenmesi ve saat/saat dilimi
 * değişimlerinde bildirimi sıradaki vakte çevirir. Kullanıcı bildirimi kaydırıp kapatırsa
 * (ACTION_DISMISSED) da aynı yenileme çalışır ve bildirim geri gelir.
 */
public class PrayerAlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            CountdownEngine.apply(context);
        } catch (RuntimeException e) {
            // Alıcıdan çıkan bir hata uygulamayı düşürmesin
        }
    }
}
