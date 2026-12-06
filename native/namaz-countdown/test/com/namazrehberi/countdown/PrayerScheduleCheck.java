package com.namazrehberi.countdown;

import java.util.ArrayList;
import java.util.List;

/**
 * JDK ile çalışan basit kontrol (JUnit gerekmez):
 *   javac -d out android/src/main/java/com/namazrehberi/countdown/PrayerSchedule.java \
 *         test/com/namazrehberi/countdown/PrayerScheduleCheck.java
 *   java -cp out com.namazrehberi.countdown.PrayerScheduleCheck
 */
public class PrayerScheduleCheck {
    static int failed = 0;

    static void check(String name, boolean ok) {
        System.out.println((ok ? "OK    " : "HATA  ") + name);
        if (!ok) failed++;
    }

    static PrayerSchedule.Event ev(String key, String name, String hm, String day, long ms) {
        return new PrayerSchedule.Event(key, name + " vaktine kalan süre", name, hm, day, ms);
    }

    public static void main(String[] args) {
        // Karışık sırada ver: sıralama doğru olmalı
        List<PrayerSchedule.Event> list = new ArrayList<PrayerSchedule.Event>();
        list.add(ev("Asr", "İkindi", "15:27", "6 Aralık Pazar", 3000));
        list.add(ev("Imsak", "İmsak", "05:58", "6 Aralık Pazar", 1000));
        list.add(ev("Dhuhr", "Öğle", "12:51", "6 Aralık Pazar", 2000));
        list.add(ev("Imsak", "İmsak", "05:59", "7 Aralık Pazartesi", 5000));
        list.add(ev("Isha", "Yatsı", "18:55", "6 Aralık Pazar", 4000));
        PrayerSchedule s = PrayerSchedule.of(list);

        check("5 vakit", s.size() == 5);
        check("1500'de sıradaki Öğle", s.next(1500).key.equals("Dhuhr"));
        check("0'da sıradaki İmsak", s.next(0).ms == 1000);
        check("Tam vakitte (2000) sıradaki İkindi", s.next(2000).key.equals("Asr"));
        check("Yatsıdan sonra ertesi gün İmsak", s.next(4001).day.equals("7 Aralık Pazartesi"));
        check("Liste bitince null", s.next(5000) == null);

        // Serileştirme gidiş-dönüş
        PrayerSchedule r = PrayerSchedule.parse(s.serialize());
        check("Gidiş-dönüş boyutu", r.size() == 5);
        check("Gidiş-dönüş içerik", r.next(1500).hm.equals("12:51") && r.next(1500).title.equals("Öğle vaktine kalan süre"));

        // Bozuk veri
        check("Boş metin", PrayerSchedule.parse("").size() == 0);
        check("null metin", PrayerSchedule.parse(null).size() == 0);
        check("Bozuk satır atlanır", PrayerSchedule.parse("a\tb\tc\n" + "Asr\tt\tİkindi\t15:27\tgün\t42").size() == 1);
        check("Sayı olmayan ms atlanır", PrayerSchedule.parse("Asr\tt\tİkindi\t15:27\tgün\tabc").size() == 0);

        // Ayraç karakterleri veriyi bozmamalı
        PrayerSchedule.Event dirty = new PrayerSchedule.Event("k", "baş\tlık", "ad\nsoyad", "10:00", "gün", 7);
        PrayerSchedule d = PrayerSchedule.parse(PrayerSchedule.of(java.util.Collections.singletonList(dirty)).serialize());
        check("Sekme/satır sonu temizlenir", d.size() == 1 && d.next(0).title.equals("baş lık") && d.next(0).name.equals("ad soyad"));

        // Genişletilmiş metin: yalnızca aynı gün, sıradaki işaretli
        String text = s.dayText(s.next(1500));
        System.out.println("--- dayText ---\n" + text + "\n---------------");
        check("Gün başlığı ilk satır", text.startsWith("6 Aralık Pazar\n"));
        check("Sıradaki işaretli", text.contains("▶ Öğle 12:51"));
        check("Diğerleri madde işaretli", text.contains("• İmsak 05:58") && text.contains("• İkindi 15:27"));
        check("Ertesi günün vakti yok", !text.contains("05:59"));

        System.out.println(failed == 0 ? "\nTÜM KONTROLLER GEÇTİ" : "\n" + failed + " KONTROL BAŞARISIZ");
        System.exit(failed == 0 ? 0 : 1);
    }
}
