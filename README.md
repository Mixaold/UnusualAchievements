<p align="center">
  <img src="media/banner.png" alt="Unusual Achievements — fifty hidden achievements" width="100%">
</p>

**[v1.1.0 · Download by Minecraft version / Скачать под свою версию](VERSIONS.md)** · [Install](#install) · [Установка](#установка) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/unusualachivments)

<p align="center">
  <a href="https://github.com/Mixaold/UnusualAchievements/issues"><img src="media/btn-issues.png" alt="Report a bug" height="44"></a>
  <a href="https://app.lava.top/en/mixaold1337?tabId=donate"><img src="media/btn-donate.png" alt="Donate" height="44"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/loader-Fabric%20%7C%20Quilt%20%7C%20Forge%20%7C%20NeoForge-dbd0b4?style=flat-square" alt="Fabric, Quilt, Forge, NeoForge">
  <img src="https://img.shields.io/badge/side-client_%2B_server-16102f?style=flat-square" alt="Client and server">
  <img src="https://img.shields.io/badge/license-MIT-f2c14e?style=flat-square" alt="MIT">
</p>

<p align="center"><b>English</b> · <a href="#русский">Русский</a></p>

---

## About

50 hidden achievements. No list, no hints, no progress bars.

Nobody tells you what they are. You do something odd, the game counts it, and only then do you find
out what it was. Most of them you hit by accident.

No chat spam, no window across half the screen. Just a small gold marker by the hotbar that flips into
a red **!**.

## The card

Everything you unlock goes on a card. **J** opens yours. Aim at another player and press it again to
see theirs.

12 card backgrounds, each locked behind one achievement, so a card says something about who is holding
it. The locked ones are shown too, greyed out under a padlock.

Every unlock says how rare it is in your own game — *"once in 3418 mob kills"* — counted from your
vanilla stats.

## Install

[Pick your file](VERSIONS.md). Some challenges and card backgrounds change on older Minecraft versions.

- **Fabric** (1.16.5+): install [Fabric API](https://modrinth.com/mod/fabric-api). **Quilt** (1.18.2+): use the Fabric JAR and a compatible API version.
- **Forge** (including 1.12.2): use the Forge JAR. **NeoForge**: use the Forge JAR on 1.20.1 and the NeoForge JAR from 1.20.4.

> [!IMPORTANT]
> Install the same version on the server and on each player’s computer.

## Settings

`config/unusualachievements.json` (`overlayEnabled` turns the hotbar marker off). The key is rebindable
in Options → Controls, under **Unusual Achievements**.

<details>
<summary><b>For testing — contains spoilers</b></summary>

<br>

`/uadev` lists every achievement with its condition spelled out and force-unlocks entries for testing.
It requires operator permission, and it spoils the entire mod — open it only if you want to know.

</details>

## Build

Example: `./gradlew :26.4-fabric:dist` copies the release JAR to `dist/`. See [targets](settings.gradle.kts) and [version ranges](stonecutter.properties.toml). Forge 1.12.2 has its own [build](legacy-1.12.2/build.gradle).

The card backgrounds, the avatar frames and the mod icon are generated PNGs. Regenerate them through
`tools/gen_themes.py`, `tools/gen_frames.py` and `tools/gen_icon.py` (Python + Pillow) rather than
editing the files by hand.

## License

[MIT](LICENSE).

---

<p align="center"><a href="#about">English</a> · <b>Русский</b></p>

## Русский

### О моде

50 скрытых достижений. Ни списка, ни подсказок, ни полосок прогресса.

Никто не скажет, какие они. Ты делаешь что-то странное, игра это засчитывает, и только тогда ты
узнаёшь, что это было. Большинство ловятся случайно.

Никакого спама в чат и окон на пол-экрана. Просто маленький золотой значок у хотбара, который
переворачивается в красный **!**.

### Карточка

Всё открытое ложится на карточку. Своя — на **J**. Наведись на другого игрока и нажми ещё раз —
увидишь его.

12 фонов для карточки, каждый закрыт за одним достижением, так что по карточке видно, что за человек.
Закрытые тоже показаны — серые, под замком.

У каждого достижения написано, насколько оно редкое в твоей игре — *«один раз на 3418 убийств»*, по
обычной ванильной статистике.

### Установка

[Выбери файл для своей версии](VERSIONS.md). На старых версиях Minecraft некоторые задания и фоны карточки отличаются.

- **Fabric** (с 1.16.5): нужен [Fabric API](https://modrinth.com/mod/fabric-api). **Quilt** (с 1.18.2): файл Fabric и совместимая версия API.
- **Forge** (включая 1.12.2): файл Forge. **NeoForge**: на 1.20.1 берите файл Forge, с 1.20.4 — NeoForge.

> [!IMPORTANT]
> Поставьте одну и ту же версию мода на сервер и всем игрокам.

### Настройки

`config/unusualachievements.json` (`overlayEnabled` выключает значок у хотбара). Клавишу можно
переназначить в «Настройки → Управление», раздел **Необычные достижения**.

<details>
<summary><b>Для проверки — внутри спойлеры</b></summary>

<br>

`/uadev` показывает все достижения с расписанными условиями и выдаёт любое для проверки. Нужны права
оператора, и она раскрывает весь мод целиком — открывай, только если готов узнать.

</details>

### Сборка

Пример: `./gradlew :26.4-fabric:dist` копирует готовый JAR в `dist/`. См. [список сборок](settings.gradle.kts) и [диапазоны версий](stonecutter.properties.toml). У Forge 1.12.2 [отдельная сборка](legacy-1.12.2/build.gradle).

Фоны карточки, рамки аватара и иконка мода — сгенерированные PNG. Правки вносить через
`tools/gen_themes.py`, `tools/gen_frames.py` и `tools/gen_icon.py` (нужны Python и Pillow), а не
редактированием файлов руками.

### Лицензия

[MIT](LICENSE).


All supported versions share `main`. [Forge 1.12.2](legacy-1.12.2/) builds separately. [Build targets](settings.gradle.kts) · [Version ranges](stonecutter.properties.toml)
