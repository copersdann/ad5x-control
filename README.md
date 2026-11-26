# AD5X Control

![Kotlin](https://img.shields.io/badge/Kotlin-2.3-A97BFF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=android&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-34A853)
![Z-Mod](https://img.shields.io/badge/Z--Mod-1.7.6-2E7D32)
![License](https://img.shields.io/badge/license-MIT-blue)

**Нативный Android-пульт для Flashforge AD5X с Z-Mod.** Управление печатью, IFS-катушками,
файлами и камерой — без браузера. Фичи перенесены из Fluidd/Mainsail и популярных приложений
для 3D-принтеров, с глубокой интеграцией в Android.

> Native Android companion app for Flashforge AD5X + Z-Mod: print control, IFS spool mapping,
> files with thumbnails, live camera, bed-mesh heatmap, macros, history and Android system integration.

---

## Скриншоты

| Статус и быстрые действия | Файлы и превью |
|---|---|
| ![Дашборд](docs/images/ad5x-dash-scroll.png) | ![Файлы](docs/images/ad5x-files-v2.png) |

| Превью G-code | IFS: слоты |
|---|---|
| ![Превью](docs/images/ad5x-preview.png) | ![IFS](docs/images/ad5x-ifs-new.png) |

| IFS: цвет и материал | Инструменты: карта стола |
|---|---|
| ![Цвет](docs/images/ad5x-ifs-final.png) | ![Инструменты](docs/images/ad5x-tools.png) |

---

## Возможности

### Печать
- Статус из **ORCA_FF** (`POST :8898/detail`) и Moonraker (`:7125`) — ORCA_FF-печати не видны в `print_stats`.
- Прогресс, слой, температуры, расход филамента, **живой график температур** (Canvas, 60 семплов).
- Пауза / продолжить / отмена с подтверждениями; быстрые действия: LED, камера, чистка сопла, тарировка весов, Z-control, вентилятор.

### Камера
- MJPEG-поток `http://<host>:8080/?action=stream` в `WebView`; перезагрузка потока только при смене URL (защита от ANR).

### Файлы
- Список `gcodes`: поиск, фильтры (Все / G-code / 3MF), сортировка (дата / имя / размер), размер и дата.
- Мини-иконки типов и кнопка «глаз» → диалог с **thumbnail из Moonraker**, слайсером, слоями, временем.
- Загрузка через ORCA_FF с `materialMappings` (`T0 → слот`) или в Moonraker; подтверждение перед стартом.
- **Share-таргет**: поделиться `.gcode`/`.3mf` из другого приложения → сразу попасть в экран «Файлы».

### IFS / катушки
- [Подробное описание сервиса IFS](docs/IFS_SERVICE.md): 8 команд с назначением, порядком смены катушки и состояниями датчиков.
- 4 слота с цветом, типом и наличием филамента; подсветка активного слота T0.
- RGB-пикер со слайдерами, чипы материалов (PETG/PLA/ABS/TPU/CF/SILK), `CHANGE_ZCOLOR`.
- Заправка (`IN_ZCOLOR`), выгрузка (`UNLOAD_FILAMENT`), привязка T0 (`SET_EXTRUDER_SLOT`), `RESET_ZCOLOR`, тарировка весов.
- Весы ESP32 HX711 (`/weight`) и Spoolman (`/api/v1/spool`) — настраиваемые base URL.

### Инструменты (порт из Fluidd/Mainsail)
- Тепловая карта стола 5×5 из `bed_mesh` (heatmap на Canvas).
- Панель макросов (112 на AD5X) с поиском и подтверждением опасных.
- История печати (30 задач): статус, время, филамент.
- Температурные пресеты; панель движения: Home X/Y/Z, jog 0.1/1/10 мм, выдача/втягивание, `M84` (блокируется во время печати).
- Системная информация: CPU, память, uptime, Klipper state, WebSocket-соединения.
- **Update manager**: версии компонентов, проверка и обновление через Moonraker.
- G-code консоль с быстрыми командами, историей (повтор/очистка) и безопасным `FIRMWARE_RESTART`.
- История печати: кнопка «Повторить печать» с биометрическим подтверждением.
- Управление профилями `bed_mesh` (загрузить/сохранить/удалить).
- Диалог параметров для макросов (`PID_TUNE_*`, `AUTO_FULL_BED_LEVEL`, `BED_LEVEL_SCREWS_TUNE`).
- Spoolman: запись остатка филамента по ID спулы; журнал команд с цветной подсветкой G/M/SET_.
- **Биометрия / device credential** на опасные действия (отмена печати, `M84`, `FIRMWARE_RESTART`, обновления, сброс цветов); при отсутствии биометрии — обычный диалог подтверждения.

> На этой прошивке Moonraker компоненты `job_queue`, `timelapse`, `power_devices` и файлы input shaper
> возвращают 404 — в приложении они показаны как недоступные, а не эмулируются.

### Android-интеграция
- **Real-time статус** через Moonraker WebSocket (`notify_status_update`) с exponential backoff; HTTP-опрос ORCA_FF остаётся fallback. Индикатор `WS`/`HTTP` на дашборде.
- **CI**: `.github/workflows/android.yml` — тесты и сборка APK на push, артефакт APK + отчёт тестов.
- Адаптивный UI: NavigationBar на телефоне, NavigationRail на планшете.
- Темы system/light/dark + **динамические цвета Android 12+** (Monet).
- App shortcuts (Статус / IFS / Файлы / Инструменты), Quick Settings tile, BootReceiver,
  **расширенное уведомление в шторке**: кастомный RemoteViews (статус, файл, прогресс, слой, температуры, ETA),
  стандартный `setProgress`, MediaSession с компактными кнопками, отдельный канал для событий (завершение/ошибка),
  обновление из WebSocket в foreground service, runtime-разрешение POST_NOTIFICATIONS,
  **виджет статуса на домашний экран** (статус, файл, прогресс, температуры — обновляется при опросе),
  боковое меню со всеми 8 экранами и быстрыми переключателями (опрос/мониторинг/тема),
  PiP-камера, динамические шорткаты для последних печатей, Kiosk/Lock-Task переключатель,
  настройки: имя принтера, слот по умолчанию, автообновление, биометрия, удержание экрана, внутренние макросы.
- DataStore Preferences, foreground service, OkHttp, ручной DI.

---

## Архитектура

```mermaid
flowchart LR
  UI[ui: Compose screens] --> VM[ui/main: MainViewModel]
  VM --> UC[domain: use cases]
  UC --> REPO[data: PrinterRepository]
  REPO --> API[data: PrinterApi / OkHttp]
  API --> MR[(Moonraker :7125)]
  API --> ORCA[(ORCA_FF :8898)]
  API --> AUX[(ESP32 / Spoolman)]
  DI[di: AppContainer] --> VM
  CFG[data: DataStore] --> DI
```

Слои: `data` → `domain` → `ui`; `di/AppContainer` — единственный источник зависимостей.

---

## Тесты

Локальные unit-тесты (`app/src/test`) покрывают парсинг ORCA_FF/Moonraker, загрузку ORCA_FF
с `materialMappings`, метаданные файлов и обработку ошибок репозитория (включая подавление пустых ошибок).

```powershell
.\gradlew.bat testDebugUnitTest
```

## Сборка

Требуется Android SDK 35/36 и JDK 17+ (например, JBR из Android Studio).

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
cd <project-dir>
.\gradlew.bat assembleDebug
```

APK: `app\build\outputs\apk\debug\app-debug.apk`.

Установка:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.zmod.ad5x.control/.MainActivity
```

> ⚠️ AGP не собирает проекты на путях с не-ASCII символами. Используйте ASCII-путь, например `F:\android\AD5XControl`.

---

## Подключение

По умолчанию: хост `192.168.1.183`, Moonraker `7125`, ORCA_FF `8898`, камера `8080`,
serial/checkCode `zmod`. Всё меняется в экране **Настройки**.

Для ORCA_FF на принтере: `SAVE_ZMOD_DATA ORCA_FF=1`, затем макрос `REBOOT` (порт 8898 поднимается не сразу).

---

## Дорожная карта

- Очередь печати (job queue), таймлапсы, графики input shaper.
- Update manager и power devices из Moonraker.
- Биометрия на опасные действия, Wear OS-пульт.
- Умные катушки NFC/QR с авто-маппингом слотов.
- AI-страж печати по камере (TFLite).

---

## Лицензия

MIT — см. [LICENSE](LICENSE).
