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

package com.blockes.waot;

import com.blockes.waot.core.Layers;
import com.blockes.waot.core.ServiceFactory;
import com.blockes.waot.core.WindowInfo;
import com.blockes.waot.core.WindowService;
import com.blockes.waot.hotkeys.HotkeyManager;
import com.blockes.waot.i18n.I18nManager;
import com.blockes.waot.i18n.LanguageOption;
import com.blockes.waot.overlay.DragDetector;
import com.blockes.waot.overlay.LayerOverlay;
import com.blockes.waot.settings.Settings;
import com.blockes.waot.settings.SettingsStore;
import com.blockes.waot.settings.StartupManager;
import com.blockes.waot.tray.TrayManager;
import com.blockes.waot.ui.MainView;
import com.blockes.waot.ui.Theme;
import com.blockes.waot.ui.ThemeManager;
import com.blockes.waot.ui.ThemePickerView;
import com.blockes.waot.ui.ThemeTransition;
import com.blockes.waot.watch.WindowWatcher;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.jnativehook.GlobalScreen;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Главное JavaFX-приложение BlockesWAOT — Blockes Windows Always on Top. */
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
            already.setTitle("BlockesWAOT");
            already.showAndWait();
            Platform.exit();
            return;
        }

        service = ServiceFactory.create();
        store = SettingsStore.inHome();
        boolean firstRun = store.isFirstRun();
        settings = store.load();
        settings.launchAtStartup = StartupManager.isEnabled();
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
        applyWindowIcon();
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

        Scene scene = new Scene(picker.getRoot(), 900, 620);
        stage.setScene(scene);
        stage.show();
    }

    private void initMainWindow(Stage stage) {
        view = new MainView(service, settings, this::onSettingsChanged, store::save,
                this::reloadMainUi, store, this::applyRestoredSettings);

        tray = new TrayManager(
                new TrayManager.Callbacks() {
                    @Override public void toggleMainWindow() { App.this.toggleMainWindow(); }
                    @Override public void undoLastAction() {
                        if (view != null) {
                            view.undoLastAction();
                        }
                    }
                    @Override public void toggleQuietMode() {
                        if (view != null) {
                            view.setQuietMode(!settings.quietMode);
                        }
                    }
                    @Override public void pinActiveWindow() {
                        WindowInfo active = service.getActiveWindow();
                        if (active != null && view != null) {
                            view.setLayerFor(active, 1);
                        }
                    }
                    @Override public void resetAllLayers() {
                        if (view != null) {
                            view.resetAllLayers();
                        }
                    }
                    @Override public void exit() { App.this.shutdown(); }
                    @Override public void unpin(long handle) {
                        Platform.runLater(() -> {
                            view.setLayerFor(new WindowInfo(handle, "", "", 0, 0, 0, 0, 0), Layers.NORMAL);
                        });
                    }
                },
                service.getRegistry(),
                service,
                settings.pixelStyle);
        tray.start();

        watcher = new WindowWatcher(service, () -> settings.quietMode
            ? java.util.List.of() : settings.rules, () -> Platform.runLater(() -> {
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
        Scene scene = new Scene(container, 900, 620);
        stage.setScene(scene);

        ThemeManager.apply(scene, settings.theme, settings.pixelStyle);

        ThemeTransition.slideToMain(container, picker.getRoot(), view.getRoot(), null);
    }

    private void launchMain(Stage stage) {
        initMainWindow(stage);

        Scene scene = new Scene(view.getRoot(), 860, 540);
        ThemeManager.apply(scene, settings.theme, settings.pixelStyle);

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
        applyWindowIcon();
        if (tray != null) {
            tray.setPixelStyle(settings.pixelStyle);
            tray.setQuietMode(settings.quietMode);
        }
        if (view != null) {
            view.applySidebarSide();
            ThemeManager.setPixelStyle(view.getRoot().getScene(), settings.pixelStyle);
        }
    }

    private void applyWindowIcon() {
        String path = settings.pixelStyle ? "/pixel_logo.png" : "/logo.png";
        try (InputStream input = App.class.getResourceAsStream(path)) {
            if (input != null) {
                stage.getIcons().setAll(new Image(input));
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not load application icon: " + path, e);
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
        ThemeManager.apply(scene, settings.theme, settings.pixelStyle);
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
            for (com.blockes.waot.ui.WindowRow row : view.rows()) {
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
