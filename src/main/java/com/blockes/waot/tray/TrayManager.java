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

package com.blockes.waot.tray;

import com.blockes.waot.core.Layers;
import com.blockes.waot.core.PinRegistry;
import com.blockes.waot.core.WindowInfo;
import com.blockes.waot.core.WindowService;
import com.blockes.waot.i18n.I18nManager;
import javafx.application.Platform;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.MenuItem;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.PopupMenu;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;

/**
 * System tray manager for BlockesWAOT.
 *
 * <p>Draws a multi-resolution icon and builds a context menu listing
 * pinned windows grouped by layer. Shows a one-time balloon notification
 * when the first window is pinned.
 */
public final class TrayManager {

    private static final Logger LOG = Logger.getLogger(TrayManager.class.getName());

    private static final String APP_NAME       = "BlockesWAOT";
    private static final String ELLIPSIS       = "\u2026";

    private static final String NOTIFY_TITLE  = "BlockesWAOT";
    private static final int    NOTIFY_DELAY  = 1500;

    // -- Truncation -----------------------------------------------------------
    private static final int MAX_TITLE_LEN = 38;

    // -- State ----------------------------------------------------------------
    private final Callbacks callbacks;
    private final PinRegistry registry;
    private final WindowService service;

    private final AtomicBoolean startRequested = new AtomicBoolean();
    private volatile TrayIcon icon;
    private volatile boolean available;
    private boolean firstPinShown;
    private long lastToggleNanos;
    private volatile boolean pixelStyle;
    private volatile boolean quietMode;
    private final Map<Long, Integer> lastSnapshot = new ConcurrentHashMap<>();

    // =========================================================================
    // Public API
    // =========================================================================

    public interface Callbacks {
        void toggleMainWindow();
        void undoLastAction();
        void toggleQuietMode();
        void pinActiveWindow();
        void resetAllLayers();
        void exit();
        void unpin(long handle);
    }

    public TrayManager(Callbacks callbacks, PinRegistry registry, WindowService service) {
        this(callbacks, registry, service, false);
    }

    public TrayManager(Callbacks callbacks, PinRegistry registry, WindowService service, boolean pixelStyle) {
        this.callbacks = Objects.requireNonNull(callbacks);
        this.registry  = Objects.requireNonNull(registry);
        this.service   = Objects.requireNonNull(service);
        this.pixelStyle = pixelStyle;
    }

    public boolean isAvailable() {
        return available;
    }

    public void start() {
        if (!startRequested.compareAndSet(false, true)) return;
        available = false;
        if (!SystemTray.isSupported()) {
            startRequested.set(false);
            LOG.info(I18nManager.getString("tray.unsupported"));
            return;
        }
        SwingUtilities.invokeLater(() -> {
            if (!startRequested.get() || icon != null) return;
            try {
                java.awt.Toolkit.getDefaultToolkit();
                TrayIcon newIcon = new TrayIcon(renderIcon(32), APP_NAME);
                newIcon.setImageAutoSize(true);
                newIcon.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent event) {
                        if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 1) {
                            requestToggleMainWindow();
                        }
                    }
                });
                SystemTray tray = SystemTray.getSystemTray();
                icon = newIcon;
                tray.add(newIcon);
                if (!startRequested.get()) {
                    tray.remove(newIcon);
                    icon = null;
                    return;
                }
                available = true;
                refreshPinned();
            } catch (Exception e) {
                available = false;
                icon = null;
                startRequested.set(false);
                LOG.log(Level.WARNING, I18nManager.getString("tray.unavailable"), e);
            }
        });
    }

    private void requestToggleMainWindow() {
        long now = System.nanoTime();
        if (lastToggleNanos != 0 && now - lastToggleNanos < 350_000_000L) {
            return;
        }
        lastToggleNanos = now;
        Platform.runLater(callbacks::toggleMainWindow);
    }

    public void setPixelStyle(boolean pixelStyle) {
        this.pixelStyle = pixelStyle;
        SwingUtilities.invokeLater(() -> {
            if (icon != null) {
                icon.setImage(renderIcon(32));
                icon.setImageAutoSize(true);
            }
        });
    }

    public void setQuietMode(boolean quietMode) {
        this.quietMode = quietMode;
        SwingUtilities.invokeLater(() -> {
            if (icon != null) {
                buildMenu(collectEntries());
            }
        });
    }

    public void stop() {
        startRequested.set(false);
        available = false;
        if (icon == null) return;
        SwingUtilities.invokeLater(() -> {
            TrayIcon currentIcon = icon;
            if (currentIcon != null) {
                SystemTray.getSystemTray().remove(currentIcon);
                icon = null;
            }
            available = false;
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
        MenuItem undoItem = new MenuItem(t("main.undo"));
        undoItem.addActionListener(e -> Platform.runLater(callbacks::undoLastAction));
        menu.add(undoItem);
        MenuItem quietItem = new MenuItem(t(quietMode
            ? "tray.quietMode.resume" : "tray.quietMode.pause"));
        quietItem.addActionListener(e -> Platform.runLater(callbacks::toggleQuietMode));
        menu.add(quietItem);
        MenuItem pinActiveItem = new MenuItem(t("main.pinActive"));
        pinActiveItem.addActionListener(e -> Platform.runLater(callbacks::pinActiveWindow));
        menu.add(pinActiveItem);
        MenuItem resetLayersItem = new MenuItem(t("main.reset"));
        resetLayersItem.addActionListener(e -> Platform.runLater(callbacks::resetAllLayers));
        menu.add(resetLayersItem);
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
        if (quietMode) {
            firstPinShown = true;
            return;
        }
        firstPinShown = true;

        Thread notifyThread = new Thread(() -> {
            try {
                Thread.sleep(NOTIFY_DELAY);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                return;
            }
            SwingUtilities.invokeLater(() -> {
                if (icon != null && !quietMode) {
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
    * <p>Design: a dark rounded tile with two overlapping window outlines and
    * a bright title bar, matching the app's window-layering purpose.
     */
    private BufferedImage renderIcon(int size) {
        String resource = "/logo_clean.png";
        try (InputStream input = TrayManager.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Missing tray logo resource: " + resource);
            }
            BufferedImage source = ImageIO.read(input);
            if (source == null) {
                throw new IllegalStateException("Invalid tray logo resource: " + resource);
            }
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, pixelStyle
                    ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                    : RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, size, size, null);
            graphics.dispose();
            return image;
        } catch (IOException e) {
            throw new IllegalStateException("Could not load tray logo", e);
        }
    }

    // =========================================================================
    // Value type
    // =========================================================================

    private record PinnedEntry(long handle, int layer) {}
}
