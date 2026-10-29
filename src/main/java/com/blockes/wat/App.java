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

import com.blockes.wat.core.Layers;
import com.blockes.wat.core.ServiceFactory;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.blockes.wat.hotkeys.HotkeyManager;
import com.blockes.wat.i18n.I18nManager;
import com.blockes.wat.i18n.LanguageOption;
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
import java.util.logging.Level;
import java.util.logging.Logger;

/** Главное JavaFX-приложение BlockesWAT — Blockes Windows Always Top. */
public final class App extends Application {

    private static final Logger LOG = Logger.getLogger(App.class.getName());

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
                    I18nManager.getString("app.alreadyRunning"), ButtonType.OK);
            already.setHeaderText(null);
            already.setTitle("BlockesWAT");
            already.showAndWait();
            Platform.exit();
            return;
        }

        service = ServiceFactory.create();
        store = SettingsStore.inHome();
        boolean firstRun = store.isFirstRun();
        settings = store.load();
        var language = "auto".equals(settings.language)
                ? LanguageOption.forSystemLocale(java.util.Locale.getDefault())
                : LanguageOption.byId(settings.language);
        I18nManager.initialize(language.locale());
        if (store.wasRecoveredFromBackup()) {
            Alert recovered = new Alert(Alert.AlertType.WARNING,
                    I18nManager.getString("settings.persistence.recovered"), ButtonType.OK);
            recovered.setHeaderText(null);
            recovered.setTitle(I18nManager.getString("app.title"));
            recovered.showAndWait();
        }

        overlay = new LayerOverlay(service, settings);
        dragDetector = new DragDetector(service, overlay, settings);
        hotkeys = new HotkeyManager(settings, layer -> {
            WindowInfo active = service.getActiveWindow();
            Platform.runLater(() -> {
                if (active != null && view != null) {
                    view.setLayerFor(active, layer);
                }
            });
        });

        stage.setTitle(I18nManager.getString("app.title"));
        stage.setMinWidth(640);
        stage.setMinHeight(360);

        if (firstRun) {
            showThemePicker(stage);
        } else {
            launchMain(stage);
        }
    }

    private void showThemePicker(Stage stage) {
        ThemePickerView[] pickerRef = new ThemePickerView[1];
        LanguageOption selectedLanguage = "auto".equals(settings.language)
                ? new LanguageOption("auto", I18nManager.getString("language.auto"),
                        LanguageOption.forSystemLocale(java.util.Locale.getDefault()).locale())
                : LanguageOption.byId(settings.language);

        ThemePickerView picker = new ThemePickerView(selectedLanguage, selection -> {
            settings.theme = selection.theme().id();
            settings.language = selection.language().id();
            I18nManager.initialize(selection.language().locale());
            stage.setTitle(I18nManager.getString("app.title"));
            if (!store.save(settings)) {
                Alert saveError = new Alert(Alert.AlertType.ERROR,
                        I18nManager.getString("settings.persistence.error"), ButtonType.OK);
                saveError.setHeaderText(null);
                saveError.setTitle(I18nManager.getString("app.title"));
                saveError.showAndWait();
            }
            launchMainWithTransition(stage, pickerRef[0]);
        });
        
        pickerRef[0] = picker;

        Scene scene = new Scene(picker.getRoot(), 900, 720);
        stage.setScene(scene);
        stage.show();
    }

    private void initMainWindow(Stage stage) {
        view = new MainView(service, settings, this::onSettingsChanged, store::save,
                this::reloadMainUi, store, this::applyRestoredSettings);

        tray = new TrayManager(
                new TrayManager.Callbacks() {
                    @Override public void toggleMainWindow() { App.this.toggleMainWindow(); }
                    @Override public void exit() { App.this.shutdown(); }
                    @Override public void unpin(long handle) {
                        Platform.runLater(() -> {
                            view.setLayerFor(new WindowInfo(handle, "", "", 0, 0, 0, 0, 0), Layers.NORMAL);
                        });
                    }
                },
                service.getRegistry(),
                service);
        tray.start();

        watcher = new WindowWatcher(service, () -> settings.rules, () -> Platform.runLater(() -> {
            view.syncLayers();
            tray.refreshPinned();
        }));
        watcher.start();

        if (settings.overlayEnabled || settings.layerHotkeysEnabled) {
            startHooks();
        }

        stage.setOnCloseRequest(e -> {
            if (settings.closeToTray && tray.isAvailable()) {
                e.consume();
                stage.hide();
            } else {
                shutdown();
            }
        });
    }

    private void launchMainWithTransition(Stage stage, ThemePickerView picker) {
        initMainWindow(stage);

        StackPane container = new StackPane(picker.getRoot());
        Scene scene = new Scene(container, 900, 720);
        stage.setScene(scene);

        ThemeManager.apply(scene, settings.theme);

        ThemeTransition.slideToMain(container, picker.getRoot(), view.getRoot(), null);
    }

    private void launchMain(Stage stage) {
        initMainWindow(stage);

        Scene scene = new Scene(view.getRoot(), 860, 540);
        ThemeManager.apply(scene, settings.theme);

        stage.setScene(scene);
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
            LOG.log(Level.WARNING, I18nManager.getString("app.inputHooksUnavailable") + ": {0}", e.getMessage());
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

    private void reloadMainUi() {
        boolean wasShowing = stage.isShowing();
        if (watcher != null) {
            watcher.stop();
        }

        if (view != null) {
            view.stopAutoRefresh();
        }
        if (tray != null) {
            tray.stop();
        }
        stopHooks();
        var language = "auto".equals(settings.language)
                ? LanguageOption.forSystemLocale(java.util.Locale.getDefault())
                : LanguageOption.byId(settings.language);
        I18nManager.initialize(language.locale());
        initMainWindow(stage);
        Scene scene = new Scene(view.getRoot(), 860, 540);
        ThemeManager.apply(scene, settings.theme);
        stage.setTitle(I18nManager.getString("app.title"));
        stage.setScene(scene);
        if (wasShowing) {
            stage.show();
        }
    }

    private void applyRestoredSettings(Settings restored) {
        if (view != null) {
            view.cancelPendingSettingsSave();
        }
        settings.copyFrom(restored);
        reloadMainUi();
    }

    private void toggleMainWindow() {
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
            view.flushPendingSettingsSave();
        }
        if (settings.resetLayersOnExit && view != null) {
            for (com.blockes.wat.ui.WindowRow row : view.rows()) {
                if (row.getLayer() > 0) {
                    try {
                        service.setLayer(row.info(), Layers.NORMAL);
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        if (watcher != null) {
            watcher.stop();
        }
        if (view != null) {
            view.stopAutoRefresh();
        }
        stopHooks();
        if (dragDetector != null) {
            dragDetector.stop();
        }
        if (tray != null) {
            tray.stop();
        }
        if (service instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception e) {
                LOG.log(Level.WARNING, I18nManager.getString("app.platformCleanupFailed"), e);
            }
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
