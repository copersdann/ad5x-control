# AD5X Control — нативный Android-клиент для Flashforge AD5X + Z-Mod

Рабочая копия (ASCII-путь обязателен для AGP): `F:\android\AD5XControl`
Package: `com.zmod.ad5x.control`. Kotlin 2.3 + Jetpack Compose (Material 3), minSdk 26, targetSdk 36.

> ⚠️ Проект в `F:\07_3D-печать\android\...` не собирается: AGP отклоняет кириллицу в пути.
> Истинный исходник — `F:\android\AD5XControl`.

## Архитектура (разделение логики)

```
data/    PrinterModels, PrinterApi (OkHttp), PrinterRepository, PreferencesStore (DataStore)
domain/  GetDashboard, ControlPrint, SendGcode, ManageFiles, ManageIfs, GetAuxiliaryData
di/      AppContainer (ручной DI, app-scoped), AD5XApp (Application)
ui/      AppScreen, screens/*, components/*, theme/*
ui/main/ MainViewModel — только StateFlow + intent-методы
service/ PrintMonitorService — foreground service + уведомления о завершении/ошибке
```

## Возможности

- **Адаптивный UI**: NavigationBar на телефоне, NavigationRail на планшете; dynamic-темы system/light/dark.
- **Статус**: ORCA_FF `:8898/detail` + Moonraker `:7125`; прогресс, слой, температуры, filament used; камера MJPEG `:8080`.
- **Управление**: пауза/продолжить/отмена, обновление; подтверждения для опасных действий.
- **Файлы**: список `gcodes`, загрузка через ORCA_FF с `materialMappings` (T0 → слот) или в Moonraker, запуск файла.
- **IFS (расширено)**: 4 слота с цветом и статусом, подсветка активного слота T0, заправка (`IN_ZCOLOR`),
  выгрузка (`UNLOAD_FILAMENT`), привязка T0 (`SET_EXTRUDER_SLOT`), цветовой пикер с RGB-слайдерами,
  чипы типа материала (PETG/PLA/ABS/TPU/CF/SILK), тарировка весов, сброс цветов с подтверждением,
  индикатор выполняемой операции.
- **Консоль**: произвольный G-code + быстрые команды + безопасный рестарт прошивки с диалогом.
- **Инструменты (фичи из Fluidd/Mainsail и приложений других принтеров)**: температурные пресеты
  (PETG/PLA/выкл), тепловая карта стола 5×5 из `bed_mesh`, панель макросов (112 штук) с поиском
  и подтверждением опасных, история печати (30 задач) со статусами/временем/филаментом,
  панель движения (Home X/Y/Z, jog 0.1/1/10 мм, выдача/втягивание, M84) с блокировкой на время печати,
  системная информация (CPU/память/uptime/Klipper state) в стиле Fluidd.
- **График температур** на главном экране (последние 60 опросов, Canvas без внешних библиотек).
- **Файлы**: мини-иконки типов, кнопка «глаз» → диалог с превью (thumbnail) из Moonraker, слайсер, слои, время.
- **Катушки**: опрос ESP32 HX711 (`/weight`) и Spoolman (`/api/v1/spool`).
- **Калибровки**: структурированный план, **без выполнения** — по решению пользователя.
- **Настройки**: IP/порты, интервал опроса, адреса интеграций, уведомления, фоновая служба мониторинга, тема.
- **Нативные практики**: DataStore, foreground service, runtime-разрешение POST_NOTIFICATIONS,
  network security (cleartext только для локальной сети), MATERIAL 3, snackbar, confirmation dialogs.

## Сборка и установка

```powershell
$env:JAVA_HOME='C:\Program Files\Android\Android Studio\jbr'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
cd F:\android\AD5XControl
.\gradlew.bat assembleDebug
& 'C:\Users\Admin\AppData\Local\Android\Sdk\platform-tools\adb.exe' -s <serial> install -r app\build\outputs\apk\debug\app-debug.apk
```

APK: `F:\android\AD5XControl\app\build\outputs\apk\debug\app-debug.apk`.

## Этапы

1. ✅ Фундамент, статус, камера, IFS, файлы, консоль.
2. ✅ Архитектура data → domain → ui, DataStore, Material 3, уведомления, интеграции.
3. ⏳ Проверка на устройстве/эмуляторе, полировка UI, тесты use cases.
4. ⏳ Push-уведомления с деталями job_id, быстрые действия из уведомления.
5. ⏳ Кнопки калибровок — только после явного решения пользователя.

## Git

Проект — отдельный локальный репозиторий (`git init`, ветка `master`, автор `copersdann`).
Первый коммит: `7153c94`. **Push в GitHub не выполняется** — зальём только после финальной версии.
`local.properties`, `build/`, `.gradle/` игнорируются.

## TODO

- Вкладка **«Файлы»**: готовы поиск, фильтры (Все/G-code/3MF), сортировка (дата/имя/размер),
  размер и дата файла, подтверждение перед стартом, обновление списка, индикатор загрузки.
  Дальше — предпросмотр G-code, детальный прогресс загрузки, пакетные операции.
- Кнопки калибровок добавить только после решения пользователя.
