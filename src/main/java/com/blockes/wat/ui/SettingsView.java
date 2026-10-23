/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.blockes.wat.ui;

import com.blockes.wat.settings.Settings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Вкладка «Настройки»: внешний вид, оверлей, хоткеи, авто-правила. */
public final class SettingsView {

    private final Settings settings;
    private final Runnable onSaved;
    private final Consumer<Settings> onPersist;
    private final CheckBox overlayEnabled = new CheckBox("Окно быстрой смены слоя: ЛКМ + пробел → ввод цифры");
    private final TextField overlayHotkey = new TextField();
    private final Spinner<Integer> overlayMaxDigits = new Spinner<>(1, 9, 6);
    private final CheckBox layerHotkeysEnabled = new CheckBox("Глобальные хоткеи слоёв");
<<<<<<< Updated upstream
    private final CheckBox resetLayersOnExit = new CheckBox("Снимать все слои при выходе из программы");
=======
>>>>>>> Stashed changes
    private final Map<Integer, TextField> hotkeyFields = new LinkedHashMap<>();
    private final ObservableList<RuleRow> ruleRows = FXCollections.observableArrayList();
    private final Label saveStatus = new Label();
    private final ComboBox<Theme> themeBox = new ComboBox<>();
    private final ComboBox<String> sidebarSideBox = new ComboBox<>();
    private boolean applyingThemeUi;

    public SettingsView(Settings settings, Runnable onSaved) {
        this(settings, onSaved, null);
    }

    public SettingsView(Settings settings, Runnable onSaved, Consumer<Settings> onPersist) {
        this.settings = settings;
        this.onSaved = onSaved;
        this.onPersist = onPersist;
    }

    public ScrollPane build() {
        overlayEnabled.setSelected(settings.overlayEnabled);
        overlayHotkey.setText(settings.overlayHotkey);
        overlayHotkey.setPrefWidth(120);
        overlayMaxDigits.getValueFactory().setValue(settings.overlayMaxDigits);
        layerHotkeysEnabled.setSelected(settings.layerHotkeysEnabled);
<<<<<<< Updated upstream
        resetLayersOnExit.setSelected(settings.resetLayersOnExit);
=======
>>>>>>> Stashed changes

        themeBox.setItems(FXCollections.observableArrayList(Theme.all()));
        themeBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Theme theme) {
                return theme == null ? "" : theme.displayName();
            }

