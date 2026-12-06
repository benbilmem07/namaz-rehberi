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
import android.os.SystemClock;
import android.widget.RemoteViews;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/**
 * Kilit ekranında ve bildirim panelinde şunları gösteren kalıcı bildirimi yönetir:
 * mevcut vakit, sıradaki vakte kalan canlı süre ve günün altı vakti (mevcut olan işaretli).
 *
 * Geri sayımı uygulama değil Android'in bildirim kronometresi (Chronometer) çizer; bu yüzden
 * uygulama kapalıyken de akar ve pil harcamaz. Uygulama yalnızca vakit değiştiğinde ve gece
 * yarısında bir alarmla uyanıp bildirimi yeniler.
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
    static final String ACTION_DISMISSED = "com.namazrehberi.countdown.DISMISSED";
    private static final int DISMISS_REQUEST = 770003;

    /** Mevcut vaktin vurgu rengi (açık ve koyu temada okunur). */
    private static final int ACCENT = 0xFF1FA67A;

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

    /** Kayıtlı listeye göre bildirimi yeniler ve bir sonraki uyanma alarmını kurar. */
    static void apply(Context ctx) {
        Context c = ctx.getApplicationContext();
        if (!isEnabled(c)) {
            cancelAll(c);
            return;
        }
        long now = System.currentTimeMillis();
        PrayerSchedule s = schedule(c);
        PrayerSchedule.Event next = s.next(now);
        if (next == null) {
            // Liste bitti (uygulama uzun süre açılmadı): kullanıcıyı bilgilendir, alarmı bırak.
            cancelAlarm(c);
            postExpired(c);
            return;
        }
        postCountdown(c, now, s.current(now), next, s, prefs(c).getString(K_PLACE, ""));
        // Bir sonraki uyanış: sıradaki vakit ya da gece yarısı (gün değişince saatler yenilensin).
        long wake = Math.min(next.ms, PrayerSchedule.nextMidnight(now)) + 1000L;
        scheduleAlarm(c, wake);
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

    private static void postCountdown(Context c, long now, PrayerSchedule.Event cur, PrayerSchedule.Event next,
                                      PrayerSchedule s, String place) {
        ensureChannel(c);
        String headline = cur != null ? cur.cur : "Sıradaki: " + next.name;
        String sub = next.title + (place.length() > 0 ? " · " + place : "");
        String[] times = s.dayTimes(now, next, cur);
        int curCol = cur == null ? -1 : PrayerSchedule.columnOf(cur.key);
        long remaining = next.ms - now;

        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(smallIcon(c))
            .setColor(0xFF1F5546)
            // Düz metin: özel düzen gösterilemediğinde ve bildirim özetlerinde kullanılır
            .setContentTitle(headline)
            .setContentText(sub)
            .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(buildViews(c, false, headline, sub, times, curCol, remaining))
            .setCustomBigContentView(buildViews(c, true, headline, sub, times, curCol, remaining))
            .setShowWhen(false)
            .setOngoing(true)
            .setAutoCancel(false)
            // Android 14+ sürümünde kullanıcı kalıcı (ongoing) bildirimleri de kaydırıp kapatabilir.
            // Kaydırılırsa bu niyet çalışır ve bildirim hemen geri konur.
            .setDeleteIntent(dismissIntent(c))
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);
        PendingIntent open = openAppIntent(c);
        if (open != null) b.setContentIntent(open);
        notifyQuietly(c, b.build());
    }

    /** Özel bildirim düzenini doldurur (res/layout/notification_countdown_small|big.xml). */
    private static RemoteViews buildViews(Context c, boolean big, String headline, String sub,
                                          String[] times, int curCol, long remainingMs) {
        RemoteViews rv = new RemoteViews(c.getPackageName(),
            big ? R.layout.notification_countdown_big : R.layout.notification_countdown_small);
        rv.setTextViewText(R.id.cd_current, headline);
        rv.setChronometer(R.id.cd_timer, SystemClock.elapsedRealtime() + remainingMs, null, true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            rv.setChronometerCountDown(R.id.cd_timer, true);
        }
        if (big) {
            rv.setTextViewText(R.id.cd_sub, sub);
        }
        int[] nameIds = {R.id.cd_n0, R.id.cd_n1, R.id.cd_n2, R.id.cd_n3, R.id.cd_n4, R.id.cd_n5};
        int[] timeIds = {R.id.cd_t0, R.id.cd_t1, R.id.cd_t2, R.id.cd_t3, R.id.cd_t4, R.id.cd_t5};
        for (int i = 0; i < nameIds.length; i++) {
            rv.setTextViewText(nameIds[i], PrayerSchedule.NAMES[i]);
            rv.setTextViewText(timeIds[i], times[i]);
            if (i == curCol) {
                rv.setTextColor(nameIds[i], ACCENT);
                rv.setTextColor(timeIds[i], ACCENT);
            }
        }
        return rv;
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
            ch.setDescription("Mevcut vakit, sıradaki vakte canlı geri sayım ve günün vakitleri");
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    // ---- Alarm --------------------------------------------------------------------------

    /** Bildirim kullanıcı tarafından kapatılınca çalışır; alıcı bildirimi yeniden gönderir. */
    private static PendingIntent dismissIntent(Context c) {
        Intent i = new Intent(c, PrayerAlarmReceiver.class);
        i.setAction(ACTION_DISMISSED);
        return PendingIntent.getBroadcast(c, DISMISS_REQUEST, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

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
