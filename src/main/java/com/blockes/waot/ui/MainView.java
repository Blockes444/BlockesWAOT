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

import com.blockes.waot.core.WindowGoneException;
import com.blockes.waot.core.WindowInfo;
import com.blockes.waot.core.WindowService;
import com.blockes.waot.i18n.I18nManager;
import com.blockes.waot.settings.Settings;
import com.blockes.waot.settings.SettingsStore;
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
import javafx.scene.Group;
import javafx.scene.Node;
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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Главное окно: таблица окон, поиск, селектор слоя. */
public final class MainView {

    private static final int MAX_LAYER = Integer.MAX_VALUE - 1;
    private static final int MAX_UNDO_OPERATIONS = 20;
    private static final javafx.css.PseudoClass PINNED =
            javafx.css.PseudoClass.getPseudoClass("pinned");

    private final WindowService service;
    private final Settings settings;
    private final BorderPane root = new BorderPane();
    private final TableView<WindowRow> table = new TableView<>();
    private final ObservableList<WindowRow> items = FXCollections.observableArrayList();
    private final FilteredList<WindowRow> filtered = new FilteredList<>(items);
    private final TextField searchField = new TextField();
    private final Label tablePlaceholder = new Label();
    private final Label statusLabel = new Label();
    private final Label platformLabel = new Label();
    private final Map<Long, WindowRow> byHandle = new HashMap<>();
    private final VBox sidebar = new VBox();
    private final StackPane pages = new StackPane();
    private final VBox windowsPage = new VBox();
    private javafx.scene.control.ScrollPane settingsPage;
    private SettingsView settingsView;
    private Button windowsNavBtn;
    private Button settingsNavBtn;
    private FadeTransition statusFade;
    private Timeline autoRefresh;
    private final Deque<UndoOperation> undoHistory = new ArrayDeque<>();
    private Button undoButton;

    public MainView(WindowService service, Settings settings, Runnable onSettingsSaved) {
        this(service, settings, onSettingsSaved, null);
    }

    public MainView(WindowService service, Settings settings, Runnable onSettingsSaved,
                    java.util.function.Predicate<Settings> onPersist) {
        this(service, settings, onSettingsSaved, onPersist, () -> {
        });
    }

    public MainView(WindowService service, Settings settings, Runnable onSettingsSaved,
                    java.util.function.Predicate<Settings> onPersist, Runnable onLanguageChanged) {
        this(service, settings, onSettingsSaved, onPersist, onLanguageChanged, null, null);
    }

    public MainView(WindowService service, Settings settings, Runnable onSettingsSaved,
                    java.util.function.Predicate<Settings> onPersist, Runnable onLanguageChanged,
                    SettingsStore settingsStore, Consumer<Settings> onBackupRestored) {
        this.service = service;
        this.settings = settings;
        buildUi(settings, onSettingsSaved, onPersist, onLanguageChanged,
                settingsStore, onBackupRestored);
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
        applyLayer(row, layer, true);
    }

    private boolean applyLayer(WindowRow row, int layer, boolean recordUndo) {
        if (layer < 0) {
            layer = 0;
        }
        if (layer > MAX_LAYER) {
            layer = MAX_LAYER;
        }
        try {
            int previousLayer = service.getLayer(row.info());
            service.setLayer(row.info(), layer);
            row.setLayer(layer);
            updateStatus(row);
            setStatus(t("status.layerApplied", layer, row.titleProperty().get()));
            if (recordUndo && previousLayer != layer) {
                pushUndo(List.of(new UndoSnapshot(row.info(), previousLayer)));
            }
            return previousLayer != layer;
        } catch (WindowGoneException e) {
            items.remove(row);
            byHandle.remove(row.handle());
            setStatus(t("status.windowClosed", row.titleProperty().get()));
        } catch (Exception e) {
            setStatus(t("status.error", e.getMessage()));
        }
        return false;
    }