            @Override
            public Theme fromString(String string) {
                return Theme.fromId(string).orElse(Theme.DARK);
            }
        });
        applyingThemeUi = true;
        themeBox.setValue(Theme.orDefault(settings.theme));
        applyingThemeUi = false;
        themeBox.setPrefWidth(180);
        themeBox.valueProperty().addListener((obs, old, value) -> {
            if (applyingThemeUi || value == null || old == value) {
                return;
            }
            if (old != null && old.id().equals(value.id())) {
                return;
            }
            changeTheme(value);
        });

        Label appearanceTitle = new Label("Внешний вид");
        appearanceTitle.getStyleClass().add("settings-section");
        HBox themeRow = new HBox(8, new Label("Тема:"), themeBox);
        themeRow.setAlignment(Pos.CENTER_LEFT);
        sidebarSideBox.setItems(FXCollections.observableArrayList("Слева", "Справа"));
        sidebarSideBox.setValue("right".equalsIgnoreCase(settings.sidebarSide) ? "Справа" : "Слева");
        sidebarSideBox.setPrefWidth(180);
        HBox navRow = new HBox(8, new Label("Навигация:"), sidebarSideBox);
        navRow.setAlignment(Pos.CENTER_LEFT);
        Label themeHint = new Label("Смена темы анимируется круговым переходом из центра окна.");
        themeHint.getStyleClass().add("hint");

        GridPane overlayGrid = new GridPane();
        overlayGrid.setHgap(8);
        overlayGrid.setVgap(8);
        overlayGrid.addRow(0, overlayEnabled);
        HBox hotkeyBox = new HBox(8, new Label("Клавиша оверлея:"), overlayHotkey,
                new Label("Макс. цифр:"), overlayMaxDigits);
        hotkeyBox.setAlignment(Pos.CENTER_LEFT);
        overlayGrid.addRow(1, hotkeyBox);
        Label overlayHint = new Label("ЛКМ зажата на окне + клавиша + цифры. Enter — применить, Esc — отмена.");
        overlayHint.getStyleClass().add("hint");
        overlayGrid.addRow(2, overlayHint);

        GridPane hotkeyGrid = new GridPane();
        hotkeyGrid.setHgap(8);
        hotkeyGrid.setVgap(4);
        hotkeyGrid.add(layerHotkeysEnabled, 0, 0);
        int rowIdx = 1;
        for (int layer = 0; layer <= 9; layer++) {
            TextField field = new TextField(settings.layerHotkeys.getOrDefault(
                    layer, Settings.defaultCombo(layer)));
            field.setPrefWidth(120);
            hotkeyFields.put(layer, field);
            String caption = layer == 0 ? "Слой 0 (снять):" : "Слой " + layer + ":";
            hotkeyGrid.addRow(rowIdx++, new Label(caption), field);
        }
        Label hint = new Label("Формат комбинации: CTRL+SHIFT+1, W+F2. "
                + "W — Win, C — Ctrl, A — Alt, S — Shift. Пусто — выключить. "
                + "Слой 0 снимает закрепление с активного окна. "
                + "Win+цифры лучше не ставить: их перехватывает таскбар Windows.");
        hint.getStyleClass().add("hint");
        hotkeyGrid.add(hint, 0, rowIdx, 2, 1);

        for (Settings.WindowRule rule : settings.rules) {
            ruleRows.add(new RuleRow(rule));
        }

        TableView<RuleRow> ruleTable = new TableView<>(ruleRows);
        ruleTable.setEditable(true);
        ruleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        ruleTable.setPlaceholder(new Label("Нет правил. Новые окна будут сами вставать на нужный слой."));
        ruleTable.setPrefHeight(220);

        TableColumn<RuleRow, String> processCol = new TableColumn<>("Процесс (содержит)");
        processCol.setCellValueFactory(c -> c.getValue().processProperty());
        processCol.setCellFactory(TextFieldTableCell.forTableColumn());
        processCol.setEditable(true);
        processCol.setPrefWidth(160);

        TableColumn<RuleRow, String> titleCol = new TableColumn<>("Заголовок (содержит)");
        titleCol.setCellValueFactory(c -> c.getValue().titleProperty());
        titleCol.setCellFactory(TextFieldTableCell.forTableColumn());
        titleCol.setEditable(true);
        titleCol.setPrefWidth(220);

        TableColumn<RuleRow, Integer> layerCol = new TableColumn<>("Слой");
        layerCol.setCellValueFactory(c -> c.getValue().layerProperty().asObject());
        layerCol.setPrefWidth(90);
        layerCol.setCellFactory(col -> new RuleLayerCell());

        TableColumn<RuleRow, Boolean> enabledCol = new TableColumn<>("Вкл");
        enabledCol.setCellValueFactory(c -> c.getValue().enabledProperty());
        enabledCol.setPrefWidth(50);
        enabledCol.setCellFactory(col -> new RuleEnabledCell());

        TableColumn<RuleRow, Void> removeCol = new TableColumn<>("");
        removeCol.setPrefWidth(44);
        removeCol.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("×");

            {
                btn.setOnAction(e -> ruleRows.remove(getIndex()));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        ruleTable.getColumns().addAll(processCol, titleCol, layerCol, enabledCol, removeCol);

        Button addRule = new Button("+ Добавить правило");
        addRule.setOnAction(e -> ruleRows.add(new RuleRow(new Settings.WindowRule())));
        Button saveBtn = new Button("Сохранить");
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> save());
        HBox ruleButtons = new HBox(8, addRule, saveBtn, saveStatus);
        ruleButtons.setAlignment(Pos.CENTER_LEFT);

        Label overlayTitle = new Label("Оверлей-ввод");
        overlayTitle.getStyleClass().add("settings-section");
        Label hotkeysTitle = new Label("Горячие клавиши");
        hotkeysTitle.getStyleClass().add("settings-section");
        Label rulesTitle = new Label("Авто-правила (применяются каждые 2 сек.)");
        rulesTitle.getStyleClass().add("settings-section");
        Label exitTitle = new Label("Завершение работы");
        exitTitle.getStyleClass().add("settings-section");

        VBox appearanceCard = card(appearanceTitle, themeRow, navRow, themeHint);
        VBox overlayCard = card(overlayTitle, overlayGrid);
        VBox hotkeysCard = card(hotkeysTitle, hotkeyGrid);
        VBox rulesCard = card(rulesTitle, ruleTable, ruleButtons);
        VBox exitCard = card(exitTitle, resetLayersOnExit);

        VBox root = new VBox(14,
                appearanceCard, overlayCard, hotkeysCard, rulesCard, exitCard);
        root.setPadding(new Insets(14));
        root.setSpacing(14);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        return scroll;
    }

    /** Карточка секции настроек: поверхность, скругление, тень (см. .settings-card). */
    private static VBox card(javafx.scene.Node... content) {
        VBox box = new VBox(10, content);
        box.getStyleClass().add("settings-card");
        return box;
    }

    private void changeTheme(Theme theme) {
        settings.theme = theme.id();
        persist();
        Scene scene = themeBox.getScene();
        if (scene == null) {
            ThemeManager.apply(null, theme);
            return;
        }
        ThemeTransition.circularWipe(scene, () -> ThemeManager.apply(scene, theme), null);
    }

    private void persist() {
        if (onPersist != null) {
            onPersist.accept(settings);
        }
    }

    private void save() {
        settings.overlayEnabled = overlayEnabled.isSelected();
        settings.overlayHotkey = overlayHotkey.getText().trim().toUpperCase();
        settings.overlayMaxDigits = overlayMaxDigits.getValue();
        settings.layerHotkeysEnabled = layerHotkeysEnabled.isSelected();
        settings.resetLayersOnExit = resetLayersOnExit.isSelected();
        settings.sidebarSide = "Справа".equals(sidebarSideBox.getValue()) ? "right" : "left";
        Theme selected = themeBox.getValue();
        if (selected != null) {
            settings.theme = selected.id();
        }
        Map<Integer, String> hotkeys = new LinkedHashMap<>();
        for (Map.Entry<Integer, TextField> e : hotkeyFields.entrySet()) {
            String combo = e.getValue().getText().trim().toUpperCase();
            if (!combo.isEmpty()) {
                hotkeys.put(e.getKey(), combo);
            }
        }
        settings.layerHotkeys = hotkeys;

        settings.rules = ruleRows.stream().map(RuleRow::commit).toList();

        saveStatus.setText("Сохранено");
        persist();
        onSaved.run();
    }

    /** Строка правила с редактируемыми свойствами. */
    private static final class RuleRow {

        private final Settings.WindowRule rule;
        private final StringProperty process = new SimpleStringProperty();
        private final StringProperty title = new SimpleStringProperty();
        private final IntegerProperty layer = new SimpleIntegerProperty();
        private final BooleanProperty enabled = new SimpleBooleanProperty(true);

        private RuleRow(Settings.WindowRule rule) {
            this.rule = rule;
            process.set(rule.process);
            title.set(rule.title);
            layer.set(rule.layer);
            enabled.set(rule.enabled);
        }

        private Settings.WindowRule commit() {
            rule.process = process.get();
            rule.title = title.get();
            rule.layer = layer.get();
            rule.enabled = enabled.get();
            return rule;
        }

        private StringProperty processProperty() {
            return process;
        }

        private StringProperty titleProperty() {
            return title;
        }

        private IntegerProperty layerProperty() {
            return layer;
        }

        private BooleanProperty enabledProperty() {
            return enabled;
        }
    }

    private static final class RuleLayerCell extends TableCell<RuleRow, Integer> {

        private final Spinner<Integer> spinner;
        private boolean updating;

        private RuleLayerCell() {
            SpinnerValueFactory.IntegerSpinnerValueFactory factory =
                    new SpinnerValueFactory.IntegerSpinnerValueFactory(0, Integer.MAX_VALUE - 1, 1);
            factory.setAmountToStepBy(1);
            spinner = new Spinner<>(factory);
            spinner.setEditable(true);
            spinner.setPrefWidth(80);
            spinner.valueProperty().addListener((obs, old, value) -> {
                if (updating || value == null) {
                    return;
                }
                if (getTableRow() == null || getTableRow().getItem() == null) {
                    return;
                }
                getTableRow().getItem().layerProperty().set(value);
            });
        }

        @Override
        protected void updateItem(Integer value, boolean empty) {
            super.updateItem(value, empty);
            if (empty || value == null) {
                setGraphic(null);
                return;
            }
            updating = true;
            spinner.getValueFactory().setValue(value);
            updating = false;
            setGraphic(spinner);
        }
    }

    private static final class RuleEnabledCell extends TableCell<RuleRow, Boolean> {

        private final CheckBox checkBox = new CheckBox();

        private RuleEnabledCell() {
            checkBox.selectedProperty().addListener((obs, old, value) -> {
                if (getTableRow() != null && getTableRow().getItem() != null) {
                    getTableRow().getItem().enabledProperty().set(value);
                }
            });
        }

        @Override
        protected void updateItem(Boolean value, boolean empty) {
            super.updateItem(value, empty);
            if (empty || value == null) {
                setGraphic(null);
                return;
            }
            checkBox.setSelected(value);
            setGraphic(checkBox);
        }
    }
}
