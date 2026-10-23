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

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
<<<<<<< Updated upstream
=======
import javafx.scene.paint.Stop;
>>>>>>> Stashed changes
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * First-run theme picker: embedded gradient view with live preview cards.
 */
public final class ThemePickerView {

    private final StackPane root = new StackPane();
    private final DoubleProperty balance = new SimpleDoubleProperty(0.5);
    private Timeline drift;
    private Timeline hoverTween;
    private final VBox container;
    private boolean chosen;
<<<<<<< Updated upstream
=======
    private final Stop[] cachedStops = new Stop[3];
>>>>>>> Stashed changes

    public ThemePickerView(Consumer<Theme> onChosen) {
        root.setPrefSize(860, 540);
        root.setStyle("-fx-background-color: black;");
        updateBackground(0.5);

        balance.addListener((obs, old, value) -> updateBackground(value.doubleValue()));

        Label title = new Label("◉ BlockesWAT — выберите тему");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #3b2a6d;");

        Label subtitle = new Label("Тему можно сменить позже в разделе «Настройки»");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #6d6690;");

        HBox cards = new HBox(16,
                previewCard("Светлая", "#f4f1fb", "#1e1b2e", "#7c3aed",
                        () -> choose(Theme.LIGHT, onChosen)),
                previewCard("Тёмная", "#14101f", "#f1edfd", "#a78bfa",
                        () -> choose(Theme.DARK, onChosen)));
        cards.setAlignment(Pos.CENTER);

        container = new VBox(12, title, subtitle, cards);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(32));
        container.setMaxWidth(620);

        container.setStyle("-fx-background-color: white;"
                + "-fx-background-radius: 16;"
                + "-fx-border-color: #a78bfa;"
                + "-fx-border-radius: 16;"
                + "-fx-border-width: 2;"
                + "-fx-effect: dropshadow(gaussian, rgba(124,58,237,0.35), 24, 0.4, 0, 6);");