    private void pushUndo(List<UndoSnapshot> snapshots) {
        if (snapshots.isEmpty()) {
            return;
        }
        undoHistory.addLast(new UndoOperation(List.copyOf(snapshots)));
        while (undoHistory.size() > MAX_UNDO_OPERATIONS) {
            undoHistory.removeFirst();
        }
        updateUndoButton();
    }

    public void undoLastAction() {
        UndoOperation operation = undoHistory.pollLast();
        if (operation == null) {
            return;
        }
        int restored = 0;
        for (UndoSnapshot snapshot : operation.snapshots()) {
            try {
                service.setLayer(snapshot.window(), snapshot.layer());
                WindowRow row = byHandle.get(snapshot.window().getHandle());
                if (row != null) {
                    row.setLayer(snapshot.layer());
                    updateStatus(row);
                }
                restored++;
            } catch (Exception ignored) {
                // Skip windows that have closed since the action.
            }
        }
        updateUndoButton();
        setStatus(t("status.undoApplied", restored));
    }

    private void updateUndoButton() {
        if (undoButton != null) {
            undoButton.setDisable(undoHistory.isEmpty());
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

    public void refresh() {
        List<WindowInfo> windows;
        try {
            windows = service.listWindows();
        } catch (Exception e) {
            setStatus(t("status.windowListError", e.getMessage()));
            return;
        }

        Map<Long, WindowRow> currentByHandle = new HashMap<>(byHandle);
        Map<Long, WindowRow> nextByHandle = new HashMap<>();
        boolean changed = false;
        boolean searchDataChanged = false;

        for (WindowInfo info : windows) {
            long handle = info.getHandle();
            int layer = service.getLayer(info);
            WindowRow existing = currentByHandle.remove(handle);
            if (existing == null) {
                WindowRow row = new WindowRow(info, layer);
                updateStatus(row);
                items.add(row);
                nextByHandle.put(handle, row);
                changed = true;
            } else {
                searchDataChanged |= !existing.titleProperty().get().equals(info.getTitle())
                        || !existing.processProperty().get().equals(info.getProcessName());
                existing.sync(info);
                existing.setLayer(layer);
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

        if (searchDataChanged && !searchField.getText().isBlank()) {
            applySearchFilter();
        } else {
            updateTablePlaceholder();
        }

        setStatus(t("status.windowCount", windows.size(),
                items.stream().filter(r -> r.getLayer() > 0).count()));
        if (changed) {
            ThemeTransition.fadeIn(table, 220);
        }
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

    public void flushPendingSettingsSave() {
        if (settingsView != null) {
            settingsView.flushPendingSave();
        }
    }

    public void cancelPendingSettingsSave() {
        if (settingsView != null) {
            settingsView.cancelPendingSave();
        }
    }

    private void buildUi(Settings settings, Runnable onSettingsSaved,
                       java.util.function.Predicate<Settings> onPersist,
                       Runnable onLanguageChanged, SettingsStore settingsStore,
                       Consumer<Settings> onBackupRestored) {
        root.setStyle("-fx-font-size: " + (13.0 * settings.uiScalePercent / 100.0) + "px;");
        ToolBar toolbar = new ToolBar();
        searchField.setPromptText(t("main.search"));
        searchField.setAccessibleText(t("main.search"));
        searchField.setPrefWidth(260);
        searchField.textProperty().addListener((obs, old, query) -> applySearchFilter());

        Button clearSearchBtn = new Button("\u00d7");
        clearSearchBtn.getStyleClass().add("search-clear-button");
        clearSearchBtn.setAccessibleText(t("main.search.clear"));
        clearSearchBtn.setTooltip(new javafx.scene.control.Tooltip(t("main.search.clear")));
        clearSearchBtn.disableProperty().bind(searchField.textProperty().isEmpty());
        clearSearchBtn.setOnAction(e -> searchField.clear());
        HBox searchBox = new HBox(2, searchField, clearSearchBtn);
        searchBox.getStyleClass().add("search-box");
        searchBox.setAlignment(Pos.CENTER_LEFT);

        Button refreshBtn = new Button(t("main.refresh"));
        refreshBtn.setAccessibleText(t("main.refresh"));
        refreshBtn.setOnAction(e -> refresh());

        undoButton = new Button();
        undoButton.getStyleClass().add("undo-button");
        SVGPath undoIcon = new SVGPath();
        undoIcon.setContent("M9 14L4 9L9 4M4 9H14A6 6 0 0 1 14 21");
        undoIcon.setFill(Color.TRANSPARENT);
        undoIcon.getStyleClass().add("undo-icon");
        undoButton.setGraphic(undoIcon);
        undoButton.setAccessibleText(t("main.undo"));
        undoButton.setTooltip(new javafx.scene.control.Tooltip(t("main.undo.tooltip")));
        undoButton.setDisable(true);
        undoButton.setOnAction(e -> undoLastAction());

        Button resetBtn = new Button(t("main.reset"));
        resetBtn.setAccessibleText(t("main.reset"));
        resetBtn.setOnAction(e -> resetAll());

        Button pinTopBtn = new Button(t("main.pinActive"));
        pinTopBtn.setTooltip(new javafx.scene.control.Tooltip(t("main.pinActive.tooltip")));
        pinTopBtn.setOnAction(e -> {
            WindowInfo active = service.getActiveWindow();
            if (active != null) {
                setLayerFor(active, 1);
            } else {
                setStatus(t("status.noActiveWindow"));
            }
        });

        Button importBtn = new Button(t("main.importCsv"));
        importBtn.setTooltip(new javafx.scene.control.Tooltip(t("main.importCsv.tooltip")));
        importBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(t("main.importCsv.title"));
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
            java.io.File file = chooser.showOpenDialog(table.getScene() != null
                    ? table.getScene().getWindow() : null);
            if (file != null) {
                importPinnedCsv(file);
            }
        });

        Button aboutBtn = new Button("ℹ  " + t("main.about"));
        aboutBtn.getStyleClass().add("nav-button");
        aboutBtn.setMaxWidth(Double.MAX_VALUE);
        aboutBtn.setOnAction(e -> showAbout());

        Button exportBtn = new Button(t("main.exportCsv"));
        exportBtn.setTooltip(new javafx.scene.control.Tooltip(t("main.exportCsv.tooltip")));
        exportBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(t("main.exportCsv.title"));
            chooser.setInitialFileName("blockeswaot-pinned.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
            java.io.File file = chooser.showSaveDialog(table.getScene() != null
                    ? table.getScene().getWindow() : null);
            if (file != null) {
                exportPinnedCsv(file);
            }
        });

        platformLabel.setText(service.platformName());
        platformLabel.getStyleClass().add("platform-badge");

        toolbar.getItems().addAll(searchBox, refreshBtn, undoButton, resetBtn, pinTopBtn,
            importBtn, exportBtn, platformLabel);

        table.setItems(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablePlaceholder.getStyleClass().add("table-placeholder");
        table.setPlaceholder(tablePlaceholder);
        updateTablePlaceholder();

        TableColumn<WindowRow, String> titleCol = new TableColumn<>(t("main.windowTitle"));
        titleCol.setCellValueFactory(c -> c.getValue().titleProperty());
        titleCol.setPrefWidth(360);

        TableColumn<WindowRow, String> processCol = new TableColumn<>(t("main.process"));
        processCol.setCellValueFactory(c -> c.getValue().processProperty());
        processCol.setPrefWidth(160);

        TableColumn<WindowRow, Integer> layerCol = new TableColumn<>(t("settings.layer"));
        layerCol.setCellValueFactory(c -> c.getValue().layerProperty().asObject());
        layerCol.setPrefWidth(130);
        layerCol.setCellFactory(col -> new LayerCell(this::applyLayer));

        TableColumn<WindowRow, String> statusCol = new TableColumn<>(t("main.status"));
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
        settingsView = new SettingsView(settings, onSettingsSaved, onPersist, onLanguageChanged,
            settingsStore, onBackupRestored, this::applyUiScale);
        settingsPage = settingsView.build();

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
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.isControlDown() && event.getCode() == KeyCode.F) {
                searchField.requestFocus();
                searchField.selectAll();
                event.consume();
            } else if (event.getCode() == KeyCode.F5) {
                refresh();
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE && !searchField.getText().isEmpty()) {
                searchField.clear();
                event.consume();
            }
        });
        root.addEventFilter(javafx.scene.input.ScrollEvent.SCROLL, event -> {
            if (event.isControlDown() && event.getDeltaY() != 0) {
                settingsView.adjustUiScale(event.getDeltaY() > 0 ? 10 : -10);
                event.consume();
            }
        });

        if (!service.isSupported()) {
            Label warn = new Label(t("main.unsupportedPlatform", service.platformName()));
            warn.setWrapText(true);
            warn.getStyleClass().add("warn-banner");
            VBox topBox = new VBox(toolbar, warn);
            topBox.getStyleClass().add("warn-banner");
            windowsPage.getChildren().setAll(topBox, table);
        }
    }

