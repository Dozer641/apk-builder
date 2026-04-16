# MAX Notify Forwarder

Версия 1 Android-приложения:
- читает push-уведомления через `NotificationListenerService`
- фильтрует их по ключевым словам
- загружает групповые чаты MAX через Bot API
- отправляет совпавшие уведомления в выбранные группы MAX
- хранит локальный журнал последних отправок

## Что нужно перед запуском
1. Создать и настроить бота MAX.
2. Получить токен бота.
3. Добавить бота в нужные групповые чаты MAX.
4. Открыть проект в Android Studio Hedgehog / Iguana / Ladybug или новее.
5. Дождаться Gradle Sync.
6. Собрать APK через `Build > Build APK(s)`.

## Что уже реализовано
- поле для ввода токена бота
- загрузка групп через `GET /chats`
- выбор одной или нескольких групп
- добавление и удаление ключевых слов
- отправка уведомлений в MAX через `POST /messages?chat_id=...`
- переключатель тихой отправки
- журнал последних 100 событий
- открытие системного экрана выдачи доступа к уведомлениям

## Ограничения версии 1
- нет отдельных правил "слово -> конкретная группа"
- нет фильтра по конкретным приложениям
- нет экспорта/импорта настроек
- нет защиты токена биометрией
- каналы MAX не включены: проект ориентирован на групповые чаты

## Где менять детали
- UI: `app/src/main/java/ru/lesh/maxnotify/MainActivity.kt`
- логика настроек: `app/src/main/java/ru/lesh/maxnotify/ui/MainViewModel.kt`
- работа с MAX API: `app/src/main/java/ru/lesh/maxnotify/data/MaxApiClient.kt`
- фильтрация и пересылка: `app/src/main/java/ru/lesh/maxnotify/data/NotificationForwarder.kt`
- listener уведомлений: `app/src/main/java/ru/lesh/maxnotify/service/PushNotificationListenerService.kt`

## Важная заметка
В этом контейнере не было полноценного Android SDK/Gradle wrapper, поэтому проект подготовлен как исходники для немедленной сборки в Android Studio. Если нужно, следующей итерацией можно сделать версию 2.


## Fast build on your computer

### Windows
1. Install Android Studio with Android SDK.
2. Open the project folder.
3. Run `build-apk.bat` for debug APK or `build-apk-release.bat` for release APK.
4. The script will:
   - check Java,
   - detect Android SDK,
   - create `local.properties`,
   - download Gradle automatically,
   - build the APK.

Output APK paths:
- Debug: `app\build\outputs\apk\debug\app-debug.apk`
- Release: `app\build\outputs\apk\release\app-release.apk`

### macOS / Linux
Run:

```bash
./build-apk.sh
```

Before that, install JDK 17+ and Android SDK, and make sure `ANDROID_SDK_ROOT` is set if needed.
