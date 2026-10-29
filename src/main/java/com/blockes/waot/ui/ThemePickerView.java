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

import com.blockes.waot.i18n.I18nManager;
import com.blockes.waot.i18n.LanguageOption;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Stop;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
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
    private final Label progress;
    private final Label title;
    private final Label subtitle;
    private final Label languageLabel;
    private final Label selectionSummary;
    private final HBox languageRow;
    private final FlowPane cards = new FlowPane(12, 10);
    private final ComboBox<LanguageOption> languageBox = new ComboBox<>();
    private final Button backButton = new Button();
    private final Button nextButton = new Button();
    private final Button finishButton = new Button();
    private final HBox navigation = new HBox(10, backButton, nextButton, finishButton);
    private final Consumer<SetupSelection> onChosen;
    private LanguageOption selectedLanguage;
    private Theme selectedTheme = Theme.DARK;
    private boolean updatingLanguage;
    private boolean chosen;
    private int step = 1;
    private final Stop[] cachedStops = new Stop[3];

    public record SetupSelection(Theme theme, LanguageOption language) {
    }

    public ThemePickerView(LanguageOption initialLanguage, Consumer<SetupSelection> onChosen) {
        this.selectedLanguage = initialLanguage;
        this.onChosen = onChosen;
        root.setPrefSize(900, 620);
        root.setStyle("-fx-background-color: black;");
        updateBackground(0.5);

        balance.addListener((obs, old, value) -> updateBackground(value.doubleValue()));

        progress = new Label();
        progress.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #6d6690;");

        title = new Label(t("themePicker.title"));
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #3b2a6d;");

        subtitle = new Label(t("themePicker.subtitle"));
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #6d6690;");

        languageLabel = new Label(t("themePicker.language"));
        languageBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(LanguageOption option) {
                return option == null ? "" : option.displayName();
            }

            @Override
            public LanguageOption fromString(String value) {
                return languageBox.getItems().stream()
                        .filter(option -> option.displayName().equals(value))
                        .findFirst().orElse(null);
            }
        });
        languageBox.setPrefWidth(300);
        languageRow = new HBox(8, languageLabel, languageBox);
        languageRow.setAlignment(Pos.CENTER);
        selectionSummary = new Label();
        selectionSummary.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #3b2a6d;");
        cards.setAlignment(Pos.CENTER);
        cards.setPrefWrapLength(740);
        navigation.setAlignment(Pos.CENTER_RIGHT);
        backButton.setOnAction(e -> setStep(1));
        nextButton.setOnAction(e -> setStep(2));
        finishButton.setOnAction(e -> finish());

        container = new VBox(10, progress, title, subtitle, languageRow, cards, selectionSummary, navigation);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(24, 28, 24, 28));
        container.setMaxWidth(840);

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

        languageBox.valueProperty().addListener((obs, old, value) -> {
            if (updatingLanguage || value == null || value.id().equals(selectedLanguage.id())) {
                return;
            }
            selectedLanguage = value;
            I18nManager.initialize(value.locale());
            refreshLocalizedContent();
        });
        refreshLocalizedContent();

        root.setOnMouseEntered(e -> animateBalance(0.5));
        root.setOnMouseExited(e -> resumeDrift());

        startDrift();
    }

    private void refreshLocalizedContent() {
        title.setText(t(step == 1 ? "themePicker.languageStep" : "themePicker.themeStep"));
        subtitle.setText(t("themePicker.subtitle"));
        languageLabel.setText(t("themePicker.language"));
        backButton.setText(t("themePicker.back"));
        nextButton.setText(t("themePicker.next"));
        finishButton.setText(t("themePicker.finish"));
        String selectedId = selectedLanguage.id();
        List<LanguageOption> options = new ArrayList<>();
        options.add(new LanguageOption("auto", t("language.auto"),
                LanguageOption.forSystemLocale(java.util.Locale.getDefault()).locale()));
        options.addAll(LanguageOption.all());

        updatingLanguage = true;
        languageBox.getItems().setAll(options);
        selectedLanguage = options.stream()
                .filter(option -> option.id().equals(selectedId))
            .findFirst().orElse(options.get(0));
        languageBox.setValue(selectedLanguage);
        updatingLanguage = false;

        updateCards();
        updateStepView();
    }

    private void updateCards() {
        cards.getChildren().setAll(Theme.all().stream().map(this::previewCard).toList());
    }

    private VBox previewCard(Theme theme) {
        String bg = cssColor(theme.previewBg());
        String fg = cssColor(theme.previewFg());
        String accent = cssColor(theme.previewAccent());
        boolean selected = theme == selectedTheme;
        VBox mock = new VBox(6);
        mock.setPadding(new Insets(12));
        mock.setPrefWidth(164);
        mock.setStyle("-fx-background-color: " + bg + ";"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: " + accent + ";"
                + "-fx-border-radius: 12;"
                + "-fx-border-width: " + (selected ? 3 : 1) + ";"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.18), 12, 0.3, 0, 3);");
        Label row1 = new Label(t("themePicker.pinnedPreview"));
        Label row2 = new Label(t("themePicker.normalPreview"));
        row1.setStyle("-fx-text-fill: " + fg + "; -fx-font-weight: bold; -fx-font-size: 12px;");
        row2.setStyle("-fx-text-fill: " + fg + "; -fx-font-size: 12px; -fx-opacity: 0.7;");
        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + accent + "; -fx-font-size: 18px;");
        mock.getChildren().addAll(dot, row1, row2);

        Button pick = new Button(t("themePicker.choose", theme.displayName()));
        pick.setMaxWidth(Double.MAX_VALUE);
        pick.setOnAction(e -> selectTheme(theme));
        pick.setStyle("-fx-background-color: linear-gradient(to bottom, " + accent + ", " + accent + ");"
                + "-fx-text-fill: " + bg + "; -fx-font-weight: bold; -fx-font-size: 14px;"
                + "-fx-background-radius: 10; -fx-padding: 9 14 9 14; -fx-cursor: hand;"
                + "-fx-effect: dropshadow(gaussian, " + accent + ", 10, 0.35, 0, 2);");

        VBox card = new VBox(8, mock, pick);
        card.setPrefWidth(176);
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

    private void selectTheme(Theme theme) {
        selectedTheme = theme;
        updateCards();
        updateStepView();
    }

    private void setStep(int nextStep) {
        step = nextStep;
        updateStepView();
    }

    private void updateStepView() {
        progress.setText(step + "/2");
        boolean languageStep = step == 1;
        title.setText(t(languageStep ? "themePicker.languageStep" : "themePicker.themeStep"));
        languageRow.setVisible(languageStep);
        languageRow.setManaged(languageStep);
        cards.setVisible(!languageStep);
        cards.setManaged(!languageStep);
        selectionSummary.setVisible(!languageStep);
        selectionSummary.setManaged(!languageStep);
        backButton.setVisible(!languageStep);
        backButton.setManaged(!languageStep);
        nextButton.setVisible(languageStep);
        nextButton.setManaged(languageStep);
        finishButton.setVisible(!languageStep);
        finishButton.setManaged(!languageStep);
        selectionSummary.setText(t("themePicker.language") + " " + selectedLanguage.displayName()
                + "    ·    " + t("settings.theme") + " " + selectedTheme.displayName());
    }

    private void finish() {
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
                onChosen.accept(new SetupSelection(selectedTheme, selectedLanguage));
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

        cachedStops[0] = new Stop(0, left);
        cachedStops[1] = new Stop(0.5, Color.gray(0.5));
        cachedStops[2] = new Stop(1, right);

        javafx.scene.paint.RadialGradient gradient = new javafx.scene.paint.RadialGradient(
                0, 0, x1, y1, Math.max(root.getPrefWidth(), 860) * 0.8,
                false, javafx.scene.paint.CycleMethod.NO_CYCLE,
                cachedStops);

        root.setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, null)));
    }

    private static String t(String key, Object... args) {
        return I18nManager.format(key, args);
    }

    private static String cssColor(javafx.scene.paint.Color color) {
        return String.format("#%02x%02x%02x",
                Math.round((float) color.getRed() * 255),
                Math.round((float) color.getGreen() * 255),
                Math.round((float) color.getBlue() * 255));
    }
}