    static Predicate<WindowRow> searchPredicate(String query) {
        String normalizedQuery = normalizeSearchText(query);
        return row -> normalizedQuery.isEmpty()
                || normalizeSearchText(row.titleProperty().get()).contains(normalizedQuery)
                || normalizeSearchText(row.processProperty().get()).contains(normalizedQuery);
    }

    private void applySearchFilter() {
        filtered.setPredicate(searchPredicate(searchField.getText()));
        updateTablePlaceholder();
    }

    private void updateTablePlaceholder() {
        tablePlaceholder.setText(items.isEmpty() ? t("main.noWindows") : t("main.noSearchResults"));
    }

    private static String normalizeSearchText(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    private void applyUiScale(int scalePercent) {
        settings.uiScalePercent = scalePercent;
        root.setStyle("-fx-font-size: " + (13.0 * scalePercent / 100.0) + "px;");
    }

    /** Сайдбар: логотип, навигация, spacer, About + версия. */
    private void buildSidebar(Button aboutBtn) {
        Label name = new Label("BlockesWAOT");
        name.getStyleClass().add("logo-label");
        HBox logo = new HBox(8, brandMark(34), name);
        logo.setAlignment(Pos.CENTER_LEFT);

        windowsNavBtn = navButton(windowIcon(), t("main.windows"), true, () -> showPage(true));
        settingsNavBtn = navButton(settingsIcon(), t("main.settings"), false, () -> showPage(false));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label version = new Label("v" + appVersion() + " · GPL-3.0");
        version.getStyleClass().addAll("hint", "sidebar-version");

        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(180);
        sidebar.getChildren().addAll(logo, windowsNavBtn, settingsNavBtn, spacer, aboutBtn, version);
    }

    private static Button navButton(Node icon, String text, boolean selected, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add("nav-button");
        btn.setGraphic(icon);
        btn.setGraphicTextGap(9);
        if (selected) {
            btn.getStyleClass().add("selected");
        }
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> action.run());
        return btn;
    }

