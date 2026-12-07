# VHS Cam: geliştirme

Uygulamanın ne olduğu için [README](../README.md) dosyasına bakın. Bu sayfa derleme, testler, sürüm çıkarma, proje yapısı ve cihazda deneme listesi içindir.

## Derleme ve testler

JDK 17 veya üstü ve Android SDK gerekir; CI JDK 21 kullanır.

```bash
./gradlew :app:assembleDebug             # debug APK: app/build/outputs/apk/debug/
./gradlew -p core test                   # stiller ve ayarları, DSP, yön matematiği, tarih testleri (saf JVM)
./gradlew :app:testDebugUnitTest         # uygulama birim testleri (dokunma hareketleri dahil)
./gradlew :app:recordRoborazziDebug      # ekran görüntüleri: app/build/outputs/roborazzi/
./gradlew :app:lintDebug
```

Shader'ları telefonsuz denemek için `tools/shader-lab`, uygulamadaki GLSL dosyalarının aynısını tarayıcıda (WebGL2) çalıştırır:

```bash
npm i -D playwright && npx playwright install chromium
node tools/shader-lab/render.mjs görsel-klasörü çıktı-klasörü
```

README görselleri (`docs/images`) `tools/readme` sayfalarından üretilir. Ekran şeridi için Roborazzi ekran görüntülerinin klasörünü verin:

```bash
node tools/readme/render.mjs app/build/outputs/roborazzi
```

**Geliştirme derlemeleri:** Her CI çalışması bir debug APK da üretir. **Actions** sekmesinde **Android CI** iş akışının son yeşil çalışmasını açın ve **Artifacts** bölümünden **vhs-cam-debug-apk** dosyasını indirin. Debug APK'lar her çalışmada farklı bir anahtarla imzalanır; birinden diğerine geçerken önce eskisini kaldırmanız gerekebilir.

## Yeni sürüm çıkarmak

1. `app/build.gradle.kts` içinde `versionCode` ve `versionName` değerlerini artırın; isterseniz `docs/release-notes/vX.Y.md` dosyasına sürüm notlarını yazın.
2. `vX.Y` biçiminde bir etiket gönderin (`git tag v0.6 && git push origin v0.6`) ya da GitHub'da **Actions → Release → Run workflow** ile etiketi yazıp çalıştırın; telefondan da yapılabilir.
3. **Release** iş akışı testleri çalıştırır, APK'yı sürüm anahtarıyla imzalar ve GitHub'da sürümü yayınlar.

