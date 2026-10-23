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

import com.blockes.wat.core.WindowGoneException;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.blockes.wat.settings.Settings;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Главное окно: таблица окон, поиск, селектор слоя. */
public final class MainView {

    private static final int MAX_LAYER = Integer.MAX_VALUE - 1;
    private static final javafx.css.PseudoClass PINNED =
            javafx.css.PseudoClass.getPseudoClass("pinned");

    private final WindowService service;
    private final Settings settings;
    private final BorderPane root = new BorderPane();
    private final TableView<WindowRow> table = new TableView<>();
    private final ObservableList<WindowRow> items = FXCollections.observableArrayList();
    private final FilteredList<WindowRow> filtered = new FilteredList<>(items);
    private final TextField searchField = new TextField();
    private final Label statusLabel = new Label();
<<<<<<< Updated upstream
    private final Label platformLabel = new Label();
=======
>>>>>>> Stashed changes
    private final Map<Long, WindowRow> byHandle = new HashMap<>();
    private final VBox sidebar = new VBox();
    private final StackPane pages = new StackPane();
    private final VBox windowsPage = new VBox();
    private javafx.scene.control.ScrollPane settingsPage;
    private Button windowsNavBtn;
    private Button settingsNavBtn;
    private FadeTransition statusFade;
    private Timeline autoRefresh;

    public MainView(WindowService service, Settings settings, Runnable onSettingsSaved) {
        this(service, settings, onSettingsSaved, null);
    }

    public MainView(WindowService service, Settings settings, Runnable onSettingsSaved,
                    java.util.function.Consumer<Settings> onPersist) {
        this.service = service;
        this.settings = settings;
        buildUi(settings, onSettingsSaved, onPersist);
        refresh();
        startAutoRefresh();
    }

    public BorderPane getRoot() {
        return root;
    }

    public ObservableList<WindowRow> rows() {
        return items;
    }

    public void applyLayer(WindowRow row, int layer) {
        if (layer < 0) {
            layer = 0;
        }
        if (layer > MAX_LAYER) {
            layer = MAX_LAYER;
        }
        try {
            service.setLayer(row.info(), layer);
            row.setLayer(layer);
            updateStatus(row);
            setStatus("Слой " + layer + " применён к «" + row.titleProperty().get() + "»");
        } catch (WindowGoneException e) {
            items.remove(row);
            byHandle.remove(row.handle());
            setStatus("Окно закрыто: " + row.titleProperty().get());
        } catch (Exception e) {
            setStatus("Ошибка: " + e.getMessage());
        }
    }

    public void setLayerFor(WindowInfo info, int layer) {
        WindowRow row = byHandle.get(info.getHandle());
        if (row == null) {
            refresh();
            row = byHandle.get(info.getHandle());
        }
        if (row != null) {
            applyLayer(row, layer);
        }
    }