    private static Node windowIcon() {
        SVGPath icon = new SVGPath();
        icon.setContent("M3 4H21V20H3ZM3 8H21M9 8V20");
        icon.setFill(Color.TRANSPARENT);
        icon.getStyleClass().add("nav-icon");
        return icon;
    }

    private static Node settingsIcon() {
        SVGPath gear = new SVGPath();
        gear.setContent("M10 2.75H14L14.7 5.15C15.35 5.35 15.95 5.7 16.5 6.15L18.85 5.35L20.85 8.85L18.95 10.65C19.05 11.1 19.1 11.55 19.1 12S19.05 12.9 18.95 13.35L20.85 15.15L18.85 18.65L16.5 17.85C15.95 18.3 15.35 18.65 14.7 18.85L14 21.25H10L9.3 18.85C8.65 18.65 8.05 18.3 7.5 17.85L5.15 18.65L3.15 15.15L5.05 13.35C4.95 12.9 4.9 12.45 4.9 12S4.95 11.1 5.05 10.65L3.15 8.85L5.15 5.35L7.5 6.15C8.05 5.7 8.65 5.35 9.3 5.15Z");
        gear.setFill(Color.TRANSPARENT);
        gear.getStyleClass().add("nav-icon");

        Circle center = new Circle(12, 12, 3.2);
        center.setFill(Color.TRANSPARENT);
        center.getStyleClass().add("nav-icon");

        return new Group(gear, center);
    }