İmza anahtarı depoda değil, iki depo sırrında (Settings → Secrets and variables → Actions) durur: `SIGNING_KEYSTORE_BASE64` (PKCS#12 anahtar deposunun base64 hâli, takma ad `vhscam`) ve `SIGNING_PASSWORD`. Bu sırlar yoksa iş akışı sürümü yalnızca o çalışmada var olan tek seferlik bir anahtarla imzalar: APK yine kurulur, ama sonraki sürüm onun üzerine güncelleme olarak kurulamaz. Kalıcı anahtarı kullanıyorsanız bir yedeğini güvenli bir yerde saklayın: sonraki sürümler aynı anahtarla imzalanmazsa Android onları eski sürümün üzerine kurmaz.

## Proje yapısı

| Klasör | İçerik |
|---|---|
| `core/` | Android'den bağımsız Kotlin: 24 stil, film stokları ve her stilin ayarları (`look/`), kaset sesi DSP'si, elle pozlama hesabı, yön matematiği, GIF kodlayıcı, film rulosu ve stop-motion kuralları, tarih damgası biçimleri |
| `app/src/main/assets/shaders/` | GLSL ES 3.00 geçişleri: VHS (renk, bant, sunum), Super 8, MiniDV, NightShot, tüplü TV, film stokları, CCD, Mavica, 8-bit, webcam, kapaklı telefon, fiş, CCTV, Polaroid, kullan-at; hâle ve iz geçişleri |
| `app/.../camera/` | CameraX oturumu, netleme ve pozlama, fotoğraf ve video işleme hatları; `LookFactory` bir stili ve ayarlarını render ayarlarına çevirir |
| `app/.../gl/` | EGL, `SurfaceProcessor` (canlı efekt), `LookRenderer`, fotoğraf için `StillRenderer`, ekran yazıları |
| `app/.../audio/` | Media3 Transformer ile kaset sesi |
| `app/.../media/` | Galeriye kayıt, saklanan orijinaller, film rulosu, stop-motion, GIF ve TV klibi |
| `app/.../launch/` | Widget, Hızlı Ayarlar kutucuğu ve başlatma kısayolları |
| `app/.../settings/` | DataStore ayarları; stil ayarları `tune_<stil>_<ayar>`, efekt ayarları `effect_level_<efekt>` anahtarlarında |
| `app/.../ui/` | Compose arayüzü: kamera, stiller ve ayarları, galeri ve oynatıcı, stil değiştirme, tanıtım, ayarlar, izin ekranı |
| `tools/shader-lab/` | Shader deneme ortamı; stil küçük resimleri ve tanıtım görselleri |
| `tools/readme/` | README görselleri: banner, stiller sayfası ve ekran şeridi |

## Cihaz test listesi

Kamera ve GPU davranışı yalnızca gerçek cihazda doğrulanabilir. Yeni bir sürümü denerken:

- [ ] **Yön:** Arka ve ön kamerayla, telefon dik ve yan tutulurken video çekin. Tarama çizgileri ve titreme izleyiciye göre yatay olmalı; tarih damgası sol altta ve okunur olmalı (ön kamerada ters yazı olmamalı).
- [ ] **Fotoğraf stilleri:** Her başlıktan birkaç stille (örneğin VHS, 35mm, Polaroid, Fiş kamera) dik ve yan tutarak çekin. Kaydedilen fotoğrafın yönü ve kırpması vizörle aynı olmalı. Polaroid'de çerçeve olmalı; ön kamerada "Selfie'leri aynala" ayarı çalışmalı.
- [ ] **Stil ayarları:** Bir stilin ayarlarındaki her sürgü, seçim ve anahtar vizörü hemen değiştirmeli ve uygulama yeniden açılınca yerinde kalmalı; **Stili sıfırla** stili tasarlandığı hâline döndürmeli. Super 8, webcam ve CCTV'de seçilen kare hızı videoda görülmeli.
- [ ] **Efektler:** Efekt tuşundaki her efekt ve ayarı vizörde ve kayıtta görünmeli; strobe ve iz hareketle belli olmalı.
- [ ] **Kaydırma:** Vizörü yana kaydırınca mod, yukarı ya da aşağı kaydırınca kamera değişmeli; kayıt sırasında ve fotokabin çekerken hiçbiri değişmemeli. Dokunarak netleme ve iki parmakla zoom yine çalışmalı.
- [ ] **Netleme:** Dokununca halka "netlendi" ya da "başarısız" göstermeli. Uzun basınca AE/AF KİLİT çipi çıkmalı; çipe dokununca kilit kalkmalı.
- [ ] **Pozlama ve zoom:** EV slider'ı parlaklığı değiştirmeli; iki parmakla ve hazır düğmelerle zoom çalışmalı.
- [ ] **Dijital zoom:** Her stilde, fotoğrafta ve videoda lensin sonundan sonra zoom sürmeli; çipteki çarpı zoom'u 1×'e döndürmeli.
- [ ] **Pro:** ISO ve enstantane değiştikçe parlaklık değişmeli; yalnızca biri seçilince parlaklık korunmalı; fotoğraf aynı ayarlarla kaydedilmeli. Manuel netleme slider'ı netliği değiştirmeli ve pembe kenar vurgusu görünmeli; kaydedilen videoda bu vurgu olmamalı. Beyaz dengesi hazır ayarları renkleri değiştirmeli.
- [ ] **Flaş ve fener:** Fotoğrafta flaş modları, videoda fener çalışmalı.
- [ ] **Zamanlayıcı ve tuşlar:** 3 ve 10 saniyelik geri sayım; ses tuşuyla çekim.
- [ ] **Kayıt:** Duraklat ve devam et (devamda kısa bozulma); 4:3/16:9 ve SD/HD/FHD seçenekleri.
- [ ] **Ses:** Kaset sesi açıkken ve kapalıyken kayıt; mikrofon izni verilmeden kayıt (sessiz video).
- [ ] **Kayıp olmamalı:** Kayıt ya da kaset sesi işlenirken uygulamayı arka plana alın veya kapatın; video yine Kasetler'de görünmeli.
- [ ] **Kamera saati:** Özel bir tarih ayarlayın; damgada o tarih görünmeli ve saat ilerlemeye devam etmeli.
- [ ] **Fader ve mavi ekran:** Kayıt mavi ekranla başlamalı, fader açıkken başta/sonda ve duraklatmada kararma olmalı.
- [ ] **Aralıklı çekim:** Kaydedilen video bir saniyelik parçalardan oluşmalı; rozet geri sayımı göstermeli.
- [ ] **Çift çekim:** Destekleyen telefonda iki kamera birlikte görünmeli; küçük görüntünün yeri ve yönü doğru olmalı.
- [ ] **Fotokabin, çift pozlama, stop-motion ve kullan-at:** Dört karelik şerit; iki pozun tek karede birleşmesi; stop-motion karelerinin videoya dönmesi; rulonun ertesi sabah galeriye düşmesi.
- [ ] **Kasetler:** Fotoğraf yakınlaştırma, paylaşma ve silme. Uzun basıp birkaç çekim seçme, birlikte paylaşma ve silme; iki parmakla 3 ile 5 sütun arası (yeniden açınca kalmalı); görüntüleyiciyi aşağı çekerek kapatma.
- [ ] **Oynatıcı:** Zaman çubuğuyla sarma; iki kez dokununca 5 saniye ileri ya da geri.
- [ ] **GIF, TV ve stil değiştirme:** Videodan GIF; Televizyona koy (9:16) klibi; eski bir fotoğrafın stilini ve ayarlarını değiştirip yeni fotoğraf olarak kaydetme.
- [ ] **Hızlı başlatma:** Widget, Hızlı Ayarlar kutucuğu, kilit ekranı kamerası ve uygulama kısayolları.
- [ ] **İlk açılış:** Tanıtım ekranı bir kez görünmeli; açılış animasyonu ve televizyon gibi açılma akıcı olmalı.
- [ ] **Akıcılık:** Düşük seviye bir telefonda vizör ve kayıt yaklaşık 30 fps olmalı.
- [ ] **Ayarlar:** Duvar kâğıdı renkleri, titreşim ve deklanşör sesi anahtarları.
