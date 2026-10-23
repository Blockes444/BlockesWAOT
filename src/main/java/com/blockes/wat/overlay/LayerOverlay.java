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

package com.blockes.wat.overlay;

import com.blockes.wat.core.WindowGoneException;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
<<<<<<< Updated upstream
=======
import com.blockes.wat.hotkeys.HotkeyManager;
>>>>>>> Stashed changes
import com.blockes.wat.settings.Settings;
import com.blockes.wat.ui.Theme;
import com.blockes.wat.ui.ThemeManager;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.jnativehook.keyboard.NativeKeyEvent;

/** Прямоугольник с вводом слоя над панелью задач. */
public final class LayerOverlay {

<<<<<<< Updated upstream
=======
    private static final java.util.logging.Logger LOG =
            java.util.logging.Logger.getLogger(LayerOverlay.class.getName());
>>>>>>> Stashed changes
    private static final double WIDTH = 340;
    private static final double HEIGHT = 170;
    private static final double BOTTOM_MARGIN = 18;

    private final WindowService service;
    private final Settings settings;
    private final Stage stage;
    private final Rectangle bg = new Rectangle(WIDTH, HEIGHT);
    private final Label captionLabel = new Label("СЛОЙ");
    private final Label digitsLabel = new Label();
    private final Label titleLabel = new Label();
    private final Label hintLabel = new Label("Цифры — слой · Enter — применить · Esc — отмена");
    private final StringBuilder digits = new StringBuilder();
    private WindowInfo target;
    private Timeline showAnim;

    public LayerOverlay(WindowService service, Settings settings) {
        this.service = service;
        this.settings = settings;

        bg.setArcWidth(28);
        bg.setArcHeight(28);
        bg.setStrokeWidth(1.2);

        captionLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-letter-spacing: 4px;");
        digitsLabel.setStyle("-fx-font-size: 56px; -fx-font-weight: bold;");
        titleLabel.setStyle("-fx-font-size: 13px;");
        hintLabel.setStyle("-fx-font-size: 11px;");
        titleLabel.setMaxWidth(WIDTH - 56);
        titleLabel.setWrapText(true);

        VBox box = new VBox(2, captionLabel, digitsLabel, titleLabel, hintLabel);
        box.setStyle("-fx-alignment: center; -fx-padding: 14 20 12 20;");
        box.setSpacing(4);

        StackPane pane = new StackPane(bg, box);
        pane.setPickOnBounds(false);
        pane.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 28, 0.35, 0, 8);");

        Scene scene = new Scene(pane, WIDTH, HEIGHT);
        scene.setFill(Color.TRANSPARENT);

        stage = new Stage();
        stage.initStyle(StageStyle.TRANSPARENT);
        stage.setAlwaysOnTop(true);
        stage.setResizable(false);
        stage.setScene(scene);

        applyTheme(ThemeManager.current());
        ThemeManager.addListener(this::applyTheme);
    }

    private void applyTheme(Theme theme) {
        bg.setFill(theme.overlayBg());
        bg.setStroke(theme.overlayStroke());
        captionLabel.setTextFill(theme.overlayAccent());
        digitsLabel.setTextFill(theme.overlayDigits());
        titleLabel.setTextFill(theme.overlayTitle());
        hintLabel.setTextFill(theme.overlayHint());
    }

    public boolean isOpen() {
        return stage.isShowing();
    }

    public void show(WindowInfo window) {
        if (window == null) {
            return;
        }
        target = window;
        digits.setLength(0);
        titleLabel.setText(window.getTitle());
        updateDigits();
        positionAboveTaskbar();
        stage.show();
        // Pop-in: fade + scale from 0.92.
        var pane = stage.getScene().getRoot();
        pane.setOpacity(0);
        pane.setScaleX(0.92);
        pane.setScaleY(0.92);
        if (showAnim != null) {
            showAnim.stop();
        }
        showAnim = new Timeline(
                new KeyFrame(javafx.util.Duration.ZERO,
                        new KeyValue(pane.opacityProperty(), 0),
                        new KeyValue(pane.scaleXProperty(), 0.92),
                        new KeyValue(pane.scaleYProperty(), 0.92)),
                new KeyFrame(javafx.util.Duration.millis(180),
                        new KeyValue(pane.opacityProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(pane.scaleXProperty(), 1.0, Interpolator.EASE_OUT),
                        new KeyValue(pane.scaleYProperty(), 1.0, Interpolator.EASE_OUT)));
        showAnim.play();
    }

    public void hide() {
        var pane = stage.getScene() != null ? stage.getScene().getRoot() : null;
        if (pane != null && stage.isShowing()) {
            FadeTransition out = new FadeTransition(javafx.util.Duration.millis(120), pane);
            out.setFromValue(pane.getOpacity());
            out.setToValue(0);
            out.setOnFinished(e -> {
                stage.hide();
                pane.setOpacity(1);
            });
            out.play();
        } else {
            stage.hide();
        }
        target = null;
        digits.setLength(0);
    }

    public void onKey(int keyCode) {
        if (!isOpen()) {
            return;
        }
        if (keyCode == NativeKeyEvent.VC_ENTER) {
            apply();
        } else if (keyCode == NativeKeyEvent.VC_ESCAPE) {
            hide();
        } else if (keyCode == NativeKeyEvent.VC_BACKSPACE) {
            if (!digits.isEmpty()) {
                digits.deleteCharAt(digits.length() - 1);
                updateDigits();
            }
        } else {
<<<<<<< Updated upstream
            int digit = digitOf(keyCode);
=======
            int digit = parseDigitKey(keyCode);
>>>>>>> Stashed changes
            if (digit >= 0 && digits.length() < settings.overlayMaxDigits) {
                digits.append(digit);
                updateDigits();
            }
        }
    }

    private void apply() {
        if (target == null) {
            return;
        }
        int layer = 0;
        if (!digits.isEmpty()) {
            try {
                layer = Integer.parseInt(digits.toString());
            } catch (NumberFormatException ignored) {
                layer = 0;
            }
        }
        WindowInfo w = target;
        try {
            service.setLayer(w, layer);
        } catch (WindowGoneException e) {
<<<<<<< Updated upstream
            System.err.println("Оверлей: " + e.getMessage());
=======
            LOG.log(java.util.logging.Level.WARNING, "Оверлей: {0}", e.getMessage());
>>>>>>> Stashed changes
        }
        hide();
    }

    private void updateDigits() {
        digitsLabel.setText(digits.isEmpty() ? "0" : digits.toString());
    }

    private void positionAboveTaskbar() {
        Screen screen = Screen.getPrimary();
        Rectangle2D bounds = screen.getVisualBounds();
        double x = bounds.getMinX() + (bounds.getWidth() - WIDTH) / 2;
        double y = bounds.getMaxY() - HEIGHT - BOTTOM_MARGIN;
        stage.setX(x);
        stage.setY(y);
    }

<<<<<<< Updated upstream
    private int digitOf(int keyCode) {
        // JNativeHook отдаёт и верхний ряд, и нампад кодами VC_0..VC_9
        // (нампад отличается лишь keyLocation). Осторожно: это сканкоды,
        // VC_1..VC_9 идут подряд (2..10), а VC_0 = 11 отдельно.
=======
    public static int parseDigitKey(int keyCode) {
>>>>>>> Stashed changes
        if (keyCode == NativeKeyEvent.VC_0) {
            return 0;
        }
        if (keyCode >= NativeKeyEvent.VC_1 && keyCode <= NativeKeyEvent.VC_9) {
            return keyCode - NativeKeyEvent.VC_1 + 1;
        }
        return -1;
    }
}
