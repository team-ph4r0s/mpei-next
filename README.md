<div align="center">

<img src=".github/media/logo.png" width="112" height="112" alt="Логотип МЭИ.Хаб" />

# МЭИ.Хаб · MPEI.Hub

**Версия 1.2.0** · Compose Multiplatform (Android и iOS)

Русский | [English](README.en.md)

[Возможности](#возможности) · [Приватность и безопасность](#приватность-и-безопасность) · [Стек технологий](#архитектура-и-стек-технологий) · [Сборка и тесты](#сборка-и-тестирование) · [Документация](docs/)

</div>

---

> [!NOTE]
> **МЭИ.Хаб** — независимое приложение с открытым исходным кодом для студентов и преподавателей НИУ «МЭИ», основанное на кодовой базе оригинального проекта **MpeiX** (автор — Антон Коломейцев, `@tonykolomeytsev`).

## Идентификаторы

| Параметр | Значение |
|---|---|
| Репозиторий | `team-ph4r0s/mpei-next` |
| Версия | `1.2.0` (код сборки `120`) |
| Android `applicationId` (release) | `ru.mpei.hub` |
| Android `applicationId` (debug / qa) | `ru.mpei.hub.dev` |
| iOS Bundle ID | `ru.mpei.hub` |
| Минимальные версии ОС | Android 8.0 (`minSdk 26`, `targetSdk 36`), iOS 15.0 |

---

## Скриншоты

<div align="center">
<table>
  <tr>
    <td align="center"><img src=".github/media/store/01-dashboard.png" width="240" alt="Главный экран дня" /></td>
    <td align="center"><img src=".github/media/store/02-schedule.png" width="240" alt="Расписание и детали пары" /></td>
    <td align="center"><img src=".github/media/store/03-auditoriums.png" width="240" alt="Свободные и занятые аудитории" /></td>
  </tr>
  <tr>
    <td align="center"><img src=".github/media/store/04-bars-login.png" width="240" alt="Безопасный вход в БАРС" /></td>
    <td align="center"><img src=".github/media/store/05-bars-marks.png" width="240" alt="Оценки КМ и прогноз балла" /></td>
    <td align="center"><img src=".github/media/store/06-bars-summary.png" width="240" alt="Средний балл и рейтинг" /></td>
  </tr>
  <tr>
    <td align="center"><img src=".github/media/store/07-bars-attendance.png" width="240" alt="Посещаемость и QR-отметка" /></td>
    <td align="center"><img src=".github/media/store/08-map.png" width="240" alt="Карта кампуса Лефортово" /></td>
    <td align="center"><img src=".github/media/store/09-oled-staff.png" width="240" alt="OLED, кабинет ППС и RU / EN" /></td>
  </tr>
</table>
</div>

---

## Возможности

### Интерфейс и оформление
* Единый UI на **Compose Multiplatform** для Android и iOS.
* Три темы оформления: светлая (**Light**), мягкая тёмная (**Soft Dark**) и **OLED True Black**.
* Полная локализация RU/EN всех общих экранов (`res_strings_cmp`, 15 пар XML) с переключением в настройках, автоматической проверкой паритета ключей (`CmpLocalizationParityTest`) и 0 кириллицы в EN.
* Табличные цифры (`tnum`) для времени, дат, номеров групп и оценок; соответствие контрастности WCAG 2.1 AA.
* Виджет рабочего стола Android (Jetpack Glance), адаптивная вёрстка для планшетов и складных устройств.

### Расписание (`ts.mpei.ru` v2)
* Прямая работа с официальным API `https://ts.mpei.ru/api/` без промежуточных серверов.
* 7-дневный просмотр, включая воскресенье; переключение режимов «День / Неделя».
* Режим преподавателя: нагрузка, ссылки на онлайн-занятия, соавторы/лекторы (co-lecturers) и переход к расписанию групп.
* Предпросмотр стороннего расписания без перезаписи основного (non-destructive preview).
* Свободные и занятые аудитории: переключатель «Свободные / Занятые / Все», карточка занятой аудитории (предмет, тип занятия, преподаватель, группа/поток, время освобождения), цепочка смежных пар, умный поиск по аудитории, предмету, фамилии преподавателя и группе; просмотр расписания выбранной аудитории и прямые переходы из карточки пары.
* Живой таймер до конца или начала пары (`tnum`), переходы к расписанию преподавателя и заметкам по предмету из карточки пары.
* Копирование почты преподавателя в 1 тап в карточке пары (`ts.mpei.ru`), графиках ППС и справочнике со Snackbar и сменой иконки (`Copy -> Check`).
* Экспорт расписания в формат `.ics` (RFC 5545) через системное меню «Поделиться» (Share Sheet).
* Локальное кэширование, фоновые проверки изменений (WorkManager на Android, `BGTaskScheduler` на iOS), защита Glance-виджета и уведомлений от циклов обновления и удаление ПДн из логов.

### Заметки
* Многозаметочная система с привязкой к учебным занятиям, синхронизация с главным экраном и карточками пар.
* Закрепление заметок (`isPinned`) и интерактивные чек-листы с прогрессом `done/total` (`tnum`).
* Автоматическая миграция данных из существующей базы Room (`mpeix.db`).

### Офлайн-карта кампуса
* Собственный Compose Multiplatform компонент отрисовки растровых тайлов (OpenStreetMap, Esri) в модулях `:ui_map` и `:feature_map_shared` без `osmdroid` и платных API-ключей.
* Дисковый LRU-кэш объёмом **80 МБ**, параллельная загрузка тайлов (до 8 одновременно), ускоренный повтор (5 с), предзагрузка 1-тайлового буфера и родительского зума (`TileLoader.prefetch`) и прогрев кампуса Лефортово при открытии карты.
* Кластеризация маркеров и выноски (callouts), адаптированные под темы Soft Dark и OLED True Black.
* Кнопка «Свободные аудитории корпуса» на карте с fallback по `buildingOid`.
* Опциональное определение местоположения по GPS (только по запросу пользователя) и передача координат во внешние навигаторы.

### Экосистема БАРС МЭИ
* Нативный **ЛКС**: свёрнутый рейтинг на вкладке «Оценки», взвешенный по ЗЕ средний балл, калькулятор целевой оценки по КМ, фильтры, поиск и пересдачи.
* Аналитика посещаемости, пропорциональные вкладки (`Посещаемость` без обрезки), переходы к расписанию преподавателя и заметкам по предмету, метка времени офлайн-снимка.
* Авторизация с двухфакторной аутентификацией (2FA) и иконкой ключа на поле пароля.
* Переключение ролей и рабочее пространство для кабинетов `ЛКП`, `ЛКГ`, `ЛКПод`, `ЛК ГЭК`.
* Изолированный WebView для `https://bars.mpei.ru` со встроенной мобильной клавиатурой ввода оценок.
* Публичный справочник сотрудников и расписание консультаций с копированием почты преподавателя в 1 тап.
* Нативная отметка посещаемости по QR-коду: сканер и генератор QR-кодов на чистом Kotlin (ISO/IEC 18004).

---

## Приватность и безопасность

Проект ориентирован на соответствие требованиям 152-ФЗ и не использует собственные серверы для хранения пользовательских данных:

* **Zero Trackers, Zero GMS/Firebase:** отсутствуют аналитика, телеметрия, отчёты о сбоях, рекламные SDK и зависимости от Google Play Services / Firebase.
* **Защита сессии БАРС:** cookies авторизованной сессии хранятся локально в **Android Keystore (AES-256-GCM)** на Android и в **iOS Keychain** на iOS.
* **iOS Privacy Manifest:** декларация `iosApp/iosApp/PrivacyInfo.xcprivacy` включена в бандл iOS-приложения.
* **Строгие HTTPS allowlists:** незашифрованный HTTP-трафик на Android отключён (`usesCleartextTraffic="false"`), запросы ограничены разрешёнными доменами (`ts.mpei.ru`, `bars.mpei.ru`, тайлы OpenStreetMap/Esri, статическая конфигурация на `raw.githubusercontent.com`).
* **Минимальные разрешения:** камера (сканирование QR) и геолокация (карта кампуса) запрашиваются только по прямому действию пользователя.

Подробное описание политики обработки данных приведено в [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md).

---

## Архитектура и стек технологий

| Слой | Стек |
|---|---|
| Язык и сборка | Kotlin `2.2.21`, JDK `17`, AGP `8.12.3`, Gradle Composite Builds (`build-logic`) |
| UI | Compose Multiplatform `1.9.3`, Compose BOM `2025.08.00` (Android), Material 3, `MpeixTheme` |
| Архитектура | Модульная Clean Architecture, MVI/TEA (Elmslie `3.0.0`, `:lib_elm`, `:lib_elm_ui`) |
| Сеть и парсинг | Ktor Client `3.3.3`, OkHttp `5.1.0`, Ksoup `0.2.5`, `kotlinx.serialization` `1.9.0`, `kotlinx.datetime` `0.7.1` |
| Хранение данных | Room `2.8.1` (KSP `2.2.21-2.0.5`), AndroidX DataStore `1.1.7`, Android Keystore / iOS Keychain |
| DI и фон | Koin `4.1.1`, AndroidX WorkManager `2.9.0`, Jetpack Glance `1.1.1`, `BGTaskScheduler` (iOS) |
| Карта | Compose Multiplatform tile renderer (`:ui_map`, `:feature_map_shared`), LRU-кэш 80 МБ |
| Качество и тесты | `kotlin.test`, Kotest `5.6.1`, JUnit Platform, Robolectric, Detekt `1.23.8` |

Подробнее об архитектуре модулей — в [ARCHITECTURE.md](ARCHITECTURE.md), об истории и плане KMP-миграции — в [docs/COMPOSE_MULTIPLATFORM_MIGRATION.md](docs/COMPOSE_MULTIPLATFORM_MIGRATION.md).

---

## Сборка и тестирование

### Требования
* **JDK 17** (рекомендуется Eclipse Adoptium Temurin 17).
* **Android SDK** (`compileSdk 36`, `buildToolsVersion 35.0.0`, `minSdk 26`).
* Для iOS: macOS с **Xcode** и **[XcodeGen](https://github.com/yonaskolb/XcodeGen)**.

### Android и общие KMP-модули (Gradle)

```bash
# Клонирование
git clone https://github.com/team-ph4r0s/mpei-next.git
cd mpei-next

# Сборка debug APK (ru.mpei.hub.dev)
./gradlew :app:assembleDebug

# Сборка release APK и AAB (ru.mpei.hub)
./gradlew :app:assembleRelease :app:bundleRelease --no-configuration-cache

# JVM-тесты клиента и парсера БАРС
./gradlew :lib_bars_parser:jvmTest :lib_bars_client:jvmTest :feature_bars_shared:jvmTest

# JVM-тесты общих KMP-модулей
./gradlew :ext_kotlin:jvmTest :ext_koin:jvmTest :lib_coroutines:jvmTest :lib_elm:jvmTest \
  :ext_datetime:jvmTest :lib_settings:jvmTest :lib_http:jvmTest :lib_mpei_api:jvmTest \
  :lib_navigator:jvmTest :lib_navigator_compose:compileKotlinJvm :lib_elm_ui:jvmTest \
  :feature_schedule_shared:jvmTest :feature_notes_shared:jvmTest :feature_map_shared:jvmTest

# Юнит-тесты Android-модулей
./gradlew testDebugUnitTest --continue

# Статический анализ Detekt
./gradlew detektCheck
```

**Подпись релизов:** ключи подписи не хранятся в репозитории. Для локальной подписанной сборки задайте переменные окружения или свойства в `~/.gradle/gradle.properties`: `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. Процесс выпуска описан в [docs/RELEASE.md](docs/RELEASE.md).

**Windows и пути с кириллицей:** если проект лежит в каталоге с пробелами или кириллицей, рекомендуется создать NTFS junction на короткий ASCII-путь (`mklink /J C:\mpei-next "C:\Users\<User>\Documents\...\mpei-next"`) и открывать проект из `C:\mpei-next`.

### iOS (XcodeGen)

Файл проекта `.xcodeproj` не хранится в git и генерируется из `iosApp/project.yml`:

```bash
cd iosApp
xcodegen generate
open iosApp.xcodeproj
```

Сборка фазы pre-build в Xcode автоматически вызывает `./gradlew :shared:embedAndSignAppleFrameworkForXcode` и линкует статический фреймворк `Shared`. Неподписанная сборка из терминала (как в CI `.github/workflows/ios.yaml`):

```bash
cd iosApp
xcodebuild \
  -project iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Release \
  -sdk iphoneos \
  -destination 'generic/platform=iOS' \
  -derivedDataPath build \
  CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGNING_IDENTITY="" \
  build
```

Инструкция по установке `.ipa` без Apple Developer Account: [docs/IOS.md](docs/IOS.md).

---

## Структура репозитория

```text
mpei-next/
├── build-logic/             # Gradle Convention Plugins
├── gradle/                  # Version Catalogs (libs.versions.toml, mpeix.versions.toml)
├── docs/                    # Документация (RELEASE, IOS, PRIVACY_POLICY, CMP migration)
├── iosApp/                  # Оболочка iOS (XcodeGen project.yml, PrivacyInfo.xcprivacy, Swift)
├── statics/                 # Статические маркеры карты и удалённая конфигурация
└── modules/
    ├── app/                 # Android-точка входа (ru.mpei.hub), навигация, SplashScreen
    ├── shared/              # Общий KMP-зонтичный модуль (экспорт framework Shared для iOS)
    ├── feature/             # Фичи: schedule, bars, map, notes, dashboard, search, onboarding, app/settings, app/update
    ├── ui/                  # Тема, иконки, UI Kit, Compose-компонент карты (ui_map)
    ├── lib/                 # Сеть, API МЭИ, парсер/клиент БАРС, Room DB, ELM/MVI, навигация
    ├── ext/                 # Расширения Kotlin, Koin, datetime, json, preferences
    └── res/                 # Ресурсы строк, изображений и иконок (в т.ч. strings_cmp)
```

---

## Авторы и атрибуция

* **Расул Рустамов** ([@ghostoftheeleven](https://github.com/ghostoftheeleven)) — архитектура и разработка МЭИ.Хаб
* **Team Ph4r0s** ([team-ph4r0s](https://github.com/team-ph4r0s)) — организация разработки проекта
* **Johnny Wickky** ([@Johnny-Wickky](https://github.com/Johnny-Wickky)) — соавтор, информационная безопасность
* **Антон Коломейцев** ([@tonykolomeytsev](https://github.com/tonykolomeytsev)) — автор оригинального приложения **MpeiX**

---

## Участие в разработке

1. Сделайте fork репозитория и создайте ветку (`git checkout -b feat/short-description`).
2. Придерживайтесь Conventional Commits (`feat:`, `fix:`, `refactor:`, `docs:`, `test:`).
3. Откройте Pull Request в ветку `main`.

## Лицензия

Проект распространяется под лицензией [MIT](LICENSE).

*Дисклеймер: МЭИ.Хаб является независимым студенческим проектом и не является официальным приложением ректората НИУ «МЭИ». Товарные знаки и названия принадлежат их законным правообладателям.*
