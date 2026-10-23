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

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
<<<<<<< Updated upstream
import javafx.scene.shape.Shape;
=======
>>>>>>> Stashed changes
import javafx.util.Duration;

/** Анимации смены темы и перехода с экрана выбора. */
public final class ThemeTransition {

    private ThemeTransition() {
    }

    /** Круговой wipe из центра: snapshot старой сцены, applyTheme, круг раскрывает новую. */
    public static void circularWipe(Scene scene, Runnable applyTheme, Runnable onFinished) {
        if (scene == null || scene.getRoot() == null) {
            if (applyTheme != null) {
                applyTheme.run();
            }
            if (onFinished != null) {
                onFinished.run();
            }
            return;
        }

        Node root = scene.getRoot();
        double w = Math.max(scene.getWidth(), 1);
        double h = Math.max(scene.getHeight(), 1);

        WritableImage snapshot = root.snapshot(null, null);
        ImageView oldView = new ImageView(snapshot);
        oldView.setFitWidth(w);
        oldView.setFitHeight(h);
        oldView.setPreserveRatio(false);

        if (applyTheme != null) {
            applyTheme.run();
        }

        StackPane overlay = new StackPane(oldView);
        overlay.setMouseTransparent(true);
        overlay.setPrefSize(w, h);
        overlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

<<<<<<< Updated upstream
        Rectangle full = new Rectangle(w, h);
        Circle hole = new Circle(w / 2, h / 2, 0);
        Shape mask = Shape.subtract(full, hole);
        oldView.setClip(mask);
=======
        Circle clipCircle = new Circle(w / 2, h / 2, 0);
        Rectangle full = new Rectangle(w, h);
        full.setClip(clipCircle);
        oldView.setClip(full);
>>>>>>> Stashed changes

        Pane host;
        if (root instanceof Pane pane) {
            host = pane;
            host.getChildren().add(overlay);
        } else {
            StackPane wrap = new StackPane(root, overlay);
            scene.setRoot(wrap);
            host = wrap;
        }

        double maxRadius = Math.hypot(w, h);
        Timeline timeline = new Timeline(
<<<<<<< Updated upstream
                new KeyFrame(Duration.ZERO, new KeyValue(hole.radiusProperty(), 0)),
                new KeyFrame(Duration.millis(420),
                        new KeyValue(hole.radiusProperty(), maxRadius, Interpolator.EASE_OUT)));
        hole.radiusProperty().addListener((obs, old, value) -> {
            Shape updated = Shape.subtract(new Rectangle(w, h),
                    new Circle(w / 2, h / 2, value.doubleValue()));
            oldView.setClip(updated);
        });
=======
                new KeyFrame(Duration.ZERO, new KeyValue(clipCircle.radiusProperty(), 0)),
                new KeyFrame(Duration.millis(420),
                        new KeyValue(clipCircle.radiusProperty(), maxRadius, Interpolator.EASE_OUT)));
>>>>>>> Stashed changes
        timeline.setOnFinished(e -> {
            host.getChildren().remove(overlay);
            if (onFinished != null) {
                onFinished.run();
            }
        });
        timeline.play();
    }

    /** Picker уезжает влево, main въезжает справа. */
    public static void slideToMain(StackPane host, Node picker, Node main, Runnable onFinished) {
        double w = host.getWidth();
        if (w <= 1 && host.getScene() != null && host.getScene().getWidth() > 1) {
            w = host.getScene().getWidth();
        }
        if (w <= 1) {
            w = 860;
        }

        // Ensure the host is laid out so translate animation is visible.
        host.applyCss();
        host.layout();

        main.setTranslateX(w);
        main.setOpacity(0);
        if (!host.getChildren().contains(main)) {
            host.getChildren().add(main);
        }

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(picker.translateXProperty(), 0),
                        new KeyValue(main.translateXProperty(), w),
                        new KeyValue(main.opacityProperty(), 0)),
                new KeyFrame(Duration.millis(480),
                        new KeyValue(picker.translateXProperty(), -w, Interpolator.EASE_BOTH),
                        new KeyValue(main.translateXProperty(), 0, Interpolator.EASE_BOTH),
                        new KeyValue(main.opacityProperty(), 1, Interpolator.EASE_OUT)));
        timeline.setOnFinished(e -> {
            host.getChildren().setAll(main);
            main.setTranslateX(0);
            main.setOpacity(1);
            if (onFinished != null) {
                onFinished.run();
            }
        });
        timeline.play();
    }

    /** Короткий fade для смены контента (таблица, статус). */
    public static void fadeIn(Node node, int millis) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(node.opacityProperty(), 0)),
                new KeyFrame(Duration.millis(millis),
                        new KeyValue(node.opacityProperty(), 1, Interpolator.EASE_OUT)));
        t.play();
    }
}
