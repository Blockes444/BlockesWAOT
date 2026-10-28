<!--
  Copyright (C) 2026 MrBlockes444

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  (at your option) any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://gnu.org>.

  SPDX-License-Identifier: GPL-3.0-or-later
-->

# BlockesWAT — Blockes Windows Always Top

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
![Java 17](https://img.shields.io/badge/Java-17-blue)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-green)
![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20Linux%20%7C%20macOS-lightgrey)

Управление слоями окон («поверх всех») на Windows 10/11, Linux (X11) и macOS.
JavaFX-интерфейс, глобальные хоткеи, оверлей быстрого ввода слоя, авто-правила, трей, тёмная/светлая темы с анимациями.

> SPDX-License-Identifier: `GPL-3.0-or-later`. Полный текст — в файле [LICENSE](LICENSE).

## Возможности

- Таблица окон: заголовок, процесс, слой (спиннер), статус; поиск; автообновление каждые 5 сек
- Даблклик по строке — закрепить/открепить (слой 1/0), `Delete` — открепить выбранное
- Слои `0..2_147_483_646` (`0` — обычное окно, `1+` — поверх всех)
- «Закрепить активное», «Сбросить все слои», «Экспорт CSV»
- Опция «Снимать все слои при выходе» (вкладка «Настройки» → «Завершение работы»)
- Язык интерфейса: автоопределение или English (Global/US), беларуская, русский, французский (Франция/Канада), итальянский, немецкий (Германия/Австрия/Швейцария), казахский, нидерландский, шведский, норвежский Bokmål, датский, финский и польский
- Настройка масштаба интерфейса (80–160%), закрытие в трей и опциональный автозапуск пользователя
- Запись комбинаций глобальных хоткеев нажатием клавиш, проверка конфликтов между слоями и с активным оверлеем
- Поиск, дублирование авто-правил и JSON-импорт/экспорт с подтверждением замены списка
- Управление с клавиатуры: `Ctrl+F` — поиск окон, `F5` — обновить список, `Esc` — очистить поиск
- Логи: `~/.blockeswat/blockeswat.log` (ротация 3×512 КБ) + настройки `~/.blockeswat/settings.json`
- Настройки автоматически сохраняются после короткой паузы в редактировании; перед заменой предыдущая версия копируется в `settings.json.bak.1`–`settings.json.bak.5`. В настройках можно выбрать копию по дате и восстановить её после подтверждения; текущие настройки сохраняются в ротацию. Если основной JSON повреждён, приложение пытается восстановить последний читаемый бэкап и сообщает об этом.
- Оверлей: зажать ЛКМ на окне + клавиша (по умолчанию `SPACE`) → ввод цифр → `Enter`
- Глобальные хоткеи слоёв `0..9` включены по умолчанию (`Ctrl+Shift+0` — снять закрепление с активного окна, `Ctrl+Shift+1..9` — слои); свои комбо — во вкладке «Настройки»
- Авто-правила по процессу/заголовку (применяются каждые 2 сек + enforce каждые 250 мс)
- Системный трей: показать/скрыть, список закреплённых (клик — открепить), выход
- Темы: светлая, тёмная, индиго, красный бархат, зелёная, золотая (бронзово-золотая, не жёлтая) и тёмно-синяя; переключение темы анимировано
- Анимации: circular wipe смены темы, fade статуса/таблицы, pop-in оверлея
- Single-instance (порт `127.0.0.1:49789`), настройки `~/.blockeswat/settings.json`

## Быстрый старт

Требования: JDK 17+, Maven 3.9+.

```sh
# только jar (без jpackage) + тесты
mvn -B package -DskipJpackage=true

# полный билд: jar + app-image
mvn -B package

# запуск из jar
java -jar target/blockeswat.jar
```

Готовые app-image после полного билда (каждый содержит собственный runtime Java):

- Windows: `builds/Windows/BlockesWAT/BlockesWAT.exe`
- Linux: `builds/Linux/BlockesWAT/`
- macOS: `builds/macOS/BlockesWAT.app`

Для Linux используется X11; приложение можно запускать из X11-сеанса GNOME, KDE Plasma,
Xfce и других окружений. Wayland пока не поддерживается. На Linux системе также должны быть
установлены необходимые системные библиотеки JavaFX/X11.

## Использование

При первом запуске выберите язык интерфейса и одну из семи тем. Выбор сохраняется; в дальнейшем
язык и тему можно изменить в настройках.

1. Выберите окно в таблице, выставьте спиннером слой.
2. Или: зажмите ЛКМ на чужом окне, нажмите `SPACE`, введите цифры в оверлее, `Enter`.
3. Или: глобальный хоткей на активном окне (`Ctrl+Shift+1` по умолчанию для слоя 1; комбо настраиваются).
4. Для постоянных окон добавьте авто-правило во вкладке «Настройки» → «Сохранить».

Настройки → «Внешний вид»: смена темы анимируется круговым переходом.

Настройки → «Внешний вид» также позволяет выбрать язык и масштаб интерфейса (80–160%). Панели настроек
переносят элементы на новые строки при уменьшении доступной ширины; основные действия доступны с клавиатуры
и имеют обозначения для средств доступности. В поле хоткея нажмите нужное сочетание; для глобального
сочетания требуется хотя бы один модификатор. Региональные варианты
показываются отдельно; английский для регионов, кроме США, использует вариант Global. Автозапуск
выключен по умолчанию и создаёт пользовательскую запись запуска для Windows, Linux (XDG Autostart)
или macOS (LaunchAgent); он доступен при запуске упакованного приложения/JAR.
«Закрывать в трей» действует только если системный трей доступен.

## Разработка

```sh
mvn -B package -DskipJpackage=true   # быстро, без jpackage
mvn -B test                          # unit-тесты
```

Структура: `src/main/java/com/blockes/wat/{core,ui,overlay,hotkeys,tray,settings,watch}`.
Платформы: `core/windows` (JNA User32/Dwmapi), `core/linux` (X11), `core/macos` (CoreGraphics).

Релиз: создай и опубликуй GitHub Release — workflow `build.yml` запустит тесты и соберёт
app-image на Windows, Linux и macOS. Архивы app-image и platform-specific jar-файлы будут
автоматически прикреплены к релизу. Workflow также запускается при push в `main`/`master`,
pull request и вручную, но в этих случаях только сохраняет сборки как Actions artifacts.

## Лицензия

GPL-3.0-or-later. См. [LICENSE](LICENSE). Если используете код — сохраняйте копирайт и лицензию, изменения публикуйте под GPL-3.0+.
