# Namaz Rehberi – Google Play Yayın Rehberi

Paket adı: `com.namazrehberi.app` · Hedef SDK: 36 (Android 16) · Min SDK: 24 (Android 7.0)

## 1. Yayından önce yapmanız gerekenler (sırayla)

1. **Play Console geliştirici hesabı** açın (tek seferlik 25 USD). Kişisel hesapta kimlik doğrulaması gerekir.
2. **Gizlilik politikası adresini yayınlayın.** Metin `docs/privacy.html` dosyasında hazır.
   GitHub → Settings → Pages → *Deploy from a branch* → Branch: `main`, klasör: `/docs` → Save.
   Adres şu olur: `https://benbilmem07.github.io/namaz-rehberi/privacy.html`
   Bu adresi Play Console'da "Gizlilik politikası" alanına yazın. Sayfadaki iletişim bölümüne kendi e-posta adresinizi de eklemeniz önerilir.
3. **Yükleme anahtarı (upload key) oluşturun** (bir kez, kendi bilgisayarınızda):
   ```
   keytool -genkeypair -v -keystore namaz-upload.jks -alias namaz -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 namaz-upload.jks > namaz-upload.b64
   ```
   `namaz-upload.jks` dosyasını ve parolaları güvenli bir yerde (parola yöneticisi + ikinci bir yedek) saklayın. Dosya depoya **yüklenmemeli**.
4. GitHub → Settings → Secrets and variables → Actions → *New repository secret* ile şu dört gizli değeri ekleyin:
   - `ANDROID_KEYSTORE_BASE64` → `namaz-upload.b64` dosyasının içeriği
   - `ANDROID_KEYSTORE_PASSWORD` → anahtar deposu parolası
   - `ANDROID_KEY_ALIAS` → `namaz`
   - `ANDROID_KEY_PASSWORD` → anahtar parolası
5. Actions → *Build APK* → **Run workflow**. Bitince "NamazRehberi-Play-AAB" çıktısını indirin (`.aab`). Play Console'a **APK değil AAB** yüklenir.
6. Play Console'da uygulamayı oluşturun, **Play Uygulama İmzalama**yı (Play App Signing) kabul edin ve AAB'yi önce *Dahili test* ya da *Kapalı test* kanalına yükleyin.
7. Yeni kişisel hesaplarda üretime çıkmadan önce **kapalı test** şartı vardır (en az 12 test kullanıcısı, 14 gün kesintisiz). Güncel kuralı Play Console'daki "Üretime erişim" bölümünden kontrol edin.
8. Aşağıdaki formları doldurun, mağaza görsellerini yükleyin, üretime gönderin.

> Her derlemede `versionCode` otomatik artar (GitHub çalıştırma numarası). Play aynı numarayı iki kez kabul etmez.

## 2. Teknik uygunluk (kontrol edildi)

