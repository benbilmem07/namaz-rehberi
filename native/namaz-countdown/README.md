# namaz-countdown

Kilit ekranında ve bildirim panelinde **sıradaki namaz vaktine canlı geri sayım** gösteren yerel Capacitor eklentisi (yalnızca Android).

## Nasıl çalışır

- Geri sayımı uygulama değil, Android'in bildirim kronometresi çizer (`setUsesChronometer` + `setChronometerCountDown`). Uygulama kapalıyken de akar, pil harcamaz.
- Uygulama, vakit listesini (JS tarafı 14 gün gönderir) `SharedPreferences`'a kaydeder ve sıradaki vakte bir alarm kurar.
- Alarm vakitte çalınca `PrayerAlarmReceiver` bildirimi bir sonraki vakte çevirir ve yeni alarmı kurar. Telefon yeniden başlayınca, uygulama güncellenince ve saat/saat dilimi değişince de aynısı olur.
- Liste biterse (uygulama 14 günden uzun süre açılmazsa) "Vakitler güncel değil" bildirimi gösterilir.

## JS API

```js
Capacitor.Plugins.NamazCountdown.start({
  place: 'Demre',
  events: [{ key: 'Asr', title: 'İkindi vaktine kalan süre', name: 'İkindi',
             hm: '15:27', day: '6 Aralık Pazar', ms: 1796560000000 }]
});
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
