/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.blockes.waot.ui;

import com.blockes.waot.hotkeys.HotkeyValidator;
import com.blockes.waot.i18n.I18nManager;
import com.blockes.waot.i18n.LanguageOption;
import com.blockes.waot.settings.Settings;
import com.blockes.waot.settings.SettingsStore;
import com.blockes.waot.settings.StartupManager;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.stage.FileChooser;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Вкладка «Настройки»: внешний вид, оверлей, хоткеи, авто-правила. */
public final class SettingsView {

    private final Settings settings;
    private final Runnable onSaved;
    private final Runnable onLanguageChanged;
    private final Predicate<Settings> onPersist;
    private final SettingsStore settingsStore;
    private final Consumer<Settings> onBackupRestored;
    private final IntConsumer onUiScaleChanged;
    private final PauseTransition autoSaveDelay = new PauseTransition(Duration.millis(650));
    private final CheckBox overlayEnabled = new CheckBox();
    private final TextField overlayHotkey = new TextField();
    private final Spinner<Integer> overlayMaxDigits = new Spinner<>(1, 9, 6);
    private final CheckBox layerHotkeysEnabled = new CheckBox();
    private final CheckBox resetLayersOnExit = new CheckBox();
    private final CheckBox closeToTray = new CheckBox();
    private final CheckBox launchAtStartup = new CheckBox();
    private final CheckBox quietMode = new CheckBox();
    private final Map<Integer, TextField> hotkeyFields = new LinkedHashMap<>();
    private final ObservableList<RuleRow> ruleRows = FXCollections.observableArrayList();
    private final FilteredList<RuleRow> visibleRuleRows = new FilteredList<>(ruleRows, row -> true);
    private final Label saveStatus = new Label();
    private final ComboBox<Theme> themeBox = new ComboBox<>();
    private final CheckBox pixelStyle = new CheckBox();
    private final ComboBox<String> sidebarSideBox = new ComboBox<>();
    private final ComboBox<LanguageOption> languageBox = new ComboBox<>();
    private final Slider uiScaleSlider = new Slider(80, 160, 100);
    private final TextField ruleFilter = new TextField();
    private final ComboBox<SettingsStore.BackupInfo> backupBox = new ComboBox<>();
    private final Button restoreBackupButton = new Button();
    private final Label backupStatus = new Label();
    private boolean applyingThemeUi;

    public SettingsView(Settings settings, Runnable onSaved) {
        this(settings, onSaved, null);
    }

    public SettingsView(Settings settings, Runnable onSaved, Predicate<Settings> onPersist) {
        this(settings, onSaved, onPersist, () -> {
        });
    }

    public SettingsView(Settings settings, Runnable onSaved, Predicate<Settings> onPersist,
                        Runnable onLanguageChanged) {
        this(settings, onSaved, onPersist, onLanguageChanged, null, null);
    }

    public SettingsView(Settings settings, Runnable onSaved, Predicate<Settings> onPersist,
                        Runnable onLanguageChanged, SettingsStore settingsStore,
                        Consumer<Settings> onBackupRestored) {
        this(settings, onSaved, onPersist, onLanguageChanged, settingsStore, onBackupRestored, null);
    }

    public SettingsView(Settings settings, Runnable onSaved, Predicate<Settings> onPersist,
                        Runnable onLanguageChanged, SettingsStore settingsStore,
                        Consumer<Settings> onBackupRestored, IntConsumer onUiScaleChanged) {
        this.settings = settings;
        this.onSaved = onSaved;
        this.onPersist = onPersist;
        this.onLanguageChanged = onLanguageChanged;
        this.settingsStore = settingsStore;
        this.onBackupRestored = onBackupRestored;
        this.onUiScaleChanged = onUiScaleChanged == null ? this::applyUiScaleToScene : onUiScaleChanged;
    }

