package com.namazrehberi.countdown;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Namaz vakitleri listesi ve "mevcut / sıradaki vakit" mantığı.
 *
 * Bu sınıf bilerek Android'e bağımlı değildir; JDK ile doğrudan test edilebilir
 * (bkz. native/namaz-countdown/test). Yalnızca API 22 ile uyumlu Java kullanır
 * (String.join, stream, Comparator.comparingLong gibi yeni API'ler yok).
 */
final class PrayerSchedule {

    /** Bildirimdeki altı sütunun sırası. */
    static final String[] KEYS = {"Imsak", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"};
    static final String[] NAMES = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

    /** Tek bir namaz vakti. */
    static final class Event {
        final String key;   // Imsak, Sunrise, Dhuhr, Asr, Maghrib, Isha
        final String title; // "Bu vakte kalan süre" başlığı, örn. "İkindi vaktine kalan süre"
        final String name;  // Görünen ad, örn. "İkindi"
        final String hm;    // "15:27"
        final String day;   // Gün etiketi, örn. "6 Aralık Pazar"
        final long ms;      // Vaktin epoch milisaniyesi
        final String cur;   // Bu vakit girdikten sonra gösterilen "mevcut vakit" metni, örn. "İkindi vakti"
        final long dayMs;   // Vaktin ait olduğu günün yerel gece yarısı (epoch ms); bilinmiyorsa 0

        Event(String key, String title, String name, String hm, String day, long ms, String cur, long dayMs) {
            this.key = clean(key);
            this.title = clean(title);
            this.name = clean(name);
            this.hm = clean(hm);
            this.day = clean(day);
            this.ms = ms;
            this.cur = clean(cur);
            this.dayMs = dayMs;
        }
    }

    private final List<Event> events;

    private PrayerSchedule(List<Event> sorted) {
        this.events = sorted;
    }

    /** Verilen vakitlerden, zamana göre sıralı bir liste oluşturur. */
    static PrayerSchedule of(List<Event> list) {
        List<Event> copy = new ArrayList<Event>(list);
        Collections.sort(copy, new Comparator<Event>() {
            @Override
            public int compare(Event a, Event b) {
                return Long.compare(a.ms, b.ms);
            }
        });
        return new PrayerSchedule(copy);
    }

    /**
     * serialize() çıktısını okur; bozuk satırlar atlanır. Eski 6 alanlı kayıtlar da okunur
     * (cur = ad, dayMs = 0 olur).
     */
    static PrayerSchedule parse(String raw) {
        List<Event> list = new ArrayList<Event>();
        if (raw != null && raw.length() > 0) {
            String[] lines = raw.split("\n");
            for (int i = 0; i < lines.length; i++) {
                String[] f = lines[i].split("\t", -1);
                if (f.length < 6) continue;
                try {
                    long ms = Long.parseLong(f[5].trim());
                    String cur = f.length >= 7 && f[6].length() > 0 ? f[6] : f[2];
                    long dayMs = f.length >= 8 && f[7].trim().length() > 0 ? Long.parseLong(f[7].trim()) : 0L;
                    list.add(new Event(f[0], f[1], f[2], f[3], f[4], ms, cur, dayMs));
                } catch (NumberFormatException e) {
                    // bozuk satır: atla
                }
            }
        }
        return of(list);
    }

    String serialize() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < events.size(); i++) {
            Event e = events.get(i);
            if (i > 0) sb.append('\n');
            sb.append(e.key).append('\t').append(e.title).append('\t').append(e.name).append('\t')
                .append(e.hm).append('\t').append(e.day).append('\t').append(e.ms).append('\t')
                .append(e.cur).append('\t').append(e.dayMs);
        }
        return sb.toString();
    }

    int size() {
        return events.size();
    }

    /** "now"dan sonraki ilk vakit; yoksa null. */
    Event next(long now) {
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).ms > now) return events.get(i);
        }
        return null;
    }

    /** "now" itibarıyla içinde bulunulan vakit (ms <= now olan sonuncu); yoksa null. */
    Event current(long now) {
        Event found = null;
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).ms <= now) found = events.get(i);
            else break;
        }
        return found;
    }

    /**
     * Bildirimdeki altı sütunun saatleri (İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı).
     * Önce bugünün (yerel takvim günü) vakitleri kullanılır; bulunamazsa sıradaki vaktin günü.
     * Eksik sütun "--:--" olur. ("current" şimdilik kullanılmıyor; imza ileride görsellik için
     * mevcut vakte göre seçim yapabilmek üzere korunuyor.)
     */
    String[] dayTimes(long now, Event next, Event current) {
        long today = startOfDay(now);
        List<Event> group = new ArrayList<Event>();
        for (int i = 0; i < events.size(); i++) {
            if (events.get(i).dayMs == today) group.add(events.get(i));
        }
        if (group.isEmpty() && next != null) {
            // Bugünün kaydı yok (veya eski biçimli kayıt): sıradaki vaktin gününü göster.
            // Sıradaki vakit de yoksa liste tükenmiştir; eski bir günü göstermek yerine "--:--" kalır.
            for (int i = 0; i < events.size(); i++) {
                if (events.get(i).day.equals(next.day)) group.add(events.get(i));
            }
        }
        String[] times = new String[KEYS.length];
        for (int i = 0; i < times.length; i++) times[i] = "--:--";
        for (int i = 0; i < group.size(); i++) {
            int col = columnOf(group.get(i).key);
            if (col >= 0) times[col] = group.get(i).hm;
        }
        return times;
    }

    /** Vaktin sütun numarası (0-5); bilinmiyorsa -1. */
    static int columnOf(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) return i;
        }
        return -1;
    }

    /** "now"ın ait olduğu yerel günün gece yarısı (epoch ms). */
    static long startOfDay(long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** "now"dan sonraki ilk yerel gece yarısı (epoch ms). */
    static long nextMidnight(long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(startOfDay(now));
        c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** Ayraç karakterlerini (sekme, satır sonu) temizler; null'ı boş yapar. */
    static String clean(String s) {
        if (s == null) return "";
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }
}
