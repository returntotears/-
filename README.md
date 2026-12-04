# Qwer Visuals

Клиентский визуальный мод для **Minecraft Fabric 1.21.11** (Java 21, Gradle 9.2.0, Loom 1.14.10).

- Главное меню (Mixin на `TitleScreen` -> `CustomMainMenuScreen`): процедурное поле с колосьями на закате/рассвете, Liquid Glass кнопки, приветствие с fade-in, плашка профиля со сменой ника.
- ClickGUI на **Right Shift**: стеклянные панели, ЛКМ - вкл/выкл модуля, ПКМ - настройки (Bool / Mode / Number).
- HUD: Watermark, FPS Counter, Coordinates, Keystrokes; Render: Fullbright; Interface: Glass Style (акцент, прозрачность, затемнение, анимации).
- Все анимации считаются через `System.nanoTime()` (`FrameSync`, `Animation`), без аллокаций в кадре.
- Настройки сохраняются в `config/qwervisuals.json`.

## Сборка

GitHub Actions (`.github/workflows/build.yml`) собирает проект командой `gradle build`, jar лежит в артефактах запуска (`build/libs`).

Локально: `gradle build` (Gradle 9.2.0, JDK 21). Для wrapper: `gradle wrapper --gradle-version 9.2.0`.

Версии зависимостей лежат в `gradle.properties`; актуальные смотрите на https://fabricmc.net/develop/

## Примечания

- Смена ника в плашке профиля визуальная (хранится в конфиге), сессия Minecraft не подменяется.
- Плотность колосьев настраивается в `WheatScene.layout()` (spacing / rows), если нужно снизить нагрузку.
