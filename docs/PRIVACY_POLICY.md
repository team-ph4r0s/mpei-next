# Политика конфиденциальности «МЭИ.Хаб»

Дата обновления: 25 декабря 2026 года  
Приложение: «МЭИ.Хаб» (`ru.mpei.hub`, Android и iOS)  
Репозиторий: [github.com/team-ph4r0s/mpei-next](https://github.com/team-ph4r0s/mpei-next)

«МЭИ.Хаб» — неофициальное клиентское приложение с открытым исходным кодом для студентов НИУ «МЭИ». У проекта нет собственных серверов, баз данных пользователей, рекламных сетей и систем аналитики. Все данные, с которыми работает приложение, либо хранятся локально на вашем устройстве, либо передаются напрямую между устройством и указанными ниже сервисами.

## 1. Отсутствие аналитики и рекламы

В приложении отсутствуют:

- сторонние системы аналитики и телеметрии;
- отчёты о сбоях, отправляемые на внешние серверы (в том числе Firebase и Crashlytics);
- рекламные SDK, трекеры и идентификаторы рекламы (разрешения `ACCESS_ADSERVICES_AD_ID` и `ACCESS_ADSERVICES_ATTRIBUTION` явно удалены из манифеста Android);
- профилирование пользователей и передача данных третьим лицам для маркетинга.

## 2. Соответствие требованиям 152-ФЗ

Разработчики «МЭИ.Хаб» не собирают, не получают, не хранят и не обрабатывают персональные данные пользователей на собственных серверах (таких серверов не существует). В понимании Федерального закона от 27.07.2006 № 152-ФЗ «О персональных данных» разработчики приложения не выступают оператором баз данных с вашими персональными данными:

- учётные данные от портала БАРС (логин, пароль, код двухфакторной аутентификации) не сохраняются на устройстве и не передаются никуда, кроме официального сервера `https://bars.mpei.ru` по защищённому соединению HTTPS/TLS;
- незашифрованный HTTP-трафик на Android отключён (`usesCleartextTraffic="false"`);
- cookies авторизованной сессии БАРС хранятся исключительно на устройстве в защищённом системном хранилище:
  - на Android — зашифрованы с помощью AES-256-GCM, ключ шифрования создаётся и хранится в Android Keystore и не покидает его;
  - на iOS — хранятся в системном iOS Keychain;
- системное резервное копирование данных приложения на Android отключено (`allowBackup="false"`), чтобы кэш и служебные данные не выгружались в облачные копии;
- расписание, заметки к парам, избранные группы/преподаватели, настройки оформления и уведомлений хранятся только локально на вашем устройстве.

При работе с официальными сервисами НИУ «МЭИ» (`ts.mpei.ru`, `bars.mpei.ru`) обработку данных на стороне серверов университета регулируют правила и политики самого НИУ «МЭИ».

## 3. Прямые сетевые запросы

Приложение обращается напрямую только к следующим узлам:

- **`https://ts.mpei.ru/api/`** — официальное API расписания НИУ «МЭИ» для поиска групп, преподавателей, аудиторий и загрузки расписания.
- **`https://bars.mpei.ru`** — официальный портал БАРС НИУ «МЭИ» (только если вы сами входите в учётную запись): авторизация, подтверждение кода 2FA, выбор студента, загрузка оценок, посещаемости и завершение сессии.
- **`https://tile.openstreetmap.org/`** и **`https://server.arcgisonline.com/ArcGIS/rest/services/`** — загрузка картографических тайлов OpenStreetMap (схема) и Esri (спутник с подписями) для карты кампуса. Для тайлов используется отдельный HTTP-клиент без cookies, учётных данных и идентификаторов устройства или пользователя; передаётся только стандартный заголовок `User-Agent` с названием и версией приложения согласно правилам использования тайлов OpenStreetMap.
- **`https://raw.githubusercontent.com/team-ph4r0s/mpei-next/`** — загрузка статических меток кампуса и конфигурации приложения без передачи персональных данных.
- **`https://api.github.com/`** — только на Android при открытии экрана со списком участников исходного проекта (`tonykolomeytsev/mpeiapp`), для получения публичных данных GitHub.

При запросах к API расписания, GitHub и статической конфигурации передаются только технические заголовки: `User-Agent`, тип ОС и текущая локаль интерфейса. Идентификаторы устройства и пользователя не формируются и не отправляются.

## 4. Разрешения устройства

Приложение запрашивает только минимально необходимые разрешения (например, доступ к сети, проверка наличия соединения, вибрация и показ уведомлений по вашему выбору). Приложение не запрашивает доступ к геолокации, контактам, камере, микрофону или файловому хранилищу устройства.

## 5. Локальные уведомления

Уведомления о парах и изменениях в посещаемости формируются локально на устройстве без использования push-серверов разработчиков. Проверка посещаемости (если вы вошли в БАРС и включили соответствующие уведомления) выполняется устройством напрямую через `https://bars.mpei.ru`.

## 6. Удаление данных

- **Выход из БАРС:** приложение отправляет запрос на завершение сессии на `bars.mpei.ru` и удаляет зашифрованные cookies сеанса (Android Keystore / iOS Keychain). На Android при выходе также немедленно очищаются локальные данные профилей, кэш оценок и снимки посещаемости, а фоновая проверка посещаемости останавливается.
- **Истечение сессии БАРС:** сохранённые на Android зашифрованные cookies сеанса, кэшированные профили, кэш оценок и снимки посещаемости удаляются при сбросе истёкшей сессии.
- **Полное удаление:** очистка данных приложения в настройках системы или удаление приложения полностью удаляет всю оставшуюся локальную информацию (кэш расписания, заметки, избранное, настройки).

## 7. Внешние ссылки

При переходе по ссылкам внутри приложения (например, на репозиторий GitHub или на настоящую политику) открывается внешний браузер. Сайты третьих сторон обрабатывают данные по собственным политикам конфиденциальности.

## 8. Изменения политики

Актуальная версия документа всегда публикуется в репозитории по пути `docs/PRIVACY_POLICY.md`. При изменении состава сетевых запросов или способов хранения данных документ обновляется одновременно с соответствующей версией приложения.

## 9. Контакты

По вопросам конфиденциальности, безопасности и обработки данных обращайтесь через GitHub Issues:  
[https://github.com/team-ph4r0s/mpei-next/issues](https://github.com/team-ph4r0s/mpei-next/issues)

---

## English Summary

**MPEI.Hub** (`ru.mpei.hub`, [github.com/team-ph4r0s/mpei-next](https://github.com/team-ph4r0s/mpei-next)) is an unofficial open-source client for MPEI students.

- **No tracking or ads:** Zero third-party analytics, telemetry, crash-reporting services (no Firebase, no Crashlytics), or advertising SDKs. Android ad-ID permissions (`ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`) are explicitly removed.
- **No developer backend / 152-FZ:** Developers operate no backend servers and do not collect, store, or process personal data. Under Russian Federal Law No. 152-FZ, credentials (login, password, 2FA code) are sent strictly over HTTPS/TLS directly to `https://bars.mpei.ru` and are never stored by the app. Cleartext HTTP traffic and Android system auto-backup are disabled (`usesCleartextTraffic="false"`, `allowBackup="false"`).
- **Local encrypted storage:** BARS session cookies are stored locally in encrypted form using Android Keystore (AES-256-GCM) on Android and the iOS Keychain on iOS. Schedules, notes, favorites, and settings stay strictly on the device.
- **Direct network requests only:**
  - `https://ts.mpei.ru/api/` — official MPEI schedule API.
  - `https://bars.mpei.ru` — official MPEI BARS portal (only when signed in).
  - `https://tile.openstreetmap.org/` and `https://server.arcgisonline.com/ArcGIS/rest/services/` — map tiles fetched via a dedicated client with no cookies or user/device identifiers (only a standard `User-Agent` naming the app and version per OpenStreetMap tile policy).
  - `https://raw.githubusercontent.com/team-ph4r0s/mpei-next/` — static campus map markers and app configuration.
  - `https://api.github.com/` — Android contributors screen only (public GitHub data for `tonykolomeytsev/mpeiapp`).
- **Data deletion:** Signing out of BARS notifies `bars.mpei.ru` and wipes encrypted session cookies (and, on Android, cached profile data, marks, and attendance snapshots). Clearing app data or uninstalling removes all remaining local data.
- **Contact:** [https://github.com/team-ph4r0s/mpei-next/issues](https://github.com/team-ph4r0s/mpei-next/issues)
