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

package com.blockes.wat;

<<<<<<< Updated upstream
=======
import com.blockes.wat.core.Layers;
>>>>>>> Stashed changes
import com.blockes.wat.core.ServiceFactory;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.blockes.wat.hotkeys.HotkeyManager;
import com.blockes.wat.overlay.DragDetector;
import com.blockes.wat.overlay.LayerOverlay;
import com.blockes.wat.settings.Settings;
import com.blockes.wat.settings.SettingsStore;
import com.blockes.wat.tray.TrayManager;
import com.blockes.wat.ui.MainView;
import com.blockes.wat.ui.Theme;
import com.blockes.wat.ui.ThemeManager;
import com.blockes.wat.ui.ThemePickerView;
import com.blockes.wat.ui.ThemeTransition;
import com.blockes.wat.watch.WindowWatcher;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.jnativehook.GlobalScreen;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
<<<<<<< Updated upstream
=======
import java.util.logging.Level;
import java.util.logging.Logger;
>>>>>>> Stashed changes

/** Главное JavaFX-приложение BlockesWAT — Blockes Windows Always Top. */
public final class App extends Application {

<<<<<<< Updated upstream
=======
    private static final Logger LOG = Logger.getLogger(App.class.getName());

>>>>>>> Stashed changes
    private WindowService service;
    private Settings settings;
    private SettingsStore store;
    private HotkeyManager hotkeys;
    private DragDetector dragDetector;
    private LayerOverlay overlay;
    private TrayManager tray;
    private WindowWatcher watcher;
    private MainView view;
    private Stage stage;

    private boolean hooksActive;
    private boolean dragListenersAdded;

    private static final int SINGLE_INSTANCE_PORT = 49789;
    private ServerSocket instanceLock;

    @Override
    public void start(Stage stage) {
        this.stage = stage;

        try {
            instanceLock = new ServerSocket(SINGLE_INSTANCE_PORT, 1, InetAddress.getByName("127.0.0.1"));
        } catch (IOException e) {
            Alert already = new Alert(Alert.AlertType.WARNING,
                    "BlockesWAT уже запущен — вторая копия не нужна.", ButtonType.OK);
            already.setHeaderText(null);
            already.setTitle("BlockesWAT");
            already.showAndWait();
            Platform.exit();
            return;
        }

        service = ServiceFactory.create();
        store = SettingsStore.inHome();
        settings = store.load();

        overlay = new LayerOverlay(service, settings);
        dragDetector = new DragDetector(service, overlay, settings);
<<<<<<< Updated upstream
        hotkeys = new HotkeyManager(settings, layer -> Platform.runLater(() -> {
            WindowInfo active = service.getActiveWindow();
            if (active != null && view != null) {
                view.setLayerFor(active, layer);
            }
        }));
=======
        hotkeys = new HotkeyManager(settings, layer -> {
            WindowInfo active = service.getActiveWindow();
            Platform.runLater(() -> {
                if (active != null && view != null) {
                    view.setLayerFor(active, layer);
                }
            });
        });
>>>>>>> Stashed changes

        stage.setTitle("BlockesWAT — Blockes Windows Always Top");
        stage.setMinWidth(640);
        stage.setMinHeight(360);

        if (settings.theme == null || settings.theme.isBlank()) {
            showThemePicker(stage);
        } else {
            launchMain(stage);
        }
    }

