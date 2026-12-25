# Ovozchi — O‘zbekcha Text-to-Speech (TTS) Android ilovasi

**Ovozchi** — o‘zbek tilidagi matnlarni tabiiy neyron ovozlarga (`uz-UZ-MadinaNeural` va `uz-UZ-SardorNeural`) aylantiruvchi zamonaviy Android ilova.

## Asosiy imkoniyatlar
- **O‘zbek tilidagi 2 ta neyron ovoz:** Madina (ayol) va Sardor (erkak)
- **Nutq tezligini sozlash:** `0.5x` dan `2.0x` gacha
- **Lotin va kirill alifbosini qo‘llab-quvvatlash**
- **Ichki audio pleyer:** tinglash, pauza, oldinga/orqaga surish
- **MP3 saqlash va ulashish:** `Yuklab olishlar/Ovozchi` papkasiga saqlash yoki Telegram/boshqa ilovalarga ulashish
- **Tarix:** oxirgi o‘qilgan matnlar telefonda saqlanadi
- **Moslashuvchan server manzili:** sozlamalar oynasidan backend URL’ni o‘zgartirish va ulanishni tekshirish

## Loyiha tuzilmasi
```text
ovozchi/
├── android/                 # Kotlin + Jetpack Compose Android ilovasi
├── backend/                 # Python FastAPI + edge-tts bepul serveri
├── .github/workflows/       # GitHub Actions — avtomatik APK yig‘ish
└── render.yaml              # Render.com uchun tayyor konfiguratsiya
```

## 1. Bepul backend serverni ishga tushirish (Render.com)
1. [render.com](https://render.com) saytiga GitHub akkauntingiz bilan kiring.
2. **New +** → **Blueprint** (yoki **Web Service**) ni tanlab, ushbu `ovozchi` repozitoriyasini ulang.
3. Render `render.yaml` faylini avtomatik o‘qiydi va bepul server yaratadi.
4. Tayyor bo‘lgan URL’ni (masalan, `https://ovozchi-tts-api.onrender.com`) nusxalab oling.

> Serverni lokal ishga tushirish uchun:
> ```bash
> cd backend
> pip install -r requirements.txt
> uvicorn app:app --host 0.0.0.0 --port 8000
> ```

## 2. Tayyor APK faylni yuklab olish (GitHub Actions)
1. GitHub repozitoriyasida **Actions** bo‘limiga kiring.
2. Oxirgi **Build Android APK** ishini oching.
3. Pastki qismdagi **Artifacts** bo‘limidan `Ovozchi-debug-apk` faylini yuklab oling.
4. Arxivni ochib, `app-debug.apk` faylini telefoningizga o‘rnating.

## 3. Ilovani serverga ulash
1. **Ovozchi** ilovasini oching.
2. Yuqori o‘ng burchakdagi **Sozlamalar (⚙️)** tugmasini bosing.
3. Render bergan server manzilini kiriting va **Ulanishni tekshirish** tugmasini bosing.
4. **Saqlash** tugmasini bosing — ilova foydalanishga tayyor!
