# Приложения кофейни (Android)

Два приложения в одном проекте:

- `app/` — «Бронь столика», для гостей: сайт брони внутри WebView, кнопка «Хостес» скрыта.
- `hostess/` — «Хостес», для сотрудников: панель броней с 3D-залом (по умолчанию), схемой сверху и графиком.
  Можно создавать брони по столам, сажать гостей без брони, менять статусы, закрывать столы.
  three.js встроен в страницу, интернет не нужен. Экран не гаснет, пока приложение открыто.

Сейчас сервера нет: брони каждого приложения хранятся только на своём телефоне (localStorage).
Хостес не видит брони, которые гости сделали в гостевом приложении.

Страница хостес собирается из сайта:
`python3 tools/build_hostess.py app/src/main/assets/index.html three.min.js OrbitControls.js hostess/src/main/assets/index.html`
(three@0.147.0: `build/three.min.js` и `examples/js/controls/OrbitControls.js`).

Сборка: workflow «Build APK» собирает оба APK и кладёт их в ветку `apk`
(`coffee-booking.apk` и `coffee-hostess.apk`). Локально: `gradle :app:assembleDebug :hostess:assembleDebug`.