    private void showThemePicker(Stage stage) {
        ThemePickerView[] pickerRef = new ThemePickerView[1];
        
        ThemePickerView picker = new ThemePickerView(theme -> {
            settings.theme = theme.id();
            store.save(settings);
            launchMainWithTransition(stage, pickerRef[0]);
        });
        
        pickerRef[0] = picker;

        Scene scene = new Scene(picker.getRoot(), 860, 540);
        stage.setScene(scene);
        stage.show();
    }

<<<<<<< Updated upstream
    private void launchMainWithTransition(Stage stage, ThemePickerView picker) {
        view = new MainView(service, settings, this::onSettingsChanged, store::save);

        tray = new TrayManager(
                this::toggleMainWindow,
                this::shutdown,
                view::rows,
                row -> view.applyLayer(row, 0));
=======
    private void initMainWindow(Stage stage) {
        view = new MainView(service, settings, this::onSettingsChanged, store::save);

        tray = new TrayManager(
                new TrayManager.Callbacks() {
                    @Override public void toggleMainWindow() { App.this.toggleMainWindow(); }
                    @Override public void exit() { App.this.shutdown(); }
                    @Override public void unpin(long handle) {
                        Platform.runLater(() -> {
                            try { service.setLayer(new WindowInfo(handle, "", "", 0, 0, 0, 0, 0), Layers.NORMAL); } catch (Exception ignored) {}
                        });
                    }
                },
                service.getRegistry(),
                service);
>>>>>>> Stashed changes
        tray.start();

        watcher = new WindowWatcher(service, () -> settings.rules, () -> Platform.runLater(() -> {
            view.syncLayers();
<<<<<<< Updated upstream
            tray.refreshPinned(view.rows());
=======
            tray.refreshPinned();
>>>>>>> Stashed changes
        }));
        watcher.start();

        if (settings.overlayEnabled || settings.layerHotkeysEnabled) {
            startHooks();
        }

<<<<<<< Updated upstream
=======
        stage.setOnCloseRequest(e -> {
            if (tray.isAvailable()) {
                e.consume();
                stage.hide();
            } else {
                shutdown();
            }
        });
    }

    private void launchMainWithTransition(Stage stage, ThemePickerView picker) {
        initMainWindow(stage);

>>>>>>> Stashed changes
        StackPane container = new StackPane(picker.getRoot());
        Scene scene = new Scene(container, 860, 540);
        stage.setScene(scene);

        ThemeManager.apply(scene, settings.theme);

<<<<<<< Updated upstream
        stage.setOnCloseRequest(e -> {
            if (tray.isAvailable()) {
                e.consume();
                stage.hide();
            } else {
                shutdown();
            }
        });

=======
>>>>>>> Stashed changes
        ThemeTransition.slideToMain(container, picker.getRoot(), view.getRoot(), null);
    }

    private void launchMain(Stage stage) {
<<<<<<< Updated upstream
        view = new MainView(service, settings, this::onSettingsChanged, store::save);

        tray = new TrayManager(
                this::toggleMainWindow,
                this::shutdown,
                view::rows,
                row -> view.applyLayer(row, 0));
        tray.start();

        watcher = new WindowWatcher(service, () -> settings.rules, () -> Platform.runLater(() -> {
            view.syncLayers();
            tray.refreshPinned(view.rows());
        }));
        watcher.start();

        if (settings.overlayEnabled || settings.layerHotkeysEnabled) {
            startHooks();
        }
=======
        initMainWindow(stage);
>>>>>>> Stashed changes

        Scene scene = new Scene(view.getRoot(), 860, 540);
        ThemeManager.apply(scene, settings.theme);

        stage.setScene(scene);
<<<<<<< Updated upstream
        stage.setOnCloseRequest(e -> {
            if (tray.isAvailable()) {
                e.consume();
                stage.hide();
            } else {
                shutdown();
            }
        });
=======
>>>>>>> Stashed changes
        stage.show();
    }

    private void startHooks() {
        if (hooksActive) {
            return;
        }
        try {
            hotkeys.start();
            if (settings.overlayEnabled) {
                GlobalScreen.addNativeMouseListener(dragDetector);
                GlobalScreen.addNativeKeyListener(dragDetector);
                dragListenersAdded = true;
            }
            hooksActive = hotkeys.isRunning() || dragListenersAdded;
        } catch (Exception e) {
<<<<<<< Updated upstream
            System.err.println("Хуки ввода недоступны: " + e.getMessage());
=======
            LOG.log(Level.WARNING, "Хуки ввода недоступны: {0}", e.getMessage());
>>>>>>> Stashed changes
        }
    }

    private void stopHooks() {
        if (!hooksActive) {
            return;
        }
        if (dragListenersAdded) {
            try {
                GlobalScreen.removeNativeMouseListener(dragDetector);
            } catch (Exception ignored) {
            }
            try {
                GlobalScreen.removeNativeKeyListener(dragDetector);
            } catch (Exception ignored) {
            }
            dragListenersAdded = false;
        }
        hotkeys.stop();
        try {
            GlobalScreen.unregisterNativeHook();
        } catch (Exception ignored) {
        }
        hooksActive = false;
    }

    private void restartHooks() {
        stopHooks();
        if (settings.overlayEnabled || settings.layerHotkeysEnabled) {
            startHooks();
        }
    }

    /** Настройки сохранены: перезапустить хуки и переставить сайдбар без рестарта. */
    private void onSettingsChanged() {
        restartHooks();
        if (view != null) {
            view.applySidebarSide();
        }
    }

    private void toggleMainWindow() {
<<<<<<< Updated upstream
        if (stage.isShowing()) {
            stage.hide();
        } else {
            stage.show();
            stage.toFront();
        }
    }

    private void shutdown() {
        if (settings.resetLayersOnExit && view != null) {
            for (com.blockes.wat.ui.WindowRow row : view.rows()) {
                if (row.getLayer() > 0) {
                    try {
                        service.setLayer(row.info(), 0);
                    } catch (Exception ignored) {
                        // окно уже закрыто — нечего снимать
=======
        Platform.runLater(() -> {
            if (stage.isShowing()) {
                stage.hide();
            } else {
                stage.show();
                stage.toFront();
            }
        });
    }

    private void shutdown() {
        if (view != null) {
            for (com.blockes.wat.ui.WindowRow row : view.rows()) {
                if (row.getLayer() > 0) {
                    try {
                        service.setLayer(row.info(), Layers.NORMAL);
                    } catch (Exception ignored) {
>>>>>>> Stashed changes
                    }
                }
            }
        }
        if (watcher != null) {
            watcher.stop();
        }
        stopHooks();
        if (tray != null) {
            tray.stop();
        }
        store.save(settings);
        if (instanceLock != null) {
            try {
                instanceLock.close();
            } catch (IOException ignored) {
            }
        }
        Platform.exit();
    }
}
