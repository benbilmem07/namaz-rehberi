package com.namazrehberi.countdown;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Namaz vakitleri listesi ve "sıradaki vakit" mantığı.
 *
 * Bu sınıf bilerek Android'e bağımlı değildir; JDK ile doğrudan test edilebilir
 * (bkz. native/namaz-countdown/test). Yalnızca API 22 ile uyumlu Java kullanır
 * (String.join, stream, Comparator.comparingLong gibi yeni API'ler yok).
 */
final class PrayerSchedule {

    /** Tek bir namaz vakti. */
    static final class Event {
        final String key;   // Imsak, Sunrise, Dhuhr, Asr, Maghrib, Isha
        final String title; // Bildirim başlığı, örn. "İkindi vaktine kalan süre"
        final String name;  // Görünen ad, örn. "İkindi"
        final String hm;    // "15:27"
        final String day;   // Gün etiketi, örn. "6 Aralık Pazar" (aynı gündeki vakitleri gruplar)
        final long ms;      // Epoch milisaniye

        Event(String key, String title, String name, String hm, String day, long ms) {
            this.key = clean(key);
            this.title = clean(title);
            this.name = clean(name);
            this.hm = clean(hm);
            this.day = clean(day);
            this.ms = ms;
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

    /** serialize() çıktısını okur; bozuk satırlar atlanır. */
    static PrayerSchedule parse(String raw) {
        List<Event> list = new ArrayList<Event>();
        if (raw != null && raw.length() > 0) {
            String[] lines = raw.split("\n");
            for (int i = 0; i < lines.length; i++) {
                String[] f = lines[i].split("\t", -1);
                if (f.length < 6) continue;
                try {
                    list.add(new Event(f[0], f[1], f[2], f[3], f[4], Long.parseLong(f[5].trim())));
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
                .append(e.hm).append('\t').append(e.day).append('\t').append(e.ms);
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

    /** Genişletilmiş bildirim metni: gün etiketi + o günün vakitleri, sıradaki işaretli. */
    String dayText(Event next) {
        StringBuilder sb = new StringBuilder();
        sb.append(next.day);
        for (int i = 0; i < events.size(); i++) {
            Event e = events.get(i);
            if (!e.day.equals(next.day)) continue;
            sb.append('\n').append(e.ms == next.ms ? "▶ " : "• ").append(e.name).append(' ').append(e.hm);
        }
        return sb.toString();
    }

    /** Ayraç karakterlerini (sekme, satır sonu) temizler; null'ı boş yapar. */
    static String clean(String s) {
        if (s == null) return "";
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }
}
