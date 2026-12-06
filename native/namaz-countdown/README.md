# namaz-countdown

Kilit ekranında ve bildirim panelinde **mevcut vakti, sıradaki vakte kalan canlı süreyi ve günün altı vaktini** (mevcut vakit işaretli) gösteren yerel Capacitor eklentisi (yalnızca Android).

## Nasıl çalışır

- Bildirim özel bir düzenle (`DecoratedCustomViewStyle` + `RemoteViews`) çizilir: üst satırda mevcut vakit ve sıradaki vakte kalan süre, altında altı vaktin saati; mevcut vaktin sütunu vurgulanır. Genişletilince sıradaki vaktin adı ve konum da görünür.
- Geri sayımı uygulama değil, Android'in `Chronometer` görünümü (geri sayım kipinde) çizer. Uygulama kapalıyken de akar, pil harcamaz.
- Uygulama, vakit listesini (JS tarafı dünden başlayarak yaklaşık 14 gün gönderir) `SharedPreferences`'a kaydeder ve bir alarm kurar.
- Alarm sıradaki vakitte ve her gece yarısında çalar; `PrayerAlarmReceiver` bildirimi yeniler ve yeni alarmı kurar. Telefon yeniden başlayınca, uygulama güncellenince ve saat/saat dilimi değişince de aynısı olur.
- Görünümü değiştirmek için `android/src/main/res/layout/notification_countdown_small.xml` (daraltılmış) ve `notification_countdown_big.xml` (genişletilmiş) düzenlenir; `id`'ler aynı kalmalıdır. Vurgu rengi `CountdownEngine.ACCENT`'tedir.
- Liste biterse (uygulama 14 günden uzun süre açılmazsa) "Vakitler güncel değil" bildirimi gösterilir.

## JS API

```js
Capacitor.Plugins.NamazCountdown.start({
  place: 'Demre',
  events: [{ key: 'Asr', title: 'İkindi vaktine kalan süre', name: 'İkindi',
             hm: '15:27', day: '6 Aralık Pazar', ms: 1796560000000,
             cur: 'İkindi vakti', dayMs: 1796504400000 }]  // dayMs: günün yerel gece yarısı
});
// Mevcut vakti bulabilmek için listede dünün vakitleri de bulunmalıdır.
Capacitor.Plugins.NamazCountdown.stop();
Capacitor.Plugins.NamazCountdown.status(); // { enabled, count, nextMs }
```

## Mantık testi (Android gerekmez)

`PrayerSchedule` Android'e bağımlı değildir ve JDK ile çalıştırılabilir:

```sh
cd native/namaz-countdown
javac -encoding UTF-8 -d /tmp/out \
  android/src/main/java/com/namazrehberi/countdown/PrayerSchedule.java \
  test/com/namazrehberi/countdown/PrayerScheduleCheck.java
java -cp /tmp/out com.namazrehberi.countdown.PrayerScheduleCheck
```

## Notlar

- Küçük bildirim ikonu uygulamadaki `ic_stat_namaz` çizimidir (`resources/ic_stat_namaz.xml`, derlemede kopyalanır).
- Tam saatinde vakit değişimi için "Alarmlar ve hatırlatıcılar" izni gerekir; yoksa değişim birkaç dakika gecikebilir.
