<p align="center"><img src="art/icon.png" width="128" alt="MaTcha logo"></p>
<h1 align="center">MaTcha</h1>
<p align="center">Патчи для TikTok и настройки Material 3 · Android</p>
<p align="center">
  <img src="art/home.png" width="30%" alt="Home screen in Russian">
  <img src="art/player.png" width="30%" alt="Player settings in Russian">
  <img src="art/appearance.png" width="30%" alt="Appearance settings in English">
</p>

> **Предварительная версия 0.2.0.** Нужны оба артефакта одной сборки — APK настроек MaTcha и пакет ReVanced из matcha-patches. Установка одного APK не меняет TikTok. Проверка на fixture не подтверждает совместимость с конкретным TikTok.

## Совместимость и обновления

Целевая версия TikTok для проверки — **48.3.3**. Проверка на устройстве пока не выполнена. Жёсткой привязки к этому номеру нет. Обычная установка нового APK TikTok может заменить пропатченную копию. В этом случае патч нужно применить к новому APK повторно. Настройки хранятся отдельно в MaTcha.

При запуске MaTcha и первом открытии пропатченного TikTok в новом процессе проверяется GitHub Releases проекта feath3red/matcha. Проверка выполняется в фоне. Учитываются опубликованные числовые теги, включая предварительные релизы формата v0.1.1. Для 0.2.0-dev выпуск v0.2.0 считается обновлением. Ответ повторно используется до двух минут в процессе MaTcha. GitHub видит IP при проверке. Сведения об аккаунте и версии TikTok не передаются.

Плашку можно закрыть до следующего запуска. Нет принудительной установки или блокировки запуска. Сетевые ошибки при автоматической проверке не показываются. Кнопка ручной проверки остаётся доступной.

## Как проверить

