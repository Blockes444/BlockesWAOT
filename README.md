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

[![build](https://github.com/Blockes/BlockesWAT/actions/workflows/build.yml/badge.svg)](https://github.com/Blockes/BlockesWAT/actions/workflows/build.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
![Java 17](https://img.shields.io/badge/Java-17-blue)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-green)
![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20Linux%20%7C%20macOS-lightgrey)

Управление слоями окон («поверх всех») на Windows, Linux (X11) и macOS.
JavaFX-интерфейс, глобальные хоткеи, оверлей быстрого ввода слоя, авто-правила, трей, тёмная/светлая темы с анимациями.

> SPDX-License-Identifier: `GPL-3.0-or-later`. Полный текст — в файле [LICENSE](LICENSE).

## Возможности

- Таблица окон: заголовок, процесс, слой (спиннер), статус; поиск; автообновление каждые 5 сек
- Даблклик по строке — закрепить/открепить (слой 1/0), `Delete` — открепить выбранное
- Слои `0..2_147_483_646` (`0` — обычное окно, `1+` — поверх всех)
- «Закрепить активное», «Сбросить все слои», «Экспорт CSV»
- Опция «Снимать все слои при выходе» (вкладка «Настройки» → «Завершение работы»)
- Логи: `~/.blockeswat/blockeswat.log` (ротация 3×512 КБ) + настройки `~/.blockeswat/settings.json`
- Оверлей: зажать ЛКМ на окне + клавиша (по умолчанию `SPACE`) → ввод цифр → `Enter`
- Глобальные хоткеи слоёв `0..9` включены по умолчанию (`Ctrl+Shift+0` — снять закрепление с активного окна, `Ctrl+Shift+1..9` — слои); свои комбо — во вкладке «Настройки»
- Авто-правила по процессу/заголовку (применяются каждые 2 сек + enforce каждые 250 мс)
- Системный трей: показать/скрыть, список закреплённых (клик — открепить), выход
- Темы: светлая/тёмная; первый запуск — экран выбора с живым градиентом и preview-карточками
- Анимации: circular wipe смены темы, slide picker → main, fade статуса/таблицы, pop-in оверлея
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

Готовые app-image после полного билда:

- Windows: `builds/Windows/BlockesWAT/BlockesWAT.exe`
- Linux: `builds/Linux/BlockesWAT/`
- macOS: `builds/macOS/BlockesWAT.app`

## Использование

1. Выберите окно в таблице, выставьте спиннером слой.
2. Или: зажмите ЛКМ на чужом окне, нажмите `SPACE`, введите цифры в оверлее, `Enter`.
3. Или: глобальный хоткей (например `Win+1`) на активном окне.
4. Для постоянных окон добавьте авто-правило во вкладке «Настройки» → «Сохранить».

Настройки → «Внешний вид»: смена темы анимируется круговым переходом.

## Разработка

```sh
mvn -B package -DskipJpackage=true   # быстро, без jpackage
mvn -B test                          # unit-тесты
```

Структура: `src/main/java/com/blockes/wat/{core,ui,overlay,hotkeys,tray,settings,watch,pin}`.
Платформы: `core/windows` (JNA User32/Dwmapi), `core/linux` (X11), `core/macos` (CoreGraphics).

Релиз: запушь тег `v*` (например `v0.1.0`) — workflow `build.yml` соберёт jar + app-image на 3 ОС и создаст GitHub Release.

## Лицензия

GPL-3.0-or-later. См. [LICENSE](LICENSE). Если используете код — сохраняйте копирайт и лицензию, изменения публикуйте под GPL-3.0+.