        // Entrance animation: cards fade + rise.
        container.setOpacity(0);
        container.setTranslateY(18);
        FadeTransition in = new FadeTransition(Duration.millis(380), container);
        in.setFromValue(0);
        in.setToValue(1);
        Timeline rise = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(container.translateYProperty(), 18)),
                new KeyFrame(Duration.millis(380),
                        new KeyValue(container.translateYProperty(), 0, Interpolator.EASE_OUT)));
        in.play();
        rise.play();

        root.getChildren().add(container);
        StackPane.setAlignment(container, Pos.CENTER);

        root.setOnMouseEntered(e -> animateBalance(0.5));
        root.setOnMouseExited(e -> resumeDrift());

        startDrift();
    }

    private VBox previewCard(String name, String bg, String fg, String accent, Runnable onPick) {
        VBox mock = new VBox(6);
        mock.setPadding(new Insets(12));
        mock.setPrefWidth(220);
        mock.setStyle("-fx-background-color: " + bg + ";"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: " + accent + ";"
                + "-fx-border-radius: 12;"
                + "-fx-border-width: 2;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 12, 0.3, 0, 3);");
        Label row1 = new Label("▭ Окно поверх всех · слой 1");
        Label row2 = new Label("▯ Обычное окно");
        row1.setStyle("-fx-text-fill: " + fg + "; -fx-font-weight: bold; -fx-font-size: 12px;");
        row2.setStyle("-fx-text-fill: " + fg + "; -fx-font-size: 12px; -fx-opacity: 0.7;");
        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 18px;");
        mock.getChildren().addAll(dot, row1, row2);

        Button pick = new Button("Выбрать: " + name);
        pick.setMaxWidth(Double.MAX_VALUE);
        pick.setOnAction(e -> onPick.run());
        pick.setStyle("-fx-background-color: linear-gradient(to bottom, #a78bfa, #7c3aed);"
                + "-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;"
                + "-fx-background-radius: 10; -fx-padding: 9 14 9 14; -fx-cursor: hand;"
                + "-fx-effect: dropshadow(gaussian, rgba(124,58,237,0.5), 10, 0.35, 0, 2);");

        VBox card = new VBox(10, mock, pick);
        card.setAlignment(Pos.CENTER);

        // Hover pulse on the mock window.
        card.setOnMouseEntered(e -> {
            Timeline t = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(mock.scaleXProperty(), mock.getScaleX()),
                            new KeyValue(mock.scaleYProperty(), mock.getScaleY())),
                    new KeyFrame(Duration.millis(160),
                            new KeyValue(mock.scaleXProperty(), 1.04, Interpolator.EASE_OUT),
                            new KeyValue(mock.scaleYProperty(), 1.04, Interpolator.EASE_OUT)));
            t.play();
        });
        card.setOnMouseExited(e -> {
            Timeline t = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(mock.scaleXProperty(), mock.getScaleX()),
                            new KeyValue(mock.scaleYProperty(), mock.getScaleY())),
                    new KeyFrame(Duration.millis(160),
                            new KeyValue(mock.scaleXProperty(), 1.0, Interpolator.EASE_OUT),
                            new KeyValue(mock.scaleYProperty(), 1.0, Interpolator.EASE_OUT)));
            t.play();
        });
        return card;
    }

    public StackPane getRoot() {
        return root;
    }

    private void choose(Theme theme, Consumer<Theme> onChosen) {
        if (chosen) {
            return;
        }
        chosen = true;
        stopAnimations();
        // Quick fade-out, then hand over to App which slides to main view.
        FadeTransition out = new FadeTransition(Duration.millis(220), container);
        out.setFromValue(1);
        out.setToValue(0);
        out.setOnFinished(e -> {
            if (onChosen != null) {
                onChosen.accept(theme);
            }
        });
        out.play();
    }

    private void startDrift() {
        stopHover();
        drift = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(balance, 0.0)),
                new KeyFrame(Duration.seconds(8), new KeyValue(balance, 1.0, Interpolator.LINEAR)),
                new KeyFrame(Duration.seconds(16), new KeyValue(balance, 0.0, Interpolator.LINEAR)));
        drift.setCycleCount(Animation.INDEFINITE);
        drift.play();
    }

    private void resumeDrift() {
        if (chosen) {
            return;
        }
        startDrift();
    }

    private void animateBalance(double target) {
        if (chosen) {
            return;
        }
        if (drift != null) {
            drift.stop();
        }
        stopHover();
        hoverTween = new Timeline(
                new KeyFrame(Duration.millis(300),
                        new KeyValue(balance, target, Interpolator.LINEAR)));
        hoverTween.play();
    }

    private void stopHover() {
        if (hoverTween != null) {
            hoverTween.stop();
            hoverTween = null;
        }
    }

    private void stopAnimations() {
        if (drift != null) {
            drift.stop();
        }
        stopHover();
    }

    private void updateBackground(double t) {
        double clamped = Math.max(0, Math.min(1, t));
        double intensity = 0.9;

        Color left = Color.BLACK.interpolate(Color.WHITE, (1.0 - clamped) * intensity);
        Color right = Color.BLACK.interpolate(Color.WHITE, clamped * intensity);

        double x1 = clamped * Math.max(root.getPrefWidth(), 860);
        double y1 = Math.max(root.getPrefHeight(), 540) / 2;

<<<<<<< Updated upstream
        javafx.scene.paint.RadialGradient gradient = new javafx.scene.paint.RadialGradient(
                0, 0, x1, y1, Math.max(root.getPrefWidth(), 860) * 0.8,
                false, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0, left),
                new javafx.scene.paint.Stop(0.5, Color.gray(0.5)),
                new javafx.scene.paint.Stop(1, right));
=======
        cachedStops[0] = new Stop(0, left);
        cachedStops[1] = new Stop(0.5, Color.gray(0.5));
        cachedStops[2] = new Stop(1, right);

        javafx.scene.paint.RadialGradient gradient = new javafx.scene.paint.RadialGradient(
                0, 0, x1, y1, Math.max(root.getPrefWidth(), 860) * 0.8,
                false, javafx.scene.paint.CycleMethod.NO_CYCLE,
                cachedStops);
>>>>>>> Stashed changes

        root.setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, null)));
    }
}
