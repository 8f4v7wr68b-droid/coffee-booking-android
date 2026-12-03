# Приложение «Бронь столика» (Android)

Гостевое приложение: сайт брони из booking-site/ внутри WebView. Кнопка «Хостес» скрыта.
Брони хранятся на телефоне (localStorage), сервера пока нет.

Сборка:
- Android Studio: File > Open эту папку, затем Build > Build APK(s).
- GitHub: залить папку в репозиторий, workflow «Build APK» соберёт app-debug.apk в Artifacts.
- Командная строка (нужен Android SDK): `gradle :app:assembleDebug`.
