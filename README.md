# ⚡ Instant News — Android App

Production-grade AI-powered news app built with Kotlin + XML, MVVM, Hilt, Room & Claude AI.

---

## 🚀 Setup (3 steps)

### 1. Get FREE API Keys

| Service | URL | Cost |
|---------|-----|------|
| NewsAPI | https://newsapi.org | Free (100 req/day dev) |
| Anthropic | https://console.anthropic.com | Pay-per-use (very cheap) |

### 2. Paste keys into `app/build.gradle`

```groovy
buildConfigField "String", "NEWS_API_KEY",      "\"YOUR_NEWSAPI_KEY\""
buildConfigField "String", "ANTHROPIC_API_KEY",  "\"YOUR_ANTHROPIC_KEY\""
```

### 3. Add Fonts (optional but recommended)

Download from https://fonts.google.com and place in `app/src/main/res/font/`:
- `dm_sans_regular.ttf`
- `dm_sans_medium.ttf`  
- `playfair_display_bold.ttf`

---

## 📱 Features

- 🔥 **Breaking News** — horizontal scroll hero cards
- 🧠 **AI Daily Brief** — Claude AI summarises today's headlines
- 📈 **Trending Now** — ranked by popularity
- ⭐ **Recommended For You** — personalised feed
- 📚 **Categories** — Tech, Business, Science, Health, Sports, Entertainment
- 🌍 **World News** — 16 countries
- 🔍 **Search** — full-text with sort filters + history
- 🧠 **AI Article Summary** — 3-bullet Claude AI summary per article
- 🔖 **Save / Offline** — Room DB, works without internet
- 🚩 **Report Fake News** — flag articles
- 📤 **Share** — native Android share sheet
- 🌐 **Read Full Article** — Chrome Custom Tabs
- 🔔 **Daily Notification** — WorkManager background AI brief
- ✨ **Onboarding** — 3-page ViewPager2

---

## 🏗️ Architecture

```
MVVM + Clean Architecture
├── data/
│   ├── api/        Retrofit (NewsAPI + Anthropic)
│   ├── db/         Room database
│   ├── model/      Data classes
│   └── repository/ Single source of truth
├── di/             Hilt dependency injection
├── ui/             Activities + Fragments
├── adapter/        RecyclerView adapters
├── viewmodel/      StateFlow ViewModels
└── worker/         WorkManager background tasks
```

---

## ⚠️ Note on gradle-wrapper.jar

The `gradle/wrapper/gradle-wrapper.jar` is a binary file that cannot be
generated here. When you open this project in Android Studio it will
automatically download it. If it doesn't, run:

```bash
gradle wrapper --gradle-version 8.0
```

or use **File → Project Structure → Gradle** in Android Studio to set it up.
