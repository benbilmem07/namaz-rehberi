package com.namazrehberi.countdown;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

/**
 * JDK ile çalışan basit kontrol (JUnit gerekmez):
 *   javac -encoding UTF-8 -d out android/src/main/java/com/namazrehberi/countdown/PrayerSchedule.java \
 *         test/com/namazrehberi/countdown/PrayerScheduleCheck.java
 *   java -Dfile.encoding=UTF-8 -cp out com.namazrehberi.countdown.PrayerScheduleCheck
 */
public class PrayerScheduleCheck {
    static int failed = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "OK    " : "HATA  ") + name);
        if (!ok) failed++;
    }

    static long t(int y, int mo, int d, int h, int mi) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, mo - 1, d, h, mi, 0);
        return c.getTimeInMillis();
    }

    static final String[] CUR = {"İmsak vakti", "Güneş doğdu", "Öğle vakti", "İkindi vakti", "Akşam vakti", "Yatsı vakti"};

    /** Bir günün altı vaktini üretir. hm: o günün saatleri. */
    static void addDay(List<PrayerSchedule.Event> out, int y, int mo, int d, String label, String[] hm) {
        long dayMs = t(y, mo, d, 0, 0);
        for (int i = 0; i < 6; i++) {
            String[] p = hm[i].split(":");
            long ms = t(y, mo, d, Integer.parseInt(p[0]), Integer.parseInt(p[1]));
            out.add(new PrayerSchedule.Event(PrayerSchedule.KEYS[i], PrayerSchedule.NAMES[i] + " vaktine kalan süre",
                PrayerSchedule.NAMES[i], hm[i], label, ms, CUR[i], dayMs));
        }
    }

    static boolean same(String[] a, String... b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (!a[i].equals(b[i])) return false;
        return true;
    }

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Istanbul"));

        List<PrayerSchedule.Event> list = new ArrayList<PrayerSchedule.Event>();
        // Karışık sırada ver: sıralama doğru olmalı
        addDay(list, 2026, 12, 7, "7 Aralık Pazartesi", new String[] {"05:59", "07:26", "12:52", "15:27", "17:35", "18:56"});
        addDay(list, 2026, 12, 5, "5 Aralık Cumartesi", new String[] {"05:57", "07:24", "12:50", "15:26", "17:34", "18:54"});
        addDay(list, 2026, 12, 6, "6 Aralık Pazar", new String[] {"05:58", "07:25", "12:51", "15:27", "17:35", "18:55"});
        Collections.reverse(list);
        PrayerSchedule s = PrayerSchedule.of(list);

        check("18 vakit", s.size() == 18);

        // --- sıradaki / mevcut ---
        long n1 = t(2026, 12, 6, 10, 53);
        check("10:53'te sıradaki Öğle", s.next(n1).key.equals("Dhuhr") && s.next(n1).hm.equals("12:51"));
        check("10:53'te mevcut Güneş (doğdu)", s.current(n1).key.equals("Sunrise") && s.current(n1).cur.equals("Güneş doğdu"));
        long n2 = t(2026, 12, 6, 15, 30);
        check("15:30'da mevcut İkindi", s.current(n2).key.equals("Asr") && s.current(n2).cur.equals("İkindi vakti"));
        check("15:30'da sıradaki Akşam", s.next(n2).key.equals("Maghrib"));
        long exact = t(2026, 12, 6, 12, 51);
        check("Tam vakitte mevcut Öğle, sıradaki İkindi", s.current(exact).key.equals("Dhuhr") && s.next(exact).key.equals("Asr"));
        long night = t(2026, 12, 7, 3, 0);
        check("Gece 03:00'te mevcut dünün Yatsısı", s.current(night).key.equals("Isha") && s.current(night).hm.equals("18:55"));
        check("Gece 03:00'te sıradaki bugünün İmsakı", s.next(night).key.equals("Imsak") && s.next(night).hm.equals("05:59"));
        check("Listeden önce mevcut yok (null)", s.current(t(2026, 12, 1, 0, 0)) == null);
        check("Liste bitince sıradaki null", s.next(t(2026, 12, 8, 0, 0)) == null);

        // --- günün altı sütunu ---
        check("10:53'te bugünün saatleri",
            same(s.dayTimes(n1, s.next(n1), s.current(n1)), "05:58", "07:25", "12:51", "15:27", "17:35", "18:55"));
        check("21:00'de (Yatsıdan sonra) yine bugünün saatleri",
            same(s.dayTimes(t(2026, 12, 6, 21, 0), s.next(t(2026, 12, 6, 21, 0)), s.current(t(2026, 12, 6, 21, 0))),
                "05:58", "07:25", "12:51", "15:27", "17:35", "18:55"));
        check("Gece 03:00'te yeni günün saatleri (dünün Yatsısı mevcut olsa da)",
            same(s.dayTimes(night, s.next(night), s.current(night)), "05:59", "07:26", "12:52", "15:27", "17:35", "18:56"));
        long far = t(2026, 12, 20, 12, 0); // listede o gün yok
        check("Günü olmayan gün: sıradaki yoksa/ mevcut yoksa tümü --:--",
            same(s.dayTimes(far, s.next(far), s.current(far)), "--:--", "--:--", "--:--", "--:--", "--:--", "--:--"));

        // --- sütun ve gün sınırları ---
        check("Sütun numaraları", PrayerSchedule.columnOf("Imsak") == 0 && PrayerSchedule.columnOf("Asr") == 3 && PrayerSchedule.columnOf("Isha") == 5);
        check("Bilinmeyen anahtar -1", PrayerSchedule.columnOf("???") == -1);
        check("startOfDay", PrayerSchedule.startOfDay(n1) == t(2026, 12, 6, 0, 0));
        check("nextMidnight", PrayerSchedule.nextMidnight(n1) == t(2026, 12, 7, 0, 0));
        check("nextMidnight tam gece yarısında bir sonrakini verir", PrayerSchedule.nextMidnight(t(2026, 12, 7, 0, 0)) == t(2026, 12, 8, 0, 0));
        check("nextMidnight ay sonu", PrayerSchedule.nextMidnight(t(2026, 12, 31, 23, 59)) == t(2027, 1, 1, 0, 0));

        // --- serileştirme ---
        PrayerSchedule r = PrayerSchedule.parse(s.serialize());
        check("Gidiş-dönüş boyutu", r.size() == 18);
        PrayerSchedule.Event e = r.next(n1);
        check("Gidiş-dönüş alanlar", e.title.equals("Öğle vaktine kalan süre") && e.cur.equals("Öğle vakti") && e.dayMs == t(2026, 12, 6, 0, 0));
        check("Gidiş-dönüş sütunlar aynı",
            same(r.dayTimes(n1, r.next(n1), r.current(n1)), "05:58", "07:25", "12:51", "15:27", "17:35", "18:55"));

        // --- eski / bozuk veri ---
        PrayerSchedule old = PrayerSchedule.parse("Asr\tt\tİkindi\t15:27\tgün\t42");
        check("Eski 6 alanlı kayıt okunur", old.size() == 1 && old.next(0).cur.equals("İkindi") && old.next(0).dayMs == 0);
        check("Boş metin", PrayerSchedule.parse("").size() == 0);
        check("null metin", PrayerSchedule.parse(null).size() == 0);
        check("Bozuk satır atlanır", PrayerSchedule.parse("a\tb\tc\n" + "Asr\tt\tİkindi\t15:27\tgün\t42").size() == 1);
        check("Sayı olmayan ms atlanır", PrayerSchedule.parse("Asr\tt\tİkindi\t15:27\tgün\tabc").size() == 0);
        check("Sayı olmayan dayMs atlanır", PrayerSchedule.parse("Asr\tt\tİkindi\t15:27\tgün\t42\tİkindi vakti\txyz").size() == 0);

        // --- ayraç karakterleri ---
        PrayerSchedule.Event dirty = new PrayerSchedule.Event("k", "baş\tlık", "ad\nsoyad", "10:00", "gün", 7, "şu\tan", 0);
        PrayerSchedule d = PrayerSchedule.parse(PrayerSchedule.of(Collections.singletonList(dirty)).serialize());
        check("Sekme/satır sonu temizlenir",
            d.size() == 1 && d.next(0).title.equals("baş lık") && d.next(0).name.equals("ad soyad") && d.next(0).cur.equals("şu an"));

        System.out.println(failed == 0 ? "\nTÜM KONTROLLER GEÇTİ" : "\n" + failed + " KONTROL BAŞARISIZ");
        System.exit(failed == 0 ? 0 : 1);
    }
}
