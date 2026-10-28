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

package com.blockes.wat.tray;

import com.blockes.wat.core.Layers;
import com.blockes.wat.core.PinRegistry;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.blockes.wat.i18n.I18nManager;
import javafx.application.Platform;

import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * System tray manager for BlockesWAT.
 *
 * <p>Draws a multi-resolution icon and builds a context menu listing
 * pinned windows grouped by layer. Shows a one-time balloon notification
 * when the first window is pinned.
 */
public final class TrayManager {

    private static final Logger LOG = Logger.getLogger(TrayManager.class.getName());

    private static final String APP_NAME       = "BlockesWAT";
    private static final String ELLIPSIS       = "\u2026";

    private static final String NOTIFY_TITLE  = "BlockesWAT";
    private static final int    NOTIFY_DELAY  = 1500;

    // -- Truncation -----------------------------------------------------------
    private static final int MAX_TITLE_LEN = 38;

    // -- Icon palette ---------------------------------------------------------
    private static final Color CLR_BG_TOP   = new Color(0x2563EB);
    private static final Color CLR_BG_BOT   = new Color(0x1D4ED8);
    private static final Color CLR_SHADOW   = new Color(0, 0, 0, 55);
    private static final Color CLR_FG       = Color.WHITE;
    private static final Color CLR_BADGE_BG = new Color(0xEF4444);
    private static final Color CLR_BADGE_FG = Color.WHITE;

    // -- State ----------------------------------------------------------------
    private final Callbacks callbacks;
    private final PinRegistry registry;
    private final WindowService service;

    private TrayIcon icon;
    private boolean available;
    private boolean firstPinShown;
    private final Map<Long, Integer> lastSnapshot = new ConcurrentHashMap<>();

    // =========================================================================
    // Public API
    // =========================================================================

    public interface Callbacks {
        void toggleMainWindow();
        void exit();
        void unpin(long handle);
    }

    public TrayManager(Callbacks callbacks, PinRegistry registry, WindowService service) {
        this.callbacks = Objects.requireNonNull(callbacks);
        this.registry  = Objects.requireNonNull(registry);
        this.service   = Objects.requireNonNull(service);
    }

    public boolean isAvailable() {
        return available;
    }