    /** Живая синхронизация слоёв и статусов с реальным состоянием окон (из фонового потока). */
    public void syncLayers() {
        javafx.application.Platform.runLater(() -> {
            for (WindowRow row : items) {
                int layer = service.getLayer(row.info());
                if (layer != row.getLayer()) {
                    row.setLayer(layer);
                }
                updateStatus(row);
            }
        });
    }

<<<<<<< Updated upstream
    public void refresh() {        List<WindowInfo> windows;
=======
    public void refresh() {
        List<WindowInfo> windows;
>>>>>>> Stashed changes
        try {
            windows = service.listWindows();
        } catch (Exception e) {
            setStatus("Ошибка получения списка окон: " + e.getMessage());
            return;
        }

<<<<<<< Updated upstream
        Map<Long, WindowRow> keep = new HashMap<>();
        for (WindowRow row : items) {
            keep.put(row.handle(), row);
        }
        items.clear();
        byHandle.clear();

        for (WindowInfo info : windows) {
            WindowRow row = keep.remove(info.getHandle());
            if (row == null) {
                row = new WindowRow(info, service.getLayer(info));
            } else {
                row.sync(info);
                row.setLayer(service.getLayer(info));
            }
            updateStatus(row);
            items.add(row);
            byHandle.put(row.handle(), row);
        }
        setStatus("Окон: " + windows.size()
                + " · закреплено: " + items.stream().filter(r -> r.getLayer() > 0).count());
        // Subtle fade-in so list updates feel alive.
        ThemeTransition.fadeIn(table, 220);
=======
        Map<Long, WindowRow> currentByHandle = new HashMap<>(byHandle);
        Map<Long, WindowRow> nextByHandle = new HashMap<>();
        boolean changed = false;

        for (WindowInfo info : windows) {
            long handle = info.getHandle();
            WindowRow existing = currentByHandle.remove(handle);
            if (existing == null) {
                WindowRow row = new WindowRow(info, service.getLayer(info));
                updateStatus(row);
                items.add(row);
                nextByHandle.put(handle, row);
                changed = true;
            } else {
                existing.sync(info);
                existing.setLayer(service.getLayer(info));
                updateStatus(existing);
                nextByHandle.put(handle, existing);
            }
        }

        for (WindowRow removed : currentByHandle.values()) {
            items.remove(removed);
            changed = true;
        }

        byHandle.clear();
        byHandle.putAll(nextByHandle);

        setStatus("Окон: " + windows.size()
                + " · закреплено: " + items.stream().filter(r -> r.getLayer() > 0).count());
        if (changed) {
            ThemeTransition.fadeIn(table, 220);
        }
>>>>>>> Stashed changes
    }

    /** Автообновление списка каждые 5 сек, чтобы подхватить новые/закрытые окна. */
    public void startAutoRefresh() {
        if (autoRefresh != null) {
            return;
        }
        autoRefresh = new Timeline(
                new KeyFrame(Duration.seconds(5), e -> refresh()));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        autoRefresh.play();
    }

    public void stopAutoRefresh() {
        if (autoRefresh != null) {
            autoRefresh.stop();
            autoRefresh = null;
        }
    }

    private void buildUi(Settings settings, Runnable onSettingsSaved,
                       java.util.function.Consumer<Settings> onPersist) {
        ToolBar toolbar = new ToolBar();
        searchField.setPromptText("Поиск окна…");
        searchField.setPrefWidth(260);
        searchField.textProperty().addListener((obs, old, query) -> {
            String q = query == null ? "" : query.trim().toLowerCase();
            filtered.setPredicate(row -> q.isEmpty()
                    || row.titleProperty().get().toLowerCase().contains(q)
                    || row.processProperty().get().toLowerCase().contains(q));
        });

        Button refreshBtn = new Button("Обновить список");
        refreshBtn.setOnAction(e -> refresh());

        Button resetBtn = new Button("Сбросить все слои");
        resetBtn.setOnAction(e -> resetAll());

<<<<<<< Updated upstream
        Button pinTopBtn = new Button("Закрепить активное");
        pinTopBtn.setTooltip(new javafx.scene.control.Tooltip("Поставить активное окно на слой 1"));
        pinTopBtn.setOnAction(e -> {
            WindowInfo active = service.getActiveWindow();
            if (active != null) {
                setLayerFor(active, 1);
            } else {
                setStatus("Нет активного окна");
=======
        Button importBtn = new Button("Импорт CSV");
        importBtn.setTooltip(new javafx.scene.control.Tooltip("Загрузить закреплённые окна из CSV"));
        importBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Импорт закреплённых окон");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
            java.io.File file = chooser.showOpenDialog(table.getScene() != null
                    ? table.getScene().getWindow() : null);
            if (file != null) {
                importPinnedCsv(file);
>>>>>>> Stashed changes
            }
        });

        Button aboutBtn = new Button("ℹ  О программе");
        aboutBtn.getStyleClass().add("nav-button");
        aboutBtn.setMaxWidth(Double.MAX_VALUE);
        aboutBtn.setOnAction(e -> showAbout());

        Button exportBtn = new Button("Экспорт CSV");
        exportBtn.setTooltip(new javafx.scene.control.Tooltip("Сохранить закреплённые окна в CSV"));
        exportBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Экспорт закреплённых окон");
            chooser.setInitialFileName("blockeswat-pinned.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
            java.io.File file = chooser.showSaveDialog(table.getScene() != null
                    ? table.getScene().getWindow() : null);
            if (file != null) {
                exportPinnedCsv(file);
            }
        });

<<<<<<< Updated upstream
        platformLabel.setText(service.platformName());
        platformLabel.getStyleClass().add("platform-badge");

        toolbar.getItems().addAll(searchField, refreshBtn, resetBtn, pinTopBtn, exportBtn, platformLabel);
=======
        toolbar.getItems().addAll(searchField, refreshBtn, resetBtn, importBtn, exportBtn);
>>>>>>> Stashed changes

        table.setItems(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Нет открытых окон"));

        TableColumn<WindowRow, String> titleCol = new TableColumn<>("Заголовок окна");
        titleCol.setCellValueFactory(c -> c.getValue().titleProperty());
        titleCol.setPrefWidth(360);

        TableColumn<WindowRow, String> processCol = new TableColumn<>("Процесс");
        processCol.setCellValueFactory(c -> c.getValue().processProperty());
        processCol.setPrefWidth(160);

        TableColumn<WindowRow, Integer> layerCol = new TableColumn<>("Слой");
        layerCol.setCellValueFactory(c -> c.getValue().layerProperty().asObject());
        layerCol.setPrefWidth(130);
        layerCol.setCellFactory(col -> new LayerCell(this::applyLayer));

        TableColumn<WindowRow, String> statusCol = new TableColumn<>("Статус");
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        statusCol.setPrefWidth(150);

        table.getColumns().addAll(titleCol, processCol, layerCol, statusCol);

        // Double-click toggles pin (layer 1 / 0); Delete unpins the selected row.
        // Pinned rows glow via the "pinned" pseudo-class (see table-row-cell:pinned).
        table.setRowFactory(tv -> {
            javafx.scene.control.TableRow<WindowRow> row = new javafx.scene.control.TableRow<>();
            javafx.beans.InvalidationListener pinUpdater = obs -> updatePinned(row, row.getItem());
            row.itemProperty().addListener((obs, oldItem, newItem) -> {
                if (oldItem != null) {
                    oldItem.layerProperty().removeListener(pinUpdater);
                }
                if (newItem != null) {
                    newItem.layerProperty().addListener(pinUpdater);
                }
                updatePinned(row, newItem);
            });
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && row.getItem() != null) {
                    WindowRow r = row.getItem();
                    applyLayer(r, r.getLayer() > 0 ? 0 : 1);
                }
            });
            return row;
        });
        table.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.DELETE) {
                WindowRow selected = table.getSelectionModel().getSelectedItem();
                if (selected != null && selected.getLayer() > 0) {
                    applyLayer(selected, 0);
                }
            }
        });

        VBox.setVgrow(table, Priority.ALWAYS);
        settingsPage = new SettingsView(settings, onSettingsSaved, onPersist).build();

        buildSidebar(aboutBtn);
        windowsPage.getChildren().addAll(toolbar, table);
        pages.getChildren().setAll(windowsPage);
        applySidebarSide();

        statusLabel.getStyleClass().add("status-label");
        HBox statusBar = new HBox(statusLabel);
        statusBar.getStyleClass().add("status-bar");
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(6, 10, 6, 10));

        root.setCenter(pages);
        root.setBottom(statusBar);

        if (!service.isSupported()) {
            Label warn = new Label("Платформа «" + service.platformName()
                    + "» пока не поддерживает управление окнами. "
                    + "Функции будут доступны в следующих версиях.");
            warn.setWrapText(true);
            warn.getStyleClass().add("warn-banner");
            VBox topBox = new VBox(toolbar, warn);
            topBox.getStyleClass().add("warn-banner");
            windowsPage.getChildren().setAll(topBox, table);
        }
    }

    /** Сайдбар: логотип, навигация, spacer, About + версия. */
    private void buildSidebar(Button aboutBtn) {
        Label dot = new Label("◉");
        dot.getStyleClass().add("logo-accent");
        dot.setStyle("-fx-font-size: 18px;");
        Label name = new Label("BlockesWAT");
        name.getStyleClass().add("logo-label");
        HBox logo = new HBox(6, dot, name);
        logo.setAlignment(Pos.CENTER_LEFT);

        windowsNavBtn = navButton("▭  Окна", true, () -> showPage(true));
        settingsNavBtn = navButton("⚙  Настройки", false, () -> showPage(false));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label version = new Label("v" + appVersion() + " · GPL-3.0");
        version.getStyleClass().addAll("hint", "sidebar-version");

        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(168);
        sidebar.getChildren().addAll(logo, windowsNavBtn, settingsNavBtn, spacer, aboutBtn, version);
    }

    private static Button navButton(String text, boolean selected, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add("nav-button");
        if (selected) {
            btn.getStyleClass().add("selected");
        }
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> action.run());
        return btn;
    }

    private void showPage(boolean windows) {
        selectNav(windowsNavBtn, settingsNavBtn, windows);
        selectNav(settingsNavBtn, windowsNavBtn, !windows);
        pages.getChildren().setAll(windows ? windowsPage : settingsPage);
        ThemeTransition.fadeIn(windows ? windowsPage : settingsPage, 200);
    }

    private static void selectNav(Button btn, Button other, boolean active) {
        btn.getStyleClass().remove("selected");
        if (active && !btn.getStyleClass().contains("selected")) {
            btn.getStyleClass().add("selected");
        }
        if (active) {
            other.getStyleClass().remove("selected");
        }
    }

    /** Переставляет сайдбар влево/вправо по настройке (без перезапуска). */
    public void applySidebarSide() {
        root.setLeft(null);
        root.setRight(null);
        sidebar.getStyleClass().remove("sidebar-right");
        if ("right".equalsIgnoreCase(settings.sidebarSide)) {
            sidebar.getStyleClass().add("sidebar-right");
            root.setRight(sidebar);
        } else {
            root.setLeft(sidebar);
        }
    }

    private static void updatePinned(javafx.scene.control.TableRow<WindowRow> row, WindowRow item) {
        row.pseudoClassStateChanged(PINNED, item != null && item.getLayer() > 0);
    }

    private void updateStatus(WindowRow row) {
        int layer = row.getLayer();
        if (service.isSelfTopmost(row.info())) {
            row.setStatus("Сам держит себя поверх всех");
            return;
        }
        row.setStatus(layer > 0 ? "Поверх всех · слой " + layer : "Обычный");
    }

    private void resetAll() {
        List<WindowRow> pinned = items.stream().filter(r -> r.getLayer() > 0).toList();
        for (WindowRow row : pinned) {
            applyLayer(row, 0);
        }
        setStatus("Все слои сброшены");
    }

    private void setStatus(String text) {
        statusLabel.setText(text);
        // Pulse animation on every status change.
        if (statusFade != null) {
            statusFade.stop();
        }
        statusLabel.setOpacity(0.35);
        statusFade = new FadeTransition(Duration.millis(320), statusLabel);
        statusFade.setFromValue(0.35);
        statusFade.setToValue(1.0);
        statusFade.play();
    }

    private void showAbout() {
        Alert about = new Alert(Alert.AlertType.INFORMATION);
        about.setTitle("О программе");
        about.setHeaderText("◉ BlockesWAT — Blockes Windows Always Top");
        about.setContentText("Управление слоями окон (поверх всех) на Windows, Linux и macOS.\n"
                + "Версия " + appVersion() + " · Лицензия GPL-3.0-or-later.\n"
                + "Исходники: https://github.com/Blockes/BlockesWAT");
        // Тот же фиолетовый стиль, что у главного окна.
        if (table.getScene() != null) {
            about.getDialogPane().getStylesheets().addAll(table.getScene().getStylesheets());
        }
        // Gentle scale-in for the dialog pane.
        about.getDialogPane().setScaleX(0.96);
        about.getDialogPane().setScaleY(0.96);
        about.getDialogPane().setOpacity(0);
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(about.getDialogPane().scaleXProperty(), 0.96),
                        new KeyValue(about.getDialogPane().scaleYProperty(), 0.96),
                        new KeyValue(about.getDialogPane().opacityProperty(), 0)),
                new KeyFrame(Duration.millis(200),
                        new KeyValue(about.getDialogPane().scaleXProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(about.getDialogPane().scaleYProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(about.getDialogPane().opacityProperty(), 1, Interpolator.EASE_OUT)));
        about.setOnShowing(e -> t.play());
        about.showAndWait();
    }

    /** Версия из манифеста jar (Implementation-Version); вне jar — "dev". */
    private static String appVersion() {
        String v = MainView.class.getPackage().getImplementationVersion();
        return (v == null || v.isBlank()) ? "dev" : v;
    }