    private static ImageView brandMark(double size) {
        var resource = MainView.class.getResource("/logo_clean.png");
        if (resource == null) {
            throw new IllegalStateException("Missing brand logo resource: /logo_clean.png");
        }
        ImageView mark = new ImageView(new Image(resource.toExternalForm()));
        mark.setFitWidth(size);
        mark.setFitHeight(size);
        mark.setPreserveRatio(true);
        return mark;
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
            row.setStatus(t("status.selfPinned"));
            return;
        }
        row.setStatus(layer > 0 ? t("status.pinnedLayer", layer) : t("status.normal"));
    }

    private void resetAll() {
        List<WindowRow> pinned = items.stream().filter(r -> r.getLayer() > 0).toList();
        List<UndoSnapshot> snapshots = new ArrayList<>();
        for (WindowRow row : pinned) {
            int previousLayer = service.getLayer(row.info());
            if (previousLayer > 0 && applyLayer(row, 0, false)) {
                snapshots.add(new UndoSnapshot(row.info(), previousLayer));
            }
        }
        pushUndo(snapshots);
        setStatus(t("status.resetAll"));
    }

    public void resetAllLayers() {
        resetAll();
    }

    public void setQuietMode(boolean enabled) {
        if (settingsView != null) {
            settingsView.setQuietMode(enabled);
        }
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
        about.setTitle(t("main.about"));
        about.setHeaderText("BlockesWAOT");
        about.setGraphic(brandMark(28));
        about.setContentText(t("main.about.text", appVersion()));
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

    /** Экспорт закреплённых окон в CSV (для отчётов / бэкапа). */
    public void exportPinnedCsv(java.io.File file) {
        try (java.io.PrintWriter out = new java.io.PrintWriter(file, java.nio.charset.StandardCharsets.UTF_8)) {
            out.println("handle,title,process,layer,status");
            for (WindowRow r : items) {
                if (r.getLayer() > 0) {
                    out.printf("%d,%s,%s,%d,%s%n", r.handle(),
                            csvField(r.titleProperty().get()),
                            csvField(r.processProperty().get()),
                            r.getLayer(), csvField(r.getStatus()));
                }
            }
            setStatus(t("status.csvExported", file.getName()));
        } catch (Exception ex) {
            setStatus(t("status.csvExportError", ex.getMessage()));
        }
    }

    public void importPinnedCsv(java.io.File file) {
        int count = 0;
        try (java.io.BufferedReader reader = java.nio.file.Files.newBufferedReader(file.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                setStatus(t("status.emptyFile"));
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
            setStatus(t("status.csvImported", count, file.getName()));
        } catch (Exception ex) {
            setStatus(t("status.csvImportError", ex.getMessage()));
        }
    }

    private static String t(String key, Object... args) {
        return I18nManager.format(key, args);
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

    private record UndoSnapshot(WindowInfo window, int layer) { }

    private record UndoOperation(List<UndoSnapshot> snapshots) { }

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