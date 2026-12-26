<div align="center">

[English](README.md) · **Türkçe**

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/01-hireperch.svg" />
  <img src="docs/readme/hireperch/tr/01-hireperch.svg" alt="HirePerch: iş arayışın tek bir yerde. Her başvuruyu kaydedilen ilandan teklife kadar takip eden, kendi sunucunda çalışan bir uygulama." width="100%" />
</picture>

Kendi sunucunda çalışan, açık kaynak bir iş başvurusu takip uygulaması. İlanları herhangi bir iş
sitesinden kaydet, her başvuruyu tek bir panoda takip et ve başvuru formlarını bir tarayıcı
eklentisiyle kendi profilinden doldur. Yapay zekâ özellikleri isteğe bağlı ve Ollama ile kendi
bilgisayarında çalışabilir.

[![CI](https://github.com/osmanbuildsdev/hireperch/actions/workflows/ci.yml/badge.svg)](https://github.com/osmanbuildsdev/hireperch/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-1E6B52.svg)](LICENSE)
![Java 21](https://img.shields.io/badge/Java-21-1E6B52?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4.1-1E6B52?logo=springboot&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-1E6B52?logo=react&logoColor=white)
![Local AI](https://img.shields.io/badge/AI-Ollama_(local)-1E6B52?logo=ollama&logoColor=white)

[Hızlı başlangıç](#hızlı-başlangıç) · [Özellikler](#özellikler) · [Tarayıcı eklentisi](#tarayıcı-eklentisi) · [Yapay zekâ](#yapay-zekâ) · [Teknolojiler](#teknolojiler) · [Geliştirme](#yerel-geliştirme) · [API](#api)

</div>

> Durum: v0.1. Geri bildirim ve hata bildirimlerine açığız.

## Neden HirePerch?

LinkedIn, Kariyer.net, şirket kariyer sayfaları ve referanslar arasında iş aramak çabuk karışır:
Hangi pozisyona hangi CV ile başvurdun, kim hiç dönmedi? Barındırılan takip araçları bunu çözüyor,
ama iş arama sürecini kendi sunucularında tutuyor ve işe yarayan kısımlar için ücret istiyor.

- **Ücretsiz ve açık kaynak.** MIT lisanslı; başkasının sunucusunda hesap açman gerekmez.
- **Verilerin kendi sunucunda.** Dizüstü bilgisayarında ya da ev sunucunda tek bir `docker compose up`.
- **Yapay zekâ senin kurallarınla.** Bir sağlayıcı seçene kadar yapay zekâ kapalı.
  [Ollama](https://ollama.com) ile kendi bilgisayarında çalışır; Google Gemini ve OpenAI de
  destekleniyor, bu durumda ilan, CV metnin ve cevapların o sağlayıcıya gider. Adın, iletişim
  bilgilerin, adresin, doğum tarihin ve linklerin doğrudan form alanlarına yazılır, hiçbir zaman
  yapay zekâya gönderilmez.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/09-private.svg" />
  <img src="docs/readme/hireperch/tr/09-private.svg" alt="İletişim bilgileri profilden doğrudan form alanlarına gider, cevap bankası ise yapay zekâya. Bu örnekte yapay zekâ yerel bir Ollama modeli." width="100%" />
</picture>

## Özellikler

### Her başvuruyu takip et

Kartları **Kaydedildi → Başvuruldu → Mülakat → Teklif** sütunları arasında sürükle ya da arama ve
filtreleri olan, sıralanabilir tablo görünümüne geç. Her başvurunun kendi zaman çizelgesi, notları,
gönderdiğin CV ve ilanla yapay zekâ eşleştirme skoru vardır.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/03-board.svg" />
  <img src="docs/readme/hireperch/tr/03-board.svg" alt="HirePerch panosunda bir kartı Kaydedildi'den Başvuruldu, Mülakat ve Teklif aşamalarına sen sürüklersin. Notları, CV'si ve zaman çizelgesi kartla birlikte kalır." width="100%" />
</picture>

<details>
<summary>Ekran görüntüsü: demo verileriyle pano (arayüz İngilizce)</summary>

<img src="docs/screenshots/board.png" alt="Kaydedildi, Başvuruldu, Mülakat ve Teklif sütunlarında başvurular olan HirePerch panosu" width="900">

</details>

<img src="docs/screenshots/application.png" alt="Başvuru detay paneli: 70 CV eşleştirme skoru, eşleşen beceriler ve bir öneri" width="900">

### Neyin işe yaradığını gör

Gösterge paneli dönüş oranını, şirketlerin ne kadar sürede yanıt verdiğini, başvuruların hangi
aşamaya kadar ilerlediğini ve hangi kaynakların gerçekten dönüş yaptığını gösterir.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/08-insights.svg" />
  <img src="docs/readme/hireperch/tr/08-insights.svg" alt="Demo gösterge panelinden rakamlar: 20 başvuru, 10 yanıt (%50), 5 mülakat ve 8 günlük medyan yanıt süresi." width="100%" />
</picture>

<details>
<summary>Ekran görüntüsü: demo verileriyle gösterge paneli (arayüz İngilizce)</summary>

<img src="docs/screenshots/dashboard.png" alt="Gönderilen başvurular, dönüş oranı, süreç, haftalık etkinlik ve kaynağa göre dönüş oranını gösteren gösterge paneli" width="900">

</details>

Sessiz kalan başvurular takip hatırlatması olarak karşına çıkar. Kaç günün "sessiz" sayılacağını
Ayarlar'daki **Takip hatırlatması** seçeneğinden belirlersin (varsayılan 7 gün). Sonrasına sen karar
verirsin: hatırlatmayı tamamlandı olarak işaretle, ertele ya da kapat.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/07-reminders.svg" />
  <img src="docs/readme/hireperch/tr/07-reminders.svg" alt="Örnek takip hatırlatması: Tandem Bank, Java Developer başvurusuna 28 gündür yanıt vermedi." width="100%" />
</picture>

### Başvuru formlarını doldur

Bir başvuru formundayken eklentide **Bu formu doldur**'a tıkla. İletişim alanları, linkler, konum
ve CV PDF'in doğrudan profilinden gelir. "Neden burada çalışmak istiyorsun?" gibi açık soruları ise
yapay zekâ o ilana göre; profilini, CV'ni ve kendi cevaplarını kullanarak yazar.

Doldurulan her alan renkle işaretlenir: **yeşil** profilinden geldi, **sarı** yapay zekâ yazdı,
**turuncu** ikinci kez bakmaya değer zayıf bir cevap. HirePerch formu asla göndermez, senin yazdığın
bir şeyin üzerine asla yazmaz ve bazı soruları bilerek sana bırakır: ilanı nereden duyduğun,
çalışma izni, vize ve sponsorluk, fırsat eşitliği anketleri ve onay kutuları. İşaretli alanları
kontrol et, boş kalanları kendin cevapla, sonra gönder.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/05-form.svg" />
  <img src="docs/readme/hireperch/tr/05-form.svg" alt="Bu formu doldur, profil bilgilerini ve CV'yi forma, yapay zekâ taslağını açık soruya yazar. Bizi nereden duydunuz ve çalışma izni soruları boş kalır; Gönder'e sen basarsın." width="100%" />
</picture>

<details>
<summary>Ekran görüntüsü: eklentinin doldurduğu bir form (arayüz İngilizce)</summary>

<img src="docs/screenshots/extension-autofill.png" alt="HirePerch'in doldurduğu başvuru formu: iletişim alanları yeşil, yapay zekâ cevapları sarı; 'How did you hear about us' ve çalışma izni boş" width="900">

</details>

### Profilin ve cevap bankan

Bilgilerini bir kez yaz ya da yapay zekânın CV'nden bir taslak hazırlamasına izin ver
(**CV'den doldur**). Cevap bankası, formların sürekli sorduğu sorulara kendi cevaplarını tutar;
yapay zekâ bu cevapların fikrini ve üslubunu korur ve her ilan için yeniden yazar.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/06-answers.svg" />
  <img src="docs/readme/hireperch/tr/06-answers.svg" alt="Neden burada çalışmak istiyorsun sorusuna kayıtlı bir cevap, Kestrel Pay'e uyarlanmış bir yapay zekâ taslağına dönüşür ve kullanmadan önce gözden geçirmen için işaretlenir." width="100%" />
</picture>

<details>
<summary>Ekran görüntüleri: profil sayfası ve cevap bankası (arayüz İngilizce)</summary>

<table>
  <tr>
    <td><img src="docs/screenshots/profile.png" alt="Kişisel bilgiler ve linklerle profil sayfası"></td>
    <td><img src="docs/screenshots/answer-bank.png" alt="İki kayıtlı cevap ve önerilen sorularla cevap bankası"></td>
  </tr>
</table>

</details>

Ayrıca: hangi CV sürümünün dönüş aldığını gösteren bir CV kütüphanesi, İngilizce ve Türkçe arayüz,
OpenAPI belgeleriyle bir [REST API](#api).

## Hızlı başlangıç

[Docker](https://docs.docker.com/get-docker/) gerekli.

```bash
git clone https://github.com/osmanbuildsdev/hireperch.git && cd hireperch
cp .env.example .env        # set POSTGRES_PASSWORD and HIREPERCH_JWT_SECRET (openssl rand -base64 48)
docker compose up -d --build
```

<http://localhost:3000> adresini aç ve bir hesap oluştur. İlk derleme birkaç dakika sürer. Sürümler
yayınlandığında `--build` olmadan hazır imajları da kullanabilirsin.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/10-compose.svg" />
  <img src="docs/readme/hireperch/tr/10-compose.svg" alt="docker compose up -d --build komutu PostgreSQL'i, Spring Boot API'sini ve React web uygulamasını başlatır; ardından localhost:3000 adresini aç." width="100%" />
</picture>

**Önce göz atmak mı istiyorsun?** `.env` dosyasında `HIREPERCH_DEMO=true` ayarla ve 25 örnek başvuruyu
görmek için `demo@hireperch.dev` / `hireperch-demo` ile giriş yap. Demo ayarını gerçek bir sunucuda asla
kullanma.

**Yerel yapay zekâ ile:** `.env` dosyasında `HIREPERCH_AI_PROVIDER=ollama` ayarla, sonra
`docker compose --profile ai up -d --build` komutunu çalıştır. İlk açılış modeli indirir; daha küçük
modeller için [Yapay zekâ](#yapay-zekâ) bölümüne bak.

Güncellemek için: `git pull && docker compose up -d --build`. Verilerin `pgdata` ve `uploads`
birimlerinde (volume) durur. Yedek almak için:

```bash
docker compose exec postgres pg_dump -U hireperch hireperch > backup.sql
```

### Hirelane'den geçiş

HirePerch'in eski adı Hirelane'di. Docker, volume adlarını proje adından türetir; bu yüzden
güncellemeden **önce** eskileri kullanmaya devam etmesini söyle. Verin olduğu yerde kalır:

1. Yedek al: `docker compose exec postgres pg_dump -U hirelane hirelane > backup.sql`
2. Eski container'ları `docker compose down` ile durdur. `-v` ekleme, volume'ları siler.
3. `.env` dosyasına şu satırları ekle, varsa bırak. Farklı `POSTGRES_*` değerleri kullandıysan
   kendi değerlerini koru:

   ```bash
   COMPOSE_PROJECT_NAME=hirelane   # hirelane_pgdata ve hirelane_uploads volume'larını korur
   POSTGRES_DB=hirelane
   POSTGRES_USER=hirelane
   ```
4. `.env` içindeki bütün `HIRELANE_*` değişkenlerini `HIREPERCH_*` yap, değerleri aynı kalsın. Eski
   adlar bir sürüm daha çalışır ve backend logunda uyarı verir.
5. `git pull && docker compose up -d --build` komutunu çalıştır.

Güncellemeden sonra uygulama boş açılırsa 3. adım atlanmıştır. Hiçbir şey kaybolmaz:
`docker compose down` çalıştır, `.env` dosyasını düzelt ve yeniden başlat. `docker-compose.dev.yml`
ile yerel geliştirmede `docker compose -p hirelane-dev -f docker-compose.dev.yml up -d` çalıştır ve
backend'i `HIREPERCH_DB_URL=jdbc:postgresql://localhost:5432/hirelane`, `HIREPERCH_DB_USER=hirelane`
ve `HIREPERCH_DB_PASSWORD=hirelane` ile başlat.

## Tarayıcı eklentisi

Chrome eklentisi (Manifest V3) iki iş yapar. Eklenti arayüzü tarayıcının diline göre Türkçe ya da
İngilizce görünür.

- **HirePerch'e kaydet** (*Save to HirePerch*), açık sekmedeki iş ilanını (pozisyon, şirket, konum,
  açıklama) okur ve panona ekler. Aynı ilanı ikinci kez kaydetmek bir şey değiştirmez. Her sitede
  schema.org JSON-LD verisini okur; LinkedIn ve Kariyer.net için özel ayrıştırıcıları vardır.
- **Bu formu doldur** (*Fill this form*), açık sekmedeki başvuru formunu
  [yukarıda](#başvuru-formlarını-doldur) anlatıldığı gibi doldurur.

İkisi için de pencereyi açman gerekmez. Açık sekmedeki ilanı kaydetmek için **Alt+Shift+S**'ye bas
(HirePerch sayfada küçük bir bildirimle onaylar), formu doldurmak için **Alt+Shift+F**'ye bas ya da
sayfaya sağ tıklayıp *Bu ilanı HirePerch'e kaydet*'i seç. Kısayolları `chrome://extensions/shortcuts`
adresinden değiştirebilirsin. Simgeyi hep görünür tutmak için araç çubuğundaki yapboz parçası
menüsünden HirePerch'i sabitle.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/02-capture.svg" />
  <img src="docs/readme/hireperch/tr/02-capture.svg" alt="Northwind Labs'in bir iş ilanında eklenti pozisyonu, şirketi ve konumu gösterir; HirePerch'e kaydet ilanı panona ekler." width="100%" />
</picture>

<details>
<summary>Ekran görüntüsü: eklenti penceresi (arayüz İngilizce)</summary>

<img src="docs/screenshots/extension-popup.png" alt="İlanın pozisyonu, şirketi, konumu ve linkiyle eklenti penceresi; Save to HirePerch ve Fill this form butonları" width="300">

</details>

Kaynaktan kurmak için:

```bash
cd extension && npm ci && npm run build
```

Chrome'da `chrome://extensions` sayfasını aç, **Geliştirici modu**'nu aç, **Paketlenmemiş öğe yükle**'yi
seç ve `extension/dist` klasörünü göster.

Bağlamak için HirePerch'te **Ayarlar**'ı aç ve **Eklentiyi bağla**'ya tıkla. Eklentide HirePerch'i
açtığın adresi (örneğin `localhost:3000`) ve 6 haneli kodu gir. Kod bir kez çalışır ve 10 dakika
sonra geçersiz olur; böylece şifreni eklentiye hiç yazmazsın. İstersen e-posta ve şifreyle giriş
de duruyor.

Eklenti bir sayfayı sadece butonlarından birine tıkladığında okur ve sadece senin HirePerch
sunucunla konuşur. Başka sitelere erişim izni istemez: sunucun onu CORS üzerinden kabul eder.
[Gizlilik politikasına](docs/PRIVACY.md) bak.

## Yapay zekâ

Bir sağlayıcı seçene kadar yapay zekâ kapalıdır. HirePerch onu üç iş için kullanır:

| Özellik | Ne yapar |
| --- | --- |
| CV eşleştirme | Bir CV'yi ilana göre puanlar (0–100), eşleşen ve eksik becerileri listeler, deneyim uydurmayan en fazla üç öneri verir. Sonuçlar CV, ilan ve model başına önbelleğe alınır. |
| Profil aktarımı | Profilini CV'nden taslak olarak çıkarır. Sadece boş alanlar doldurulur; Kaydet'e basana kadar hiçbir şey kaydedilmez. |
| Form cevapları | Başvuru formundaki açık soruları, her seferinde bir soru olmak üzere, sorunun dilinde ya da profilinde seçtiğin dilde cevaplar. |

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/04-match.svg" />
  <img src="docs/readme/hireperch/tr/04-match.svg" alt="Kestrel Pay'deki Backend Engineer (Java) pozisyonu için örnek CV eşleştirmesi: 100 üzerinden 70, eşleşen beceriler ve CV'de olmayan Kafka." width="100%" />
</picture>

Yukarıdaki skor ve beceriler bir örnek; gerçek sonuçlar CV'ne, ilana ve modele göre değişir.

Sağlayıcıyı `.env` dosyasında seç:

```bash
HIREPERCH_AI_PROVIDER=ollama            # local: nothing leaves your machine
HIREPERCH_AI_MODEL=qwen2.5:3b           # optional, default llama3.1:8b

HIREPERCH_AI_PROVIDER=google-genai      # or a hosted model: postings, résumé text and answers are sent to it
GEMINI_API_KEY=...
HIREPERCH_AI_PROVIDER=openai
OPENAI_API_KEY=...
```

Yerel modellerde `qwen2.5:3b` (yaklaşık 2 GB) bir dizüstü bilgisayarın ekran kartında çalışır ve bir
form sorusunu birkaç saniyede cevaplar. Belleğin yetiyorsa `llama3.1:8b` (yaklaşık 5 GB) daha iyi
cevaplar yazar. Model hangisi olursa olsun, cevaplarını göndermeden önce oku.

Model çıktısına olduğu gibi güvenilmez. Skorlar sınırlanır, listeler temizlenir, seçenekli
soruların cevabı formdaki seçeneklerden biri olmak zorundadır. Kaynaklarının hiçbirinde geçmeyen bir
teknoloji ya da sayı içeren cevaplar işaretlenir veya silinir. Başvurduğun şirketi eski işyerin
gibi anlatan bir cevap yeniden istenir, yine olursa işaretlenir.

## Teknolojiler

<p>
  <img src="https://skillicons.dev/icons?i=java,spring,gradle,postgres,react,ts,vite,tailwind,docker,githubactions&perline=10" alt="Java, Spring, Gradle, PostgreSQL, React, TypeScript, Vite, Tailwind CSS, Docker, GitHub Actions">
</p>

| Katman | Teknoloji |
| --- | --- |
| Backend | Java 21, Spring Boot 4.1, Spring Security (JWT), Spring Data JPA, Flyway, PostgreSQL 16 |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, TanStack Query, react-i18next |
| Yapay zekâ | Ollama, Google Gemini ya da OpenAI ile Spring AI 2.1; CV metni için Apache PDFBox |
| Eklenti | Chrome Manifest V3, TypeScript, çalışma zamanı bağımlılığı yok |
| Testler | JUnit 5, Testcontainers, Vitest, Testing Library |
| Dağıtım | amd64 ve arm64 için Docker imajları, GitHub Actions, CodeQL |

```mermaid
flowchart LR
  ext["Tarayıcı eklentisi"] -->|"ilanı kaydet, formu doldur"| api
  web["Web uygulaması (React)"] --> api["API (Spring Boot)"]
  api --> db[("PostgreSQL")]
  api --> files[("CV PDF'leri")]
  api -.->|"isteğe bağlı"| ai["Ollama, Gemini ya da OpenAI"]
```

Ayrıntılar [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) dosyasında (İngilizce).

## Yerel geliştirme

Gereksinimler: JDK 21+, Node 24, Docker.

```bash
# 1. Database
docker compose -f docker-compose.dev.yml up -d

# 2. API on http://localhost:8080 (Swagger UI at /api/docs)
cd backend && ./gradlew bootRun

# 3. Web app on http://localhost:5173 (proxies /api to the backend)
cd frontend && npm ci && npm run dev
```

İşe yarar komutlar:

```bash
cd backend && ./gradlew build              # format check, all tests (needs Docker), coverage ≥ 70%
cd backend && ./gradlew test -PskipIT      # unit tests only, no Docker
cd backend && ./gradlew spotlessApply      # format Java code
cd frontend && npm run lint && npm run typecheck && npm test
cd extension && npm run lint && npm test
```

Katkı rehberi için [CONTRIBUTING.md](CONTRIBUTING.md) dosyasına bak (İngilizce); yeni bir iş sitesi
için ayrıştırıcı eklemeyi de anlatıyor.

## API

Tüm uç noktalar `/api/v1` altındadır. Hatalar [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457)
biçimindedir. OpenAPI belgesi `/api/v1/openapi`, Swagger UI ise `/api/docs` adresinde.

<details>
<summary>Uç noktalar</summary>

| Yöntem | Yol | Açıklama |
| --- | --- | --- |
| POST | `/auth/register` | Hesap oluşturur, token döner |
| POST | `/auth/login` | Erişim token'ı (15 dk) ve yenileme token'ı (14 gün) döner |
| POST | `/auth/refresh` | Yenileme token'ını yeniler |
| POST | `/auth/logout` | Yenileme token'ını iptal eder |
| GET | `/me` | Mevcut kullanıcı ve ayarları |
| PATCH | `/me/settings` | Ad, dil, hatırlatma ve yapay zekâ sağlayıcısı ayarları |
| GET | `/applications` | Başvuruları filtrele (`status`, `source`, `q`), sırala ve sayfala |
| GET | `/applications/board` | Sütun ve sıraya göre tüm başvurular |
| POST | `/applications` | Oluştur; şirket adına göre eşleştirilir ya da oluşturulur |
| GET | `/applications/{id}` | Tek bir başvuru |
| PATCH | `/applications/{id}` | Kısmi güncelleme |
| PATCH | `/applications/{id}/move` | Bir durum sütununa ve sıraya taşı (kanban sürükle-bırak) |
| DELETE | `/applications/{id}` | Zaman çizelgesiyle birlikte sil |
| GET | `/applications/{id}/events` | Zaman çizelgesi, en yeni önce |
| POST | `/applications/{id}/notes` | Zaman çizelgesine not ekle |
| GET | `/companies?q=` | Şirket adı otomatik tamamlama |
| GET | `/resumes` | Kullanım sayılarıyla CV'ler |
| POST | `/resumes` | PDF yükle (multipart `file`, en fazla 5 MB) |
| GET | `/resumes/{id}/file` | PDF'i indir |
| PATCH | `/resumes/{id}` | Yeniden adlandır ya da varsayılan yap |
| DELETE | `/resumes/{id}` | Sil (başvurular geçmişini korur) |
| GET | `/profile` | Otomatik doldurma profilin |
| PUT | `/profile` | Profili baştan yaz |
| POST | `/profile/import` | Yapay zekâ ile CV'den profil taslağı (kaydedilmez) |
| GET | `/answers` | Cevap bankan |
| POST | `/answers` | Cevap ekle (en fazla 30) |
| PUT | `/answers/{id}` | Cevabı düzenle |
| DELETE | `/answers/{id}` | Cevabı sil |
| POST | `/autofill/answers` | Bir formun açık sorularına, tek bir ilan için yazılmış cevaplar |
| GET | `/ai/status` | Yapay zekâ açık mı, hangi sağlayıcı ve model |
| POST | `/applications/{id}/match` | CV ve ilan eşleştirmesi (önbellekli) |
| GET | `/applications/{id}/match/latest` | Son sonuç ya da 204 |
| POST | `/extension/pairing-codes` | Eklentiyi bağlayan tek kullanımlık kod (10 dakika) |
| POST | `/extension/pair` | Eklentinin kullandığı uç: kodu token'larla değiştirir |
| POST | `/capture` | Eklentinin kullandığı uç: ilanı kaydeder, asla iki kez değil |
| GET | `/stats/overview?days=` | Gönderilen, dönüş oranı, mülakat, teklif, medyan yanıt süresi |
| GET | `/stats/sources?days=` | Kaynağa göre dönüş oranı |
| GET | `/stats/activity?weeks=` | Haftalık gönderilen başvuru sayısı |
| GET | `/reminders` | Zamanı gelen takipler |
| PATCH | `/reminders/{id}` | Tamamlandı ya da kapatıldı olarak işaretle |
| POST | `/reminders/{id}/snooze` | 1–30 gün ertele |

</details>

## Güvenlik notları

- Parolalar BCrypt (maliyet 12) ile özetlenir.
- Yenileme token'ları SHA-256 özeti olarak saklanır ve her kullanımda yenilenir. Eski bir yenileme token'ı tekrar kullanılırsa o kullanıcının tüm oturumları iptal edilir.
- Giriş yanıtları, bilinmeyen e-posta ile yanlış parola için birebir aynıdır.
- Eklenti bağlantı kodları SHA-256 özeti olarak saklanır, bir kez çalışır, 10 dakikada geçersiz olur, yeni kod eskisinin yerini alır ve adres başına hız sınırına tabidir.
- Her sorgu oturum açmış kullanıcıyla sınırlıdır. Başka bir kullanıcının başvuru kimliği, var olmayan bir kimlikle tamamen aynı davranır (404); entegrasyon testleri bunu her uç nokta için kontrol eder.
- Pano taşımaları kullanıcı başına bir PostgreSQL advisory kilidiyle çalışır; böylece iki sekmede aynı anda sürükleme kart sırasını bozamaz.
- Yüklenen dosyalar adına ya da bildirilen türüne göre değil, içeriğine (PDF imzası) göre kontrol edilir, 5 MB ile sınırlıdır ve üretilen adlarla saklanır.
- Giriş, kayıt, yapay zekâ eşleştirmesi ve form cevapları hız sınırına tabidir.
- Profilindeki ad, iletişim bilgileri, adres, doğum tarihi ve linkler hiçbir zaman bir yapay zekâ sağlayıcısına gönderilmez.

Bir güvenlik açığı mı buldun? [SECURITY.md](SECURITY.md) dosyasına bak.

## Lisans

[MIT](LICENSE)

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/readme/hireperch/tr/still/11-ticket.svg" />
  <img src="docs/readme/hireperch/tr/11-ticket.svg" alt="HirePerch: kendi sunucunda çalışır, yerel yapay zekâ isteğe bağlı, MIT lisanslı. Sonraki durak: teklif." width="100%" />
</picture>