    public void start() {
        if (icon != null) return;
        if (!SystemTray.isSupported()) {
            available = false;
            LOG.info(I18nManager.getString("tray.unsupported"));
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                java.awt.Toolkit.getDefaultToolkit();
                icon = new TrayIcon(renderIcon(32), APP_NAME);
                icon.setImageAutoSize(true);
                icon.addActionListener(e -> Platform.runLater(callbacks::toggleMainWindow));
                SystemTray.getSystemTray().add(icon);
                available = true;
                refreshPinned();
            } catch (Exception e) {
                available = false;
                icon = null;
                LOG.log(Level.WARNING, I18nManager.getString("tray.unavailable"), e);
            }
        });
    }

    public void stop() {
        if (icon == null) return;
        SwingUtilities.invokeLater(() -> {
            if (icon != null) {
                SystemTray.getSystemTray().remove(icon);
                icon = null;
                available = false;
            }
        });
    }

    /** Rebuilds the menu and tooltip when the PinRegistry changes. */
    public void refreshPinned() {
        if (icon == null || !available) return;

        List<PinnedEntry> entries = collectEntries();

        Map<Long, Integer> snap = new ConcurrentHashMap<>();
        for (PinnedEntry e : entries) snap.put(e.handle(), e.layer());
        if (snap.equals(lastSnapshot)) return;

        lastSnapshot.clear();
        lastSnapshot.putAll(snap);

        SwingUtilities.invokeLater(() -> {
            updateTooltip(entries.size());
            buildMenu(entries);
            maybeNotify(entries);
        });
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    private List<PinnedEntry> collectEntries() {
        List<PinnedEntry> list = new ArrayList<>();
        registry.forEach((handle, layer) -> {
            if (layer > Layers.NORMAL) list.add(new PinnedEntry(handle, layer));
        });
        // Sort: highest layer first, then by handle for stability
        list.sort(Comparator.comparingInt(PinnedEntry::layer).reversed()
                            .thenComparingLong(PinnedEntry::handle));
        return list;
    }

    private void updateTooltip(int count) {
        if (icon == null) return;
        String tip = count == 0
                ? APP_NAME
                : APP_NAME + " \u2014 " + count + "\u00a0\u0437\u0430\u043a\u0440\u0435\u043f\u043b\u0435\u043d\u043e";
        icon.setToolTip(tip);
    }

    private void buildMenu(List<PinnedEntry> entries) {
        if (icon == null) return;

        PopupMenu menu = new PopupMenu();

        // Header (disabled, acts as a title)
        MenuItem header = new MenuItem(t("tray.header"));
        header.setEnabled(false);
        menu.add(header);
        menu.addSeparator();

        // Toggle window visibility
        MenuItem toggleItem = new MenuItem(t("tray.toggle"));
        toggleItem.addActionListener(e -> Platform.runLater(callbacks::toggleMainWindow));
        menu.add(toggleItem);
        menu.addSeparator();

        // Pinned windows grouped by layer
        if (entries.isEmpty()) {
            MenuItem noneItem = new MenuItem(t("tray.nonePinned"));
            noneItem.setEnabled(false);
            menu.add(noneItem);
        } else {
            int prevLayer = -1;
            for (PinnedEntry entry : entries) {
                if (prevLayer != -1 && prevLayer != entry.layer()) {
                    menu.addSeparator();
                }
                prevLayer = entry.layer();

                String rawTitle = resolveTitle(entry.handle());
                String title = rawTitle.length() > MAX_TITLE_LEN
                        ? rawTitle.substring(0, MAX_TITLE_LEN) + ELLIPSIS
                        : rawTitle;

                String label = t("tray.window", entry.layer(), title);
                MenuItem item = new MenuItem(label);
                long handle = entry.handle();
                item.addActionListener(e -> Platform.runLater(() -> callbacks.unpin(handle)));
                menu.add(item);
            }
        }

        menu.addSeparator();

        // Exit
        MenuItem exitItem = new MenuItem(t("tray.exit"));
        exitItem.addActionListener(e -> Platform.runLater(callbacks::exit));
        menu.add(exitItem);

        icon.setPopupMenu(menu);
    }

    /** Shows a balloon notification the first time a window is pinned. */
    private void maybeNotify(List<PinnedEntry> entries) {
        if (firstPinShown || entries.isEmpty() || icon == null) return;
        firstPinShown = true;

        Thread notifyThread = new Thread(() -> {
            try {
                Thread.sleep(NOTIFY_DELAY);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                return;
            }
            SwingUtilities.invokeLater(() -> {
                if (icon != null) {
                    icon.displayMessage(NOTIFY_TITLE, t("tray.notification"), TrayIcon.MessageType.INFO);
                }
            });
        }, "tray-notify");
        notifyThread.setDaemon(true);
        notifyThread.start();
    }

    private String resolveTitle(long handle) {
        try {
            for (WindowInfo info : service.listWindows()) {
                if (info.getHandle() == handle) {
                    String t = info.getTitle();
                    return (t == null || t.isBlank()) ? hexHandle(handle) : t;
                }
            }
        } catch (Exception e) {
            LOG.log(Level.FINE, "\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u043f\u043e\u043b\u0443\u0447\u0438\u0442\u044c \u0437\u0430\u0433\u043e\u043b\u043e\u0432\u043e\u043a \u043e\u043a\u043d\u0430", e);
        }
        return hexHandle(handle);
    }

    private static String hexHandle(long handle) {
        return "0x" + Long.toHexString(handle).toUpperCase();
    }

    private static String t(String key, Object... args) {
        return I18nManager.format(key, args);
    }

    // =========================================================================
    // Icon rendering
    // =========================================================================

    /**
     * Renders a tray icon at the given pixel size.
     *
     * <p>Design: dark-blue rounded rectangle with a subtle drop-shadow,
     * white bold "W" centered, small red indicator dot in the bottom-right
     * corner (visible at 24px and above).
     */
    private static BufferedImage renderIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,     RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,        RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,   RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int pad = Math.max(1, size / 16);
        int arc = Math.max(3, size * 28 / 100);
        int bw  = size - pad * 2;
        int bh  = size - pad * 2;

        // Drop shadow (1px down)
        g.setColor(CLR_SHADOW);
        g.fillRoundRect(pad + 1, pad + 2, bw, bh, arc, arc);

        // Background gradient
        g.setPaint(new GradientPaint(pad, pad, CLR_BG_TOP, pad, pad + bh, CLR_BG_BOT));
        g.fillRoundRect(pad, pad, bw, bh, arc, arc);

        // "W" letter
        int fontSize = Math.max(7, size * 52 / 100);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        g.setColor(CLR_FG);
        FontMetrics fm = g.getFontMetrics();
        String text = "W";
        int tx = (size - fm.stringWidth(text)) / 2;
        int ty = (size - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);

        // Red indicator dot (bottom-right, only at 24px+)
        if (size >= 24) {
            int r    = Math.max(3, size / 6);
            int cx   = size - pad - r;
            int cy   = size - pad - r;
            g.setColor(CLR_BADGE_BG);
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            // White center dot
            int dot = Math.max(1, r / 2);
            g.setColor(CLR_BADGE_FG);
            g.fillOval(cx - dot, cy - dot, dot * 2, dot * 2);
        }

        g.dispose();
        return img;
    }

    // =========================================================================
    // Value type
    // =========================================================================

    private record PinnedEntry(long handle, int layer) {}
}
