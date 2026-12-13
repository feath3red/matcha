<p align="center"><img src="art/icon.png" width="128" alt="MaTcha logo"></p>
<h1 align="center">MaTcha</h1>
<p align="center">Настройки для будущего мода TikTok · Settings for an upcoming TikTok mod</p>
<p align="center">
  <img src="art/home.png" width="30%" alt="Home screen in Russian">
  <img src="art/player.png" width="30%" alt="Player settings in Russian">
  <img src="art/appearance.png" width="30%" alt="Appearance settings in English">
</p>

> **Ранняя версия.** К TikTok подключён только регион, и только через патч ReVanced. Патч проверен на тестовом приложении, но ещё не на самом TikTok. Фильтры, режим призрака, плеер и внешний вид пока просто сохраняются.
>
> **Early preview.** Only the region is connected to TikTok, and only through a ReVanced patch. The patch has been tested on a stand-in app, not on TikTok itself. The feed filters, ghost mode, player and appearance options are only saved for now.

## Русский

**Что работает сейчас**
- Выбор страны, оператора и языка для TikTok с патчем MaTcha
- Настройки ленты, плеера, внешнего вида и режима призрака с сохранением на телефоне
- Чистый Material 3: светлая и тёмная темы, свой цвет, Material You
- Пример нижней панели TikTok в стиле Fluent
- Ежедневное напоминание об огоньках (сообщения вы отправляете сами)
- Экспорт и импорт настроек
- Проверка обновлений через GitHub
- Русский и английский языки

**Что дальше:** патчи для остальных настроек. Вы применяете их к своей копии TikTok. Готовый изменённый APK TikTok мы не публикуем.

**Установка:** скачайте APK со страницы [Releases](https://github.com/feath3red/matcha/releases). Нужен Android 8.0 или новее.

## English

**What works now**
- Country, mobile network and language for a TikTok with the MaTcha patch
- Feed, player, appearance and ghost mode settings, saved on your phone
- Plain Material 3: light and dark themes, custom accent colour and Material You
- A preview of TikTok's bottom bar in Fluent style
- A daily streak reminder (you send the messages yourself)
- Settings export and import
- Update checks through GitHub
- Russian and English

**What's next:** patches for the other settings. You apply them to your own copy of TikTok. This project doesn't publish a modified TikTok APK.

**Install:** download the APK from [Releases](https://github.com/feath3red/matcha/releases). You need Android 8.0 or newer.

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
java -jar revanced-cli.jar patch -b -p matcha-patches-0.1.0.rvp tiktok.apk
```

`-b` skips the signature check, because this bundle isn't signed. Install MaTcha before you open the patched TikTok.

The build downloads ReVanced CLI from its GitHub release, checks its SHA-256, and uses the patcher inside it.

| Setting | State |
| --- | --- |
| Region and language | Patch works on the stand-in app. Not tested on TikTok |
| Feed filters, ad reads in subtitles, ghost mode, deleted messages | Logic written and tested. No patch connects it to TikTok |
| Clean downloads, seek bar, motion blur, like colour, avatars | Not started inside TikTok |

The missing patches need a specific TikTok version to work from, because TikTok's own code is obfuscated.

The region patch changes what Android tells TikTok. It doesn't change your account region or IP address, which TikTok can also use.

## Server

[`server/`](server) is a Cloudflare Worker for badges, announcements and the shared ad keyword list. It isn't deployed, and the app doesn't use it yet.

```bash
cd server
npm test
npx wrangler deploy
npx wrangler secret put ADMIN_TOKEN
```

`ADMIN_TOKEN` must be a random secret of at least 32 characters. Never commit it or put it in the app.

## Notes

MaTcha is an independent project. It isn't affiliated with or endorsed by TikTok or ByteDance. Modifying TikTok breaks its terms of service and can put an account at risk.

Interface icons include shapes from Google's Material Icons (Apache 2.0). MaTcha is licensed under [GPL-3.0](LICENSE).