| Konu | Durum |
|---|---|
| Hedef API 36 (31 Ağustos 2026'dan beri yeni uygulama ve güncellemelerde zorunlu) | ✔ Capacitor 8 ile `targetSdk 36`, `compileSdk 36` (CI kaydında doğrulandı) |
| Android App Bundle (AAB) | ✔ Workflow `bundleRelease` + `jarsigner` ile imzalı AAB üretir (anahtar gizli değerleri tanımlanınca) |
| 64 bit / 16 KB sayfa boyutu | ✔ Uygulamada yerel (.so) kütüphane yok, uyarı gerektirmez |
| Düz HTTP (cleartext) trafik | ✔ Kapalı |
| Otomatik yedekleme | ✔ Kapalı (`allowBackup=false`) |
| Hata ayıklama / WebView debug | ✔ Release'de kapalı |
| Kenardan kenara (edge-to-edge) | ✔ Capacitor 8 SystemBars + pencere rengi; **gerçek cihazda bir kez görsel kontrol edin** |
| Gizlilik politikası (uygulama içi + web) | ✔ `Gizlilik ve güvenlik` sayfası ve `docs/privacy.html` |
| Reklam / analitik / satın alma | ✔ Yok |

**Gerçek cihazda denenmesi gerekenler:** bildirimler (Android 13+ izin penceresi), "Tam zamanlı alarm" izni akışı, kıraat indirme/çevrimdışı çalma, durum çubuğu ve gezinme çubuğu görünümü (Android 15/16).

## 3. İzin bildirimleri (Play Console → Uygulama içeriği)

Uygulamanın birleştirilmiş manifestindeki izinler ve gerekçeleri:

| İzin | Gerekçe |
|---|---|
| `INTERNET` | Namaz vakitleri ve kıraat sesi |
| `POST_NOTIFICATIONS` | Vakit hatırlatması, geri sayım, günün içeriği |
| `SCHEDULE_EXACT_ALARM` | Vakit hatırlatmalarının dakikasında gelmesi. Kullanıcı izin vermezse uygulama yaklaşık zamanlı çalışır (çökmez) |
| `RECEIVE_BOOT_COMPLETED` | Cihaz yeniden başlayınca hatırlatmaları yeniden kurmak |
| `WAKE_LOCK` | Bildirimin zamanında teslimi (bildirim eklentisi) |

Önemli: **`USE_EXACT_ALARM` kullanmayın.** Google bu izni yalnızca alarm, zamanlayıcı ve takvim uygulamalarına izin veriyor; namaz vakti hatırlatıcısı bu gruba girmediği için reddedilme riski var. `SCHEDULE_EXACT_ALARM` (kullanıcının izin verdiği) doğru seçimdir. Play Console'daki "Tam zamanlı alarm" beyanında işlevi "Namaz vakti hatırlatması; kullanıcı yaklaşan vakitten haberdar olmak için tam zamanlı bildirim bekler" diye açıklayın.

Ön plan hizmeti (foreground service) **kullanılmıyor**; bu beyanı doldurmanız gerekmez.

## 4. Veri güvenliği formu (önerilen cevaplar)

- Uygulama veri **toplar mı?** → Geliştirici olarak veri toplamıyoruz; ancak cihaz dışına veri gönderiliyor (aşağıdaki üçüncü taraf istekleri). Google'ın tanımına göre bir üçüncü tarafa gönderilen veri "paylaşım" sayılabilir. Temkinli ve doğru bildirim:
  - **Konum → Yaklaşık konum:** Paylaşılıyor (Aladhan servisine, kullanıcının seçtiği ilçenin koordinatları). Amaç: *Uygulama işlevselliği*. Opsiyonel değil. Kullanıcı yalnızca il/ilçe seçer, cihaz konumu okunmaz.
  - Diğer tüm veri türleri (kişisel bilgi, finansal, sağlık, mesajlar, fotoğraf/video, ses, dosyalar, takvim, kişiler, uygulama etkinliği, web geçmişi, cihaz/diğer kimlikler): **Toplanmıyor / paylaşılmıyor**.
- Veriler iletimde şifreleniyor mu? → **Evet** (HTTPS).
- Kullanıcı veri silme isteyebilir mi? → Veri yalnızca cihazdadır; uygulamayı silince kalkar. Formda "Hayır, ancak uygulama verileri cihazdan silinebilir" şeklinde yanıtlanır.
- Gizlilik politikası bağlantısı: yukarıdaki adres.

> Bu form sizin beyanınızdır; uygulamaya yeni bir özellik (ör. GPS ile konum, analitik, reklam) eklerseniz güncellemeniz gerekir.

## 5. Diğer Uygulama içeriği formları

- **Reklamlar:** Reklam içermiyor.
- **Hedef kitle:** Çocuklara özel tasarlanmadığı için yalnızca **13 yaş ve üzeri** gruplarını işaretleyin. 12 yaş altını işaretlerseniz "Aile politikası" gereksinimleri devreye girer.
- **İçerik derecelendirme anketi:** Şiddet, cinsellik, kumar, uyuşturucu, kullanıcı etkileşimi, konum paylaşımı: hepsi **Hayır**. Dini içerik tek başına yaş kısıtı getirmez. Beklenen sonuç: Herkes (3+/PEGI 3 benzeri).
- **Sağlık / finans / haber / devlet uygulaması:** Hayır. Uygulama bir devlet kurumu adına yayınlanmıyor; mağaza metninde "resmî" ifadesi kullanmayın.
- **COVID-19, hesap silme:** Hesap sistemi yok → "hesap oluşturma yok" beyanı.
- **Kategori:** *Yaşam tarzı* veya *Kitaplar ve referans*.

## 6. Dikkat edilmesi gereken içerik / telif riskleri

Bu bölümü gerçekten okuyun; Play'de askıya alınma nedeni en çok buradan çıkar.

1. **Kur'an metni (Tanzil, Uthmani Minimal):** CC BY 3.0 benzeri koşullar: metin değiştirilmemeli, kaynak (tanzil.net bağlantısı) belirtilmeli. Uygulama bunu yapıyor. Tanzil metnini kullanırken lisans metninin tamamını (`quran/` dosyalarındaki başlık) bozmayın.
2. **Diyanet meali:** Diyanet İşleri Başkanlığı mealinin telif/yeniden dağıtım izni **doğrulanmadı.** Mağazada ticari olmayan, ücretsiz dağıtım bile telif şikâyetine konu olabilir. Önerilen güvenli yol: Diyanet'ten yazılı izin almak ya da kamuya açık izinle yayımlanan bir mealle değiştirmek. Karar sizin; bu risk Play'in "Fikri mülkiyet" politikası kapsamındadır.
3. **Kıraat sesleri (everyayah.com, islamic.network):** Kayıtlar okuyucuların/yayıncıların hakkıdır. Uygulama sesleri kendi paketine gömmüyor, ilgili sitelerden akış/indirme yapıyor. İndirme özelliği "kopyalama" sayılabilir. Yayın öncesi sitelerin kullanım koşullarını kontrol edin veya izin isteyin; belirsizlikte indirme özelliğini kapatmak daha güvenli.
4. **Görseller:** Abdest ve namaz görsellerinin telif durumu sizdedir (kendi ürettiyseniz sorun yok; yapay zekâ ile ürettiyseniz ilgili aracın ticari kullanım şartlarına bakın).
5. **Dini doğruluk:** Uygulama bir mezhebe göre "genel öğrenme rehberi"dir; ana sayfa altında uyarı mevcut. Mağaza metninde "fetva", "Diyanet'in resmî uygulaması" gibi iddialardan kaçının.
6. **Tahmin edilen vakitler:** Vakitler Aladhan (Diyanet yöntemi) ile hesaplanır, Diyanet'in resmî takviminden birkaç dakika sapabilir. Mağaza metninde bu cümle var (aşağıda).

## 7. Mağaza girişi (Türkçe)

**Uygulama adı (≤30):** Namaz Rehberi

**Kısa açıklama (≤80):**
Namaz, abdest ve Kur'an-ı Kerim; Hanefî mezhebine göre adım adım rehber.

**Tam açıklama (≤4000):**

Namaz Rehberi, namazı yeni öğrenenler ve unuttuklarını tazelemek isteyenler için Hanefî mezhebine göre hazırlanmış sade bir rehberdir. Hesap, reklam ve takip yoktur.

**Neler var?**

• **Abdest:** Dokuz adımda görsellerle abdest, farzlar ve abdestten sonra okunacak dua.
• **Namaz:** Beş vakit namazın kılınışı rekât rekât; okunacak sure ve dualar, Arapçası, Türkçe okunuşu ve anlamıyla.
• **Kur'an-ı Kerim:** 114 surenin Arapça metni ve Diyanet İşleri Başkanlığı Türkçe meali. Sure arama, ayet ayet ve sure sure dinleme, "Kaldığın yerden devam et".
• **Kıraat dinleme:** Seçtiğin okuyucuyla ayet ayet ya da tüm sure; istersen sureyi telefonuna indirip internetsiz dinle.
• **Namaz vakitleri:** İl ve ilçeni seç, günlük vakitleri gör. Vakit girişinde ve kalan süre için bildirim al.
• **Ana sayfa:** Bugünün tarihi (miladi ve hicri), yaklaşan mübarek günler ve kandiller, her gün bir ayet, hadis ya da dua.
• **Gizlilik:** Hesap yok, reklam yok, izleme yok. Konum izni istenmez; il ve ilçeyi sen seçersin.

**İyi bilinmeli:** Namaz vakitleri Aladhan servisiyle hesaplanır ve Diyanet İşleri Başkanlığı'nın resmî takviminden birkaç dakika farklı olabilir. Uygulama resmî bir kurumu temsil etmez; genel öğrenme amaçlıdır. Ayrıntılar için ehil bir hocaya veya Diyanet İşleri Başkanlığı kaynaklarına başvurun. Kur'an metni Tanzil Project'ten alınmıştır.

**Etiketler / anahtar kelimeler:** namaz, abdest, ezan vakti, namaz vakitleri, Kur'an, meal, kandil, hadis, dua, Hanefî

## 8. Yüklenecek görseller (bu klasörde hazır)

| Dosya | Play alanı | Ölçü |
|---|---|---|
| `app-icon-512.png` | Uygulama simgesi | 512×512 |
| `feature-graphic-1024x500.png` | Öne çıkan grafik | 1024×500 |
| `screenshots/1…6-*.png` | Telefon ekran görüntüleri | 1080×1920 (en az 2, en çok 8) |

Ekran görüntüleri uygulamanın gerçek arayüzünden alınmıştır. Yeni sürümlerde arayüz değişirse yenileyin.

## 9. Yayın öncesi son kontrol listesi

- [ ] Gizlilik politikası adresi çalışıyor ve Play Console'a girildi
- [ ] Yükleme anahtarı oluşturuldu, dört gizli değer eklendi, yedeği güvenli yerde
- [ ] İmzalı AAB üretildi, Dahili test'e yüklendi, gerçek cihazda denendi (bildirim, alarm izni, indirme, görünüm)
- [ ] Veri güvenliği, hedef kitle, içerik derecelendirme, reklam, izin beyanları dolduruldu
- [ ] Diyanet meali ve kıraat sesleri için telif kararı verildi
- [ ] Kapalı test şartı (gerekiyorsa) tamamlandı
- [ ] Mağaza metni ve görseller yüklendi, ülke/dil seçildi (Türkiye, Türkçe)