1. Скачайте APK и RVP из [Releases](https://github.com/feath3red/matcha/releases). Установите приложение настроек. Подпись отладочной сборки может отличаться от релизной. Сохраните экспорт настроек перед переустановкой.
2. Примените пакет к своей копии TikTok (см. ниже). Запустите его и вернитесь в MaTcha. Карточка показывает последний ответ патча и наличие метода ленты. Один ответ не подтверждает работу всех функций. Не удаляйте приложение с локальными черновиками без резервной копии.
3. В разделе «Регион» выберите страну и перезапустите TikTok. Для отмены выберите «Как в телефоне». Подмена ответов Android о SIM и сети действует только в пропатченном приложении. IP, физическая SIM и регион аккаунта не меняются.
4. В разделе «Лента» задайте предельный возраст ролика в днях. Ноль отключает ограничение. Фильтр работает с доступными рекомендациями. Он не может запросить отсутствующие на сервере видео. Если отфильтрована вся порция, сохраняется исходная подборка, чтобы не сломать прокрутку.
5. В разделе «Внешний вид» укажите адрес Worker только из доверенного источника. Пустое поле отключает значки после перезапуска. Нажмите «Управление значками» для входа. [Настройка сервера](server/README.md).

## Что подключено

| Функция | Условие |
| --- | --- |
| Регион | Android TelephonyManager, SubscriptionInfo, Locale и распознанные вызовы OkHttp |
| Лента | FeedItemList.getItems() и доступные методы модели. Возраст, лайки, просмотры, длительность, стоп-слова, реклама, эфиры, истории и фото |
| Значки | Стандартный вызов TextView.setText с отдельным @ником. Для кастомных компонентов и отображаемых имён без @ значка не будет |
| Волнистая шкала | Стандартный SeekBar.setProgress(int) с распознаваемым именем видеоэлемента, включённые Material 3 и волна |
| Напоминания, темы, экспорт и проверка обновлений | В приложении настроек |
| Оформление | По распознанным именам элементов. Форма и вращение аватаров, цвет выбранного лайка, фон нижней панели, скрытие вкладок и баннеров. На Android до 13 вместо сложной формы используется скругление |
| Плеер | Переход по завершении через распознанный вертикальный пейджер. Замена 2× в обработчиках долгого нажатия с PlaybackParams. Таймер работает при открытом TikTok |
| Субтитры | Для распознанных видимых титров и шкалы в миллисекундах пропуск на 4 секунды по слову. Границы полной интеграции не определяются |
| Приватность | Пять экспериментальных фильтров конкретных исходящих методов. Переключатель доступен только при совпадении имени и сигнатуры. Другие пути передачи сигналов остаются. Не полагайтесь на этот режим для анонимности |
| Огоньки | Локальное расписание, выбранные чаты и быстрый ответ Android при выполнении условий ниже |

### Автоответ для огоньков

1. Включите ежедневное напоминание, задайте время. Android может отложить сигнал.
2. Если согласны предоставить приложению системный доступ ко всем уведомлениям, откройте «Огоньки → Настроить доступ к уведомлениям». Доступ можно отозвать там же. Код выбирает только уведомления TikTok текущего профиля Android. Входящие тексты не записываются.
3. Оставьте в шторке новое личное сообщение и нажмите «Обновить список чатов». Для обнаружения нужны Android 9+, MessagingStyle, идентификатор разговора, отправитель и системная команда быстрого ответа. Групповые чаты, сводки и действия с требованием разблокировки на Android 12+ исключены. Если TikTok не предоставляет эти данные, автоответ недоступен.
4. Выберите нужных собеседников, проверьте текст и подтвердите ежедневную отправку. Не включайте отправку, если не уверены, какой это чат. В момент срабатывания уведомление должно оставаться доступным и быть младше суток. Один ответ в день на чат, одно уведомление не используется дважды. Без подходящего уведомления остаётся напоминание.
5. Журнал показывает последнюю попытку. Передача ответа в TikTok не гарантирует доставку и продление серии. Приложение не видит фактические огоньки и не знает, ответили ли вы вручную. Используется текст или эмодзи. Стикеры и отправка в неактивные чаты не поддерживаются.

Текст исходящего ответа, имена выбранных собеседников и результат последней попытки остаются на устройстве вне экспорта и резервной копии. Изменение времени, чатов, текста или импорт отключают автоответ. Удаление данных MaTcha очищает локальный журнал.

Загрузчик, сохранение удалённых сообщений и полная замена интерфейса TikTok в выпуск не входят. Сервис значков требует отдельного развёртывания.

## English

Experimental Android companion and ReVanced bundle. Install both from the same build. SIM overrides do not change IP or account region. Filtering, badges and video styling depend on runtime model and widget names. Privacy controls are conditional and do not guarantee anonymity. Optional daily replies require notification access and live compatible direct reply notifications. No production TikTok version is certified.

## Build

You need JDK 17 or newer and the Android SDK (platform 37).

```bash
./gradlew build
```

On Windows, a long folder path can break the build. Use a short path, or add `-Pmatcha.buildDir=C:/b`.

## Patches

| Module | What it does |
| --- | --- |
| [`config`](config) | Setting names, regions and filter rules, shared by the app and the patches |
| [`hooks`](hooks) | Code that the patches add to TikTok. It reads the settings from the MaTcha app |
| [`patches`](patches) | The ReVanced patches |
| [`fixture`](fixture) | A small stand-in app for testing the patches. Don't publish it |

`./gradlew :patches:bundle` writes the bundle to `patches/build/libs`. Apply it to your own TikTok APK with [ReVanced CLI](https://github.com/ReVanced/revanced-cli) 6:

```bash
java -jar revanced-cli.jar patch -b -p matcha-patches-0.2.0.rvp tiktok.apk
```

`-b` skips the signature check, because this bundle isn't signed. Install MaTcha before you open the patched TikTok.

The build downloads ReVanced CLI from its GitHub release, checks its SHA-256, and uses the patcher inside it.

## Server

See [Worker setup and limits](server/README.md). The directory is public. Never commit administrator emails or credentials.

## Notes

MaTcha is an independent project. It isn't affiliated with or endorsed by TikTok or ByteDance. Modifying TikTok breaks its terms of service and can put an account at risk.

Interface icons include shapes from Google's Material Icons (Apache 2.0). MaTcha is licensed under [GPL-3.0](LICENSE).
