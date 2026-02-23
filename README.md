# 🕹️ Widget Arcade

**Widget Arcade** is a collection of interactive, lightweight games designed to live directly on your Android home screen. Built entirely in **Kotlin**, this project explores the power of Android Widgets (`RemoteViews`) to provide a seamless, "zero-friction" gaming experience.

---

## 🚀 Why Widget Arcade?

Most mobile games require you to open a heavy app, sit through loading screens, and watch ads. **Widget Arcade** changes that:

* **Instant Play:** Access your games directly from your home screen without opening an app.
* **Battery Optimized:** Features **0% CPU usage** when idle.
* **Event-Driven:** The app code only executes for milliseconds during a user interaction, then returns to a dormant state.
* **Privacy-Focused:** No ads, no tracking, and no internet permissions required.

---

## 🎮 Included Games

1.  **2048 Classic:** A fully functional port of the famous number-merging puzzle.
2.  **Mole Smash:** A fast-paced reaction game (formerly Whack-A-Mole).
3.  **Sliding Puzzle:** The classic 15-puzzle challenge with an automatic scrambling feature.
4.  **Tic-Tac-Toe:** A quick strategy game for short mental breaks.

---

## 🛠️ Technical Implementation

Building games as Android Widgets is fundamentally different from building standard apps. This project was a deep dive into **Kotlin** and **Android System Architecture**.

* **Logic over Framework:** Since widgets don't support traditional game engines, I wrote the game logic (grid merging, collision detection) in pure Kotlin.
* **RemoteViews & Broadcasts:** I implemented a custom communication bridge using `AppWidgetManager`.
* **The "Zero-Power" Goal:** To achieve **0% CPU usage** while idle, I avoided `Services` and `WorkManager`.
* **Custom Graphics:** I used lightweight XML shapes and vector drawables to keep the APK size small and the UI crisp.

---

## 📲 Installation

1.  Go to the **Releases** section of this repository.
2.  Download the **`WidgetArcade.apk`**.
3.  Install it on your Android device (allow "Install from Unknown Sources").
4.  Add the widgets to your home screen via your phone's Widget menu.
