package com.namazrehberi.countdown;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/**
 * Sıradaki namaz vaktine canlı geri sayım gösteren kalıcı bildirimi yönetir.
 *
 * Geri sayımı uygulama değil Android'in bildirim kronometresi çizer
 * (setUsesChronometer + setChronometerCountDown); bu yüzden uygulama kapalıyken de akar ve pil
 * harcamaz. Uygulama yalnızca vakit değiştiğinde bir alarmla uyanıp bildirimi sıradaki vakte
 * çevirir.
 */
final class CountdownEngine {

    static final String PREFS = "namaz_countdown";
    private static final String K_EVENTS = "events";
    private static final String K_PLACE = "place";
    private static final String K_ENABLED = "enabled";

    static final String CHANNEL_ID = "vakit-sayac";
    static final int NOTIFICATION_ID = 770001;
    private static final int ALARM_REQUEST = 770002;
    static final String ACTION_TICK = "com.namazrehberi.countdown.TICK";

    private CountdownEngine() {}

    // ---- Kayıtlı durum ------------------------------------------------------------------

    static void save(Context ctx, String events, String place) {
        prefs(ctx).edit().putString(K_EVENTS, events).putString(K_PLACE, PrayerSchedule.clean(place)).apply();
    }

    static void setEnabled(Context ctx, boolean on) {
        prefs(ctx).edit().putBoolean(K_ENABLED, on).apply();
    }

    static boolean isEnabled(Context ctx) {
        return prefs(ctx).getBoolean(K_ENABLED, false);
    }

    static PrayerSchedule schedule(Context ctx) {
        return PrayerSchedule.parse(prefs(ctx).getString(K_EVENTS, ""));
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---- Bildirim + alarm ---------------------------------------------------------------

    /** Kayıtlı listeye göre bildirimi sıradaki vakte çevirir ve bir sonraki alarmı kurar. */
    static void apply(Context ctx) {
        Context c = ctx.getApplicationContext();
        if (!isEnabled(c)) {
            cancelAll(c);
            return;
        }
        PrayerSchedule s = schedule(c);
        PrayerSchedule.Event next = s.next(System.currentTimeMillis());
        if (next == null) {
            // Liste bitti (uygulama uzun süre açılmadı): kullanıcıyı bilgilendir, alarmı bırak.
            cancelAlarm(c);
            postExpired(c);
            return;
        }
        postCountdown(c, next, s, prefs(c).getString(K_PLACE, ""));
        scheduleAlarm(c, next.ms + 1000L);
    }

    static void cancelAll(Context ctx) {
        Context c = ctx.getApplicationContext();
        cancelAlarm(c);
        try {
            NotificationManagerCompat.from(c).cancel(NOTIFICATION_ID);
        } catch (RuntimeException e) {
            // yok say
        }
    }

    private static void postCountdown(Context c, PrayerSchedule.Event next, PrayerSchedule s, String place) {
        ensureChannel(c);
        String text = next.name + " " + next.hm + (place.length() > 0 ? " · " + place : "");
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(smallIcon(c))
            .setColor(0xFF1F5546)
            .setContentTitle(next.title)
            .setContentText(text)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(s.dayText(next)))
            .setWhen(next.ms)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);
        PendingIntent open = openAppIntent(c);
        if (open != null) b.setContentIntent(open);
        notifyQuietly(c, b.build());
    }

    private static void postExpired(Context c) {
        ensureChannel(c);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(smallIcon(c))
            .setColor(0xFF1F5546)
            .setContentTitle("Vakitler güncel değil")
            .setContentText("Sıradaki vakti görmek için uygulamayı bir kez açın.")
            .setOngoing(false)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);
        PendingIntent open = openAppIntent(c);
        if (open != null) b.setContentIntent(open);
        notifyQuietly(c, b.build());
    }

    private static void notifyQuietly(Context c, Notification n) {
        try {
            NotificationManagerCompat nm = NotificationManagerCompat.from(c);
            if (nm.areNotificationsEnabled()) {
                nm.notify(NOTIFICATION_ID, n);
            }
        } catch (SecurityException e) {
            // Bildirim izni yok: sessizce vazgeç
        }
    }

    private static PendingIntent openAppIntent(Context c) {
        Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (launch == null) return null;
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(c, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static int smallIcon(Context c) {
        int id = c.getResources().getIdentifier("ic_stat_namaz", "drawable", c.getPackageName());
        return id != 0 ? id : android.R.drawable.ic_dialog_info;
    }

    private static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Sıradaki vakte kalan süre", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Sıradaki namaz vaktine canlı geri sayım");
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    // ---- Alarm --------------------------------------------------------------------------

    private static PendingIntent alarmIntent(Context c) {
        Intent i = new Intent(c, PrayerAlarmReceiver.class);
        i.setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(c, ALARM_REQUEST, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void scheduleAlarm(Context c, long atMs) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(c);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                // Tam saat izni yok: sistem uygun gördüğünde (birkaç dakika kayabilir) çalışır.
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, atMs, pi);
            }
        } catch (SecurityException e) {
            am.set(AlarmManager.RTC_WAKEUP, atMs, pi);
        }
    }

    private static void cancelAlarm(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(alarmIntent(c));
    }
}