<<<<<<< Updated upstream
    /** Экспорт закреплённых окон в CSV (для отчётов / бэкапа). */
=======
>>>>>>> Stashed changes
    public void exportPinnedCsv(java.io.File file) {
        try (java.io.PrintWriter out = new java.io.PrintWriter(file, java.nio.charset.StandardCharsets.UTF_8)) {
            out.println("handle,title,process,layer,status");
            for (WindowRow r : items) {
                if (r.getLayer() > 0) {
<<<<<<< Updated upstream
                    out.printf("%d,\"%s\",\"%s\",%d,\"%s\"%n", r.handle(),
                            r.titleProperty().get().replace("\"", "\"\""),
                            r.processProperty().get().replace("\"", "\"\""),
                            r.getLayer(), r.getStatus());
=======
                    out.printf("%d,%s,%s,%d,%s%n", r.handle(),
                            csvField(r.titleProperty().get()),
                            csvField(r.processProperty().get()),
                            r.getLayer(), csvField(r.getStatus()));
>>>>>>> Stashed changes
                }
            }
            setStatus("Экспортировано в " + file.getName());
        } catch (Exception ex) {
            setStatus("Ошибка экспорта: " + ex.getMessage());
        }
    }

<<<<<<< Updated upstream
=======
    public void importPinnedCsv(java.io.File file) {
        int count = 0;
        try (java.io.BufferedReader reader = java.nio.file.Files.newBufferedReader(file.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                setStatus("Пустой файл");
                return;
            }
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = parseCsvLine(line);
                if (parts.length < 4) {
                    continue;
                }
                try {
                    long handle = Long.parseLong(parts[0].trim());
                    int layer = Integer.parseInt(parts[3].trim());
                    if (layer > 0) {
                        WindowRow row = byHandle.get(handle);
                        if (row != null) {
                            applyLayer(row, layer);
                            count++;
                        }
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            setStatus("Импортировано: " + count + " окон из " + file.getName());
        } catch (Exception ex) {
            setStatus("Ошибка импорта: " + ex.getMessage());
        }
    }

    private static String[] parseCsvLine(String line) {
        java.util.List<String> fields = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    private static String csvField(String raw) {
        if (raw == null) {
            return "";
        }
        String sanitized = raw.replace("\r", " ").replace("\n", " ");
        if (sanitized.contains(",") || sanitized.contains("\"") || sanitized.contains("\n")) {
            return "\"" + sanitized.replace("\"", "\"\"") + "\"";
        }
        return sanitized;
    }

>>>>>>> Stashed changes
    /** Ячейка-спиннер для выбора слоя. */
    private static final class LayerCell extends TableCell<WindowRow, Integer> {

        private final Spinner<Integer> spinner;
        private boolean updating;

        private LayerCell(BiConsumer<WindowRow, Integer> onLayer) {
            SpinnerValueFactory.IntegerSpinnerValueFactory factory =
                    new SpinnerValueFactory.IntegerSpinnerValueFactory(0, MAX_LAYER, 0);
            factory.setAmountToStepBy(1);
            spinner = new Spinner<>(factory);
            spinner.setEditable(true);
            spinner.setPrefWidth(110);
            spinner.valueProperty().addListener((obs, old, value) -> {
                if (updating || value == null) {
                    return;
                }
                if (getTableView() == null || getIndex() < 0
                        || getIndex() >= getTableView().getItems().size()) {
                    return;
                }
                WindowRow row = getTableView().getItems().get(getIndex());
                onLayer.accept(row, value);
            });
        }

        @Override
        protected void updateItem(Integer value, boolean empty) {
            super.updateItem(value, empty);
            if (empty || value == null || getTableRow() == null || getTableRow().getItem() == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            updating = true;
            spinner.getValueFactory().setValue(value);
            updating = false;
            setGraphic(spinner);
            setText(null);
        }
    }
}