    public ScrollPane build() {
        overlayEnabled.setText(t("settings.overlay.enabled"));
        layerHotkeysEnabled.setText(t("settings.hotkeys.enabled"));
        resetLayersOnExit.setText(t("settings.exit.resetLayers"));
        closeToTray.setText(t("settings.exit.closeToTray"));
        launchAtStartup.setText(t("settings.exit.launchAtStartup"));
        quietMode.setText(t("settings.quietMode"));
        quietMode.setSelected(settings.quietMode);
        quietMode.selectedProperty().addListener((obs, old, value) -> {
            settings.quietMode = value;
            if (onSaved != null) {
                onSaved.run();
            }
        });
        pixelStyle.setText(t("settings.pixelStyle"));
        pixelStyle.setSelected(settings.pixelStyle);
        overlayEnabled.setSelected(settings.overlayEnabled);
        overlayHotkey.setText(settings.overlayHotkey);
        overlayHotkey.setPrefWidth(120);
        configureKeyCapture(overlayHotkey, false);
        overlayMaxDigits.getValueFactory().setValue(settings.overlayMaxDigits);
        layerHotkeysEnabled.setSelected(settings.layerHotkeysEnabled);
        resetLayersOnExit.setSelected(settings.resetLayersOnExit);
        closeToTray.setSelected(settings.closeToTray);
        launchAtStartup.setSelected(settings.launchAtStartup);

        List<LanguageOption> languageOptions = new ArrayList<>();
        languageOptions.add(new LanguageOption("auto", t("language.auto"), LanguageOption.forSystemLocale(java.util.Locale.getDefault()).locale()));
        languageOptions.addAll(LanguageOption.all());
        languageBox.setItems(FXCollections.observableArrayList(languageOptions));
        String languageId = settings.language == null ? "auto" : settings.language;
        languageBox.setValue(languageOptions.stream()
                .filter(option -> option.id().equals(languageId))
                .findFirst().orElse(languageOptions.get(0)));
        languageBox.setPrefWidth(260);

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

        Label appearanceTitle = new Label(t("settings.appearance"));
        appearanceTitle.getStyleClass().add("settings-section");
        FlowPane themeRow = new FlowPane(8, 8, new Label(t("settings.theme")), themeBox);
        themeRow.setAlignment(Pos.CENTER_LEFT);
        sidebarSideBox.setItems(FXCollections.observableArrayList("left", "right"));
        sidebarSideBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(String value) {
                return value == null ? "" : t("settings." + value);
            }

            @Override
            public String fromString(String value) {
                return value;
            }
        });
        sidebarSideBox.setValue(settings.sidebarSide);
        sidebarSideBox.setPrefWidth(180);
        HBox navRow = new HBox(8, new Label(t("settings.navigation")), sidebarSideBox);
        navRow.setAlignment(Pos.CENTER_LEFT);
        FlowPane languageRow = new FlowPane(8, 8, new Label(t("settings.language")), languageBox);
        languageRow.setAlignment(Pos.CENTER_LEFT);
        uiScaleSlider.setShowTickLabels(true);
        uiScaleSlider.setShowTickMarks(true);
        uiScaleSlider.setMajorTickUnit(20);
        uiScaleSlider.setMinorTickCount(1);
        uiScaleSlider.setBlockIncrement(10);
        uiScaleSlider.setValue(settings.uiScalePercent);
        uiScaleSlider.setAccessibleText(t("settings.uiScale"));
        Label scaleValue = new Label(settings.uiScalePercent + "%");
        uiScaleSlider.valueProperty().addListener((obs, old, value) -> {
            int scale = (int) Math.round(value.doubleValue() / 10.0) * 10;
            scaleValue.setText(scale + "%");
            onUiScaleChanged.accept(scale);
        });
        FlowPane scaleRow = new FlowPane(8, 8, new Label(t("settings.uiScale")), uiScaleSlider, scaleValue);
        scaleRow.setAlignment(Pos.CENTER_LEFT);
        Label themeHint = new Label(t("settings.themeHint"));
        themeHint.getStyleClass().add("hint");
        Button exportSettingsButton = new Button(t("settings.config.export"));
        exportSettingsButton.setOnAction(event -> chooseSettingsFile(true));
        Button importSettingsButton = new Button(t("settings.config.import"));
        importSettingsButton.setOnAction(event -> chooseSettingsFile(false));
        FlowPane settingsFileRow = new FlowPane(8, 8, exportSettingsButton, importSettingsButton);
        settingsFileRow.setAlignment(Pos.CENTER_LEFT);

        GridPane overlayGrid = new GridPane();
        overlayGrid.setHgap(8);
        overlayGrid.setVgap(8);
        overlayGrid.addRow(0, overlayEnabled);
        FlowPane hotkeyBox = new FlowPane(8, 8, new Label(t("settings.overlay.key")), overlayHotkey,
                new Label(t("settings.overlay.maxDigits")), overlayMaxDigits);
        hotkeyBox.setAlignment(Pos.CENTER_LEFT);
        overlayGrid.addRow(1, hotkeyBox);
        Label overlayHint = new Label(t("settings.overlay.hint"));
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
            configureKeyCapture(field, true);
            hotkeyFields.put(layer, field);
            String caption = layer == 0 ? t("settings.layer.clear") : t("settings.layer.number", layer);
            field.setAccessibleText(t("settings.hotkeys.captureLabel") + " " + caption);
            hotkeyGrid.addRow(rowIdx++, new Label(caption), field);
        }
        Label hint = new Label(t("settings.hotkeys.hint"));
        hint.getStyleClass().add("hint");
        hotkeyGrid.add(hint, 0, rowIdx, 2, 1);

        for (Settings.WindowRule rule : settings.rules) {
            ruleRows.add(new RuleRow(rule));
        }

        TableView<RuleRow> ruleTable = new TableView<>(visibleRuleRows);
        ruleTable.setAccessibleText(t("settings.rules.title"));
        ruleTable.setEditable(true);
        ruleTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        ruleTable.setPlaceholder(new Label(t("settings.rules.empty")));
        ruleTable.setPrefHeight(220);
        ruleFilter.setPromptText(t("settings.rules.search"));
        ruleFilter.setAccessibleText(t("settings.rules.search"));
        ruleFilter.textProperty().addListener((obs, old, query) -> {
            String filter = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
            visibleRuleRows.setPredicate(row -> filter.isEmpty()
                    || java.util.Objects.toString(row.processProperty().get(), "")
                    .toLowerCase(java.util.Locale.ROOT).contains(filter)
                    || java.util.Objects.toString(row.titleProperty().get(), "")
                    .toLowerCase(java.util.Locale.ROOT).contains(filter));
        });

        TableColumn<RuleRow, String> processCol = new TableColumn<>(t("settings.rules.process"));
        processCol.setCellValueFactory(c -> c.getValue().processProperty());
        processCol.setCellFactory(TextFieldTableCell.forTableColumn());
        processCol.setEditable(true);
        processCol.setPrefWidth(160);

        TableColumn<RuleRow, String> titleCol = new TableColumn<>(t("settings.rules.titleColumn"));
        titleCol.setCellValueFactory(c -> c.getValue().titleProperty());
        titleCol.setCellFactory(TextFieldTableCell.forTableColumn());
        titleCol.setEditable(true);
        titleCol.setPrefWidth(220);

        TableColumn<RuleRow, Integer> layerCol = new TableColumn<>(t("settings.layer"));
        layerCol.setCellValueFactory(c -> c.getValue().layerProperty().asObject());
        layerCol.setPrefWidth(90);
        layerCol.setCellFactory(col -> new RuleLayerCell());

        TableColumn<RuleRow, Integer> priorityCol = new TableColumn<>(t("settings.rules.priority"));
        priorityCol.setCellValueFactory(c -> c.getValue().priorityProperty().asObject());
        priorityCol.setPrefWidth(75);
        priorityCol.setCellFactory(col -> new RulePriorityCell());

        TableColumn<RuleRow, Boolean> excludeCol = new TableColumn<>(t("settings.rules.exclude"));
        excludeCol.setCellValueFactory(c -> c.getValue().excludeProperty());
        excludeCol.setPrefWidth(85);
        excludeCol.setCellFactory(col -> new RuleExcludeCell());

        TableColumn<RuleRow, Boolean> enabledCol = new TableColumn<>(t("settings.rules.enabled"));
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

        ruleTable.getColumns().addAll(processCol, titleCol, layerCol, priorityCol, excludeCol, enabledCol, removeCol);
        Label priorityHint = new Label(t("settings.rules.priorityHint"));
        priorityHint.getStyleClass().add("hint");

        Button addRule = new Button(t("settings.rules.add"));
        addRule.setOnAction(e -> ruleRows.add(new RuleRow(new Settings.WindowRule())));
        Button importRules = new Button(t("settings.rules.import"));
        importRules.setOnAction(e -> chooseRulesFile(false));
        Button exportRules = new Button(t("settings.rules.export"));
        exportRules.setOnAction(e -> chooseRulesFile(true));
        Button duplicateRule = new Button(t("settings.rules.duplicate"));
        duplicateRule.setOnAction(e -> {
            RuleRow selected = ruleTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                ruleRows.add(new RuleRow(selected.commit()));
                ruleTable.getSelectionModel().selectLast();
            }
        });
        duplicateRule.disableProperty().bind(ruleTable.getSelectionModel().selectedItemProperty().isNull());
        Button saveBtn = new Button(t("settings.save"));
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> save());
        FlowPane ruleButtons = new FlowPane(8, 8, addRule, duplicateRule, importRules,
                exportRules, saveBtn, saveStatus);
        ruleButtons.setAlignment(Pos.CENTER_LEFT);

        Label backupsTitle = new Label(t("settings.backups.title"));
        backupsTitle.getStyleClass().add("settings-section");
        backupBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(SettingsStore.BackupInfo backup) {
                if (backup == null) {
                    return "";
                }
                String timestamp = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                        .withLocale(I18nManager.getCurrentLocale())
                        .withZone(ZoneId.systemDefault())
                        .format(backup.modifiedTime().toInstant());
                return t("settings.backups.entry", backup.number(), timestamp,
                        backup.valid() ? "" : " — " + t("settings.backups.invalid"));
            }

            @Override
            public SettingsStore.BackupInfo fromString(String value) {
                return null;
            }
        });
        backupBox.setPrefWidth(320);
        backupBox.setPromptText(t("settings.backups.none"));
        backupBox.setAccessibleText(t("settings.backups.title"));
        restoreBackupButton.setText(t("settings.backups.restore"));
        restoreBackupButton.setAccessibleText(t("settings.backups.restore"));
        restoreBackupButton.setDisable(true);
        backupBox.valueProperty().addListener((obs, old, selected) ->
                restoreBackupButton.setDisable(selected == null || !selected.valid()));
        restoreBackupButton.setOnAction(event -> restoreSelectedBackup());
        FlowPane backupControls = new FlowPane(8, 8, backupBox, restoreBackupButton, backupStatus);
        backupControls.setAlignment(Pos.CENTER_LEFT);
        VBox backupCard = card(backupsTitle, backupControls);
        refreshBackupList();

        Label overlayTitle = new Label(t("settings.overlay.title"));
        overlayTitle.getStyleClass().add("settings-section");
        Label hotkeysTitle = new Label(t("settings.hotkeys.title"));
        hotkeysTitle.getStyleClass().add("settings-section");
        Label rulesTitle = new Label(t("settings.rules.title"));
        rulesTitle.getStyleClass().add("settings-section");
        Label exitTitle = new Label(t("settings.exit.title"));
        exitTitle.getStyleClass().add("settings-section");

        VBox appearanceCard = card(appearanceTitle, themeRow, pixelStyle, navRow, languageRow, scaleRow,
            themeHint, settingsFileRow);
        VBox overlayCard = card(overlayTitle, overlayGrid);
        VBox hotkeysCard = card(hotkeysTitle, hotkeyGrid);
        VBox rulesCard = card(rulesTitle, priorityHint, ruleFilter, ruleTable, ruleButtons);
        VBox exitCard = card(exitTitle, closeToTray, launchAtStartup, quietMode, resetLayersOnExit);

        VBox root = new VBox(14,
                appearanceCard, overlayCard, hotkeysCard, rulesCard, backupCard, exitCard);
        root.setPadding(new Insets(14));
        root.setSpacing(14);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        installAutoSaveListeners();
        return scroll;
    }

    private void refreshBackupList() {
        backupBox.getItems().clear();
        backupBox.setValue(null);
        restoreBackupButton.setDisable(true);
        backupStatus.setText("");
        if (settingsStore == null) {
            backupBox.setDisable(true);
            return;
        }
        try {
            List<SettingsStore.BackupInfo> backups = settingsStore.listBackups();
            backupBox.getItems().setAll(backups);
            if (backups.isEmpty()) {
                backupStatus.setText(t("settings.backups.none"));
            }
        } catch (IOException e) {
            backupStatus.setText(t("settings.backups.listError", e.getMessage()));
        }
    }

    private void restoreSelectedBackup() {
        SettingsStore.BackupInfo selected = backupBox.getValue();
        if (selected == null || !selected.valid() || settingsStore == null) {
            return;
        }
        String confirmationText = t("settings.backups.confirm",
                backupBox.getConverter().toString(selected));
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, confirmationText,
                ButtonType.OK, ButtonType.CANCEL);
        confirmation.setHeaderText(t("settings.backups.title"));
        confirmation.setTitle(t("settings.backups.title"));
        boolean pendingSave = autoSaveDelay.getStatus() == javafx.animation.Animation.Status.RUNNING;
        autoSaveDelay.stop();
        if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            if (pendingSave) {
                autoSaveDelay.playFromStart();
            }
            return;
        }

        try {
            Settings restored = settingsStore.restoreBackup(selected.number());
            backupStatus.setText(t("settings.backups.restored"));
            if (onBackupRestored != null) {
                onBackupRestored.accept(restored);
            }
        } catch (IOException | IllegalArgumentException e) {
            if (pendingSave) {
                autoSaveDelay.playFromStart();
            }
            backupStatus.setText(t("settings.backups.restoreError", e.getMessage()));
            refreshBackupList();
        }
    }

    private void configureKeyCapture(TextField field, boolean requireModifier) {
        String prompt = t(requireModifier
                ? "settings.hotkeys.recordPrompt" : "settings.overlay.recordPrompt");
        field.setEditable(false);
        field.setFocusTraversable(true);
        field.setAccessibleText(t(requireModifier
                ? "settings.hotkeys.captureLabel" : "settings.overlay.captureLabel"));
        field.setTooltip(new javafx.scene.control.Tooltip(prompt));
        field.focusedProperty().addListener((obs, wasFocused, focused) -> {
            if (focused && saveStatus.getText().isEmpty()) {
                saveStatus.setText(prompt);
            } else if (!focused && prompt.equals(saveStatus.getText())) {
                saveStatus.setText("");
            }
        });
        field.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            KeyCode code = event.getCode();
            if (code == KeyCode.F4 && event.isAltDown()) {
                return;
            }
            boolean modifierDown = event.isControlDown() || event.isAltDown()
                    || event.isShiftDown() || event.isMetaDown();
            if (code == KeyCode.TAB && !(event.isControlDown() || event.isAltDown()
                    || event.isShiftDown() || event.isMetaDown())) {
                return;
            }
            if (code == KeyCode.DELETE && requireModifier && !modifierDown) {
                field.clear();
                autoSaveDelay.playFromStart();
                event.consume();
                return;
            }
            if (isModifierKey(code)) {
                saveStatus.setText(t("settings.hotkeys.recordPrompt"));
                event.consume();
                return;
            }
            String key = HotkeyValidator.keyName(code);
            if (com.blockes.waot.hotkeys.HotkeyManager.parseSingleKey(key) < 0) {
                saveStatus.setText(t("settings.hotkeys.unsupportedKey"));
                event.consume();
                return;
            }
            if (requireModifier && !modifierDown) {
                saveStatus.setText(t("settings.hotkeys.modifierRequired"));
                event.consume();
                return;
            }
            List<String> parts = new ArrayList<>();
            if (event.isControlDown()) {
                parts.add("CTRL");
            }
            if (event.isAltDown()) {
                parts.add("ALT");
            }
            if (event.isShiftDown()) {
                parts.add("SHIFT");
            }
            if (event.isMetaDown()) {
                parts.add("WIN");
            }
            parts.add(key);
            field.setText(String.join("+", parts));
            autoSaveDelay.playFromStart();
            saveStatus.setText("");
            event.consume();
        });
    }

    private static boolean isModifierKey(KeyCode code) {
        return code == KeyCode.CONTROL || code == KeyCode.ALT || code == KeyCode.SHIFT
                || code == KeyCode.META || code == KeyCode.COMMAND;
    }

    private void installAutoSaveListeners() {
        autoSaveDelay.setOnFinished(event -> save(true, false));
        Runnable scheduleSave = autoSaveDelay::playFromStart;

        overlayEnabled.selectedProperty().addListener((obs, old, value) -> scheduleSave.run());
        overlayHotkey.textProperty().addListener((obs, old, value) -> scheduleSave.run());
        overlayMaxDigits.valueProperty().addListener((obs, old, value) -> scheduleSave.run());
        layerHotkeysEnabled.selectedProperty().addListener((obs, old, value) -> scheduleSave.run());
        resetLayersOnExit.selectedProperty().addListener((obs, old, value) -> scheduleSave.run());
        closeToTray.selectedProperty().addListener((obs, old, value) -> scheduleSave.run());
        launchAtStartup.selectedProperty().addListener((obs, old, value) -> scheduleSave.run());
        languageBox.valueProperty().addListener((obs, old, value) -> scheduleSave.run());
        themeBox.valueProperty().addListener((obs, old, value) -> scheduleSave.run());
        pixelStyle.selectedProperty().addListener((obs, old, value) -> {
            settings.pixelStyle = value;
            ThemeManager.setPixelStyle(pixelStyle.getScene(), value);
            scheduleSave.run();
        });
        sidebarSideBox.valueProperty().addListener((obs, old, value) -> scheduleSave.run());
        uiScaleSlider.valueProperty().addListener((obs, old, value) -> scheduleSave.run());
        hotkeyFields.values().forEach(field ->
                field.textProperty().addListener((obs, old, value) -> scheduleSave.run()));

        ruleRows.forEach(this::observeRuleRow);
        ruleRows.addListener((ListChangeListener<RuleRow>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    change.getAddedSubList().forEach(this::observeRuleRow);
                }
            }
            scheduleSave.run();
        });
    }

    private void observeRuleRow(RuleRow row) {
        row.processProperty().addListener((obs, old, value) -> autoSaveDelay.playFromStart());
        row.titleProperty().addListener((obs, old, value) -> autoSaveDelay.playFromStart());
        row.layerProperty().addListener((obs, old, value) -> autoSaveDelay.playFromStart());
        row.priorityProperty().addListener((obs, old, value) -> autoSaveDelay.playFromStart());
        row.excludeProperty().addListener((obs, old, value) -> autoSaveDelay.playFromStart());
        row.enabledProperty().addListener((obs, old, value) -> autoSaveDelay.playFromStart());
    }

    public void flushPendingSave() {
        if (autoSaveDelay.getStatus() == javafx.animation.Animation.Status.RUNNING) {
            autoSaveDelay.stop();
            save(false, false);
        }
    }

    public void cancelPendingSave() {
        autoSaveDelay.stop();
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

    private boolean persist() {
        boolean saved = onPersist == null || onPersist.test(settings);
        if (saved) {
            refreshBackupList();
        }
        saveStatus.setText(saved ? t("settings.saved")
                : t("status.error", t("settings.persistence.error")));
        return saved;
    }

    private boolean save() {
        autoSaveDelay.stop();
        return save(true, true);
    }

    private boolean save(boolean notify, boolean focusInvalidField) {
        String oldLanguage = settings.language;
        String newLanguage = languageBox.getValue() == null ? "auto" : languageBox.getValue().id();
        boolean languageChanged = !oldLanguage.equals(newLanguage);
        boolean startupEnabled = launchAtStartup.isSelected();
        Map<Integer, String> hotkeys = new LinkedHashMap<>();
        for (Map.Entry<Integer, TextField> e : hotkeyFields.entrySet()) {
            String combo = e.getValue().getText().trim().toUpperCase();
            if (!combo.isEmpty()) {
                hotkeys.put(e.getKey(), combo);
            }
        }
        var hotkeyProblem = HotkeyValidator.validate(hotkeys, overlayHotkey.getText(),
                overlayEnabled.isSelected() && layerHotkeysEnabled.isSelected());
        if (hotkeyProblem.isPresent()) {
            HotkeyValidator.Problem problem = hotkeyProblem.get();
            saveStatus.setText(problem.malformed()
                    ? t("settings.hotkeys.invalid", problem.layer())
                    : problem.overlayConflict()
                    ? t("settings.hotkeys.overlayConflict", problem.layer())
                    : t("settings.hotkeys.conflict", problem.layer(), problem.conflictingLayer()));
            TextField field = hotkeyFields.get(problem.layer());
            if (focusInvalidField && field != null) {
                field.requestFocus();
            }
            return false;
        }
        if (!overlayHotkey.getText().isBlank()
                && com.blockes.waot.hotkeys.HotkeyManager.parseSingleKey(overlayHotkey.getText()) < 0) {
            saveStatus.setText(t("settings.overlay.invalidKey"));
            if (focusInvalidField) {
                overlayHotkey.requestFocus();
            }
            return false;
        }

        if (settings.launchAtStartup != startupEnabled) {
            try {
                StartupManager.setEnabled(startupEnabled);
            } catch (IOException e) {
                saveStatus.setText(t("settings.startup.error", e.getMessage()));
                return false;
            }
        }

        settings.overlayEnabled = overlayEnabled.isSelected();
        settings.overlayHotkey = overlayHotkey.getText().trim().toUpperCase();
        settings.overlayMaxDigits = overlayMaxDigits.getValue();
        settings.layerHotkeysEnabled = layerHotkeysEnabled.isSelected();
        settings.resetLayersOnExit = resetLayersOnExit.isSelected();
        settings.closeToTray = closeToTray.isSelected();
        settings.launchAtStartup = startupEnabled;
        settings.uiScalePercent = (int) Math.round(uiScaleSlider.getValue() / 10.0) * 10;
        settings.pixelStyle = pixelStyle.isSelected();
        settings.language = newLanguage;
        settings.sidebarSide = sidebarSideBox.getValue();
        Theme selected = themeBox.getValue();
        if (selected != null) {
            settings.theme = selected.id();
        }
        settings.layerHotkeys = hotkeys;
        settings.rules = ruleRows.stream().map(RuleRow::commit).toList();

        if (!persist()) {
            return false;
        }
        if (!notify) {
            return true;
        }
        if (languageChanged) {
            onLanguageChanged.run();
            return true;
        }
        onSaved.run();
        return true;
    }

    private void chooseRulesFile(boolean export) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(t(export ? "settings.rules.exportTitle" : "settings.rules.importTitle"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        if (export) {
            chooser.setInitialFileName("blockeswaot-rules.json");
        }
        java.io.File file = export
                ? chooser.showSaveDialog(ruleFilter.getScene() == null ? null : ruleFilter.getScene().getWindow())
                : chooser.showOpenDialog(ruleFilter.getScene() == null ? null : ruleFilter.getScene().getWindow());
        if (file == null) {
            return;
        }

        try {
            if (export) {
                List<Settings.WindowRule> rules = ruleRows.stream().map(RuleRow::commit).toList();
                Files.writeString(file.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(rules));
                saveStatus.setText(t("settings.rules.exported", rules.size()));
            } else {
                Type type = new TypeToken<List<Settings.WindowRule>>() { }.getType();
                List<Settings.WindowRule> imported = new Gson().fromJson(Files.readString(file.toPath()), type);
                validateImportedRules(imported);
                Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                        t("settings.rules.replaceConfirm", imported.size()),
                        ButtonType.OK, ButtonType.CANCEL);
                confirmation.setTitle(t("settings.rules.importTitle"));
                confirmation.setHeaderText(t("settings.rules.importTitle"));
                if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
                    return;
                }
                ruleRows.setAll(imported.stream().map(RuleRow::new).toList());
                saveStatus.setText(t("settings.rules.imported", imported.size()));
            }
        } catch (IOException | JsonParseException | IllegalArgumentException e) {
            saveStatus.setText(t("settings.rules.fileError", e.getMessage()));
        }
    }

    private void chooseSettingsFile(boolean export) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(t(export ? "settings.config.exportTitle" : "settings.config.importTitle"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON", "*.json"));
        if (export) {
            chooser.setInitialFileName("blockeswaot-settings.json");
        }
        java.io.File file = export
                ? chooser.showSaveDialog(ruleFilter.getScene() == null ? null : ruleFilter.getScene().getWindow())
                : chooser.showOpenDialog(ruleFilter.getScene() == null ? null : ruleFilter.getScene().getWindow());
        if (file == null) {
            return;
        }

        if (export) {
            try {
                autoSaveDelay.stop();
                if (!save(false, false)) {
                    return;
                }
                Files.writeString(file.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(settings));
                saveStatus.setText(t("settings.config.exported"));
            } catch (IOException e) {
                saveStatus.setText(t("settings.config.fileError", e.getMessage()));
            }
            return;
        }

        boolean startupWasEnabled = settings.launchAtStartup;
        try {
            Settings imported = new Gson().fromJson(Files.readString(file.toPath()), Settings.class);
            if (imported == null) {
                throw new IllegalArgumentException(t("settings.config.invalidFormat"));
            }
            if (imported.layerHotkeys == null) {
                imported.layerHotkeys = new Settings().layerHotkeys;
            } else {
                new Settings().layerHotkeys.forEach(imported.layerHotkeys::putIfAbsent);
            }
            imported.validate();
            validateImportedRules(imported.rules);

            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                    t("settings.config.replaceConfirm"), ButtonType.OK, ButtonType.CANCEL);
            confirmation.setTitle(t("settings.config.importTitle"));
            confirmation.setHeaderText(t("settings.config.importTitle"));
            if (confirmation.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
                return;
            }

            if (startupWasEnabled != imported.launchAtStartup) {
                StartupManager.setEnabled(imported.launchAtStartup);
            }
            if (onPersist != null && !onPersist.test(imported)) {
                if (startupWasEnabled != imported.launchAtStartup) {
                    StartupManager.setEnabled(startupWasEnabled);
                }
                saveStatus.setText(t("status.error", t("settings.persistence.error")));
                return;
            }
            if (onBackupRestored != null) {
                onBackupRestored.accept(imported);
            } else {
                settings.copyFrom(imported);
                if (onLanguageChanged != null) {
                    onLanguageChanged.run();
                } else if (onSaved != null) {
                    onSaved.run();
                }
            }
            saveStatus.setText(t("settings.config.imported"));
        } catch (IOException | JsonParseException | IllegalArgumentException e) {
            if (startupWasEnabled != settings.launchAtStartup) {
                try {
                    StartupManager.setEnabled(startupWasEnabled);
                } catch (IOException ignored) {
                }
            }
            saveStatus.setText(t("settings.config.fileError", e.getMessage()));
        }
    }

    private static void validateImportedRules(List<Settings.WindowRule> rules) {
        if (rules == null) {
            throw new IllegalArgumentException(t("settings.rules.invalidFormat"));
        }
        for (int i = 0; i < rules.size(); i++) {
            Settings.WindowRule rule = rules.get(i);
            if (rule == null || rule.process == null || rule.title == null
                    || (rule.process.isBlank() && rule.title.isBlank())
                    || rule.layer < 0 || rule.layer >= Integer.MAX_VALUE) {
                throw new IllegalArgumentException(t("settings.rules.invalidRule", i + 1));
            }
        }
    }

    public void adjustUiScale(int change) {
        int current = (int) Math.round(uiScaleSlider.getValue() / 10.0) * 10;
        int next = Math.max(80, Math.min(160, current + change));
        uiScaleSlider.setValue(next);
    }

    public void setQuietMode(boolean enabled) {
        quietMode.setSelected(enabled);
    }

    private void applyUiScaleToScene(int scalePercent) {
        if (uiScaleSlider.getScene() != null) {
            uiScaleSlider.getScene().getRoot().setStyle(
                    "-fx-font-size: " + (13.0 * scalePercent / 100.0) + "px;");
        }
    }

    private static String t(String key, Object... args) {
        return I18nManager.format(key, args);
    }

    /** Строка правила с редактируемыми свойствами. */
    private static final class RuleRow {

        private final Settings.WindowRule rule;
        private final StringProperty process = new SimpleStringProperty();
        private final StringProperty title = new SimpleStringProperty();
        private final IntegerProperty layer = new SimpleIntegerProperty();
        private final IntegerProperty priority = new SimpleIntegerProperty();
        private final BooleanProperty exclude = new SimpleBooleanProperty();
        private final BooleanProperty enabled = new SimpleBooleanProperty(true);

        private RuleRow(Settings.WindowRule rule) {
            this.rule = rule;
            process.set(rule.process);
            title.set(rule.title);
            layer.set(rule.layer);
            priority.set(rule.priority);
            exclude.set(rule.exclude);
            enabled.set(rule.enabled);
        }

        private Settings.WindowRule commit() {
            return new Settings.WindowRule(process.get(), title.get(), layer.get(), enabled.get(),
                    priority.get(), exclude.get());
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

        private IntegerProperty priorityProperty() {
            return priority;
        }

        private BooleanProperty excludeProperty() {
            return exclude;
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
            spinner.setDisable(getTableRow() != null && getTableRow().getItem() != null
                    && getTableRow().getItem().excludeProperty().get());
            updating = false;
            setGraphic(spinner);
        }
    }

    private static final class RulePriorityCell extends TableCell<RuleRow, Integer> {

        private final Spinner<Integer> spinner = new Spinner<>(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 100, 0));
        private boolean updating;

        private RulePriorityCell() {
            spinner.setEditable(true);
            spinner.setPrefWidth(68);
            spinner.valueProperty().addListener((obs, old, value) -> {
                if (!updating && value != null && getTableRow() != null && getTableRow().getItem() != null) {
                    getTableRow().getItem().priorityProperty().set(value);
                }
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

    private static final class RuleExcludeCell extends TableCell<RuleRow, Boolean> {

        private final CheckBox checkBox = new CheckBox();
        private boolean updating;

        private RuleExcludeCell() {
            checkBox.selectedProperty().addListener((obs, old, value) -> {
                if (!updating && getTableRow() != null && getTableRow().getItem() != null) {
                    getTableRow().getItem().excludeProperty().set(value);
                    getTableView().refresh();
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
            updating = true;
            checkBox.setSelected(value);
            updating = false;
            setGraphic(checkBox);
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
