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

package com.blockes.wat.core.windows;

import com.blockes.wat.core.Layers;
import com.blockes.wat.core.PinRegistry;
import com.blockes.wat.core.WindowGoneException;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.RECT;
import com.sun.jna.platform.win32.WinNT.HANDLE;
import com.sun.jna.platform.win32.WinUser.WNDENUMPROC;
import com.sun.jna.ptr.IntByReference;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/** Реализация через Win32 API (user32.dll). */
public final class WindowsService implements WindowService {

    // --- константы Win32 ---
    private static final int GW_OWNER = 4;
    private static final int GW_HWNDPREV = 3;
    private static final int GA_ROOT = 2;
    private static final int GWL_EXSTYLE = -20;
    private static final long WS_EX_TOPMOST = 0x00000008L;
    /** Служебные окна без панели задач (иконки в трее и т.п.). */
    private static final long WS_EX_TOOLWINDOW = 0x00000080L;
    /** Меньше этого размера в обоих измерениях окно считаем служебным. */
    private static final int MIN_MANAGEABLE_SIZE = 100;
    private static final int SWP_NOSIZE = 0x0001;
    private static final int SWP_NOMOVE = 0x0002;
    private static final int SWP_NOACTIVATE = 0x0010;
    private static final int MAX_TITLE = 1024;

    // createConstant() маршалится JNA как 32-бит: -1/-2 превращаются в битый
    // дескриптор на x64, и SetWindowPos падает с ERROR_INVALID_WINDOW_HANDLE.
    private static final HWND HWND_TOP = new HWND(new Pointer(0));
    private static final HWND HWND_TOPMOST = new HWND(new Pointer(-1));
    private static final HWND HWND_NOTOPMOST = new HWND(new Pointer(-2));

    private final PinRegistry registry = new PinRegistry();

    /** История исправлений: handle → моменты времени. Много исправлений подряд = окно борется с нами. */
    private final Map<Long, Deque<Long>> fightLog = new ConcurrentHashMap<>();

    /** Окна, которые упорно сами возвращают себе topmost: борьбу прекращаем, честно помечаем. */
    private final Set<Long> stubborn = ConcurrentHashMap.newKeySet();

    private static final int FIGHT_LIMIT = 5;
    private static final long FIGHT_WINDOW_MS = 5000;

    private static final int STUBBORN_WALK_LIMIT = 40;

    /** PID собственного процесса: своё окно в списке не показываем. */
    private static final long OWN_PID = ProcessHandle.current().pid();

    /** Окна Проводника (папки, рабочий стол, панель задач) обрабатываются отдельно — не показываем. */
    private static final String EXPLORER_PROCESS = "explorer.exe";

    private static final long SNAPSHOT_TTL_MS = 1000;
    private volatile Snapshot cache;

    private record Snapshot(long at, List<WindowInfo> windows) {
    }

    private List<WindowInfo> snapshot() {
        long now = System.currentTimeMillis();
        Snapshot s = cache;
        if (s == null || now - s.at > SNAPSHOT_TTL_MS) {
<<<<<<< Updated upstream
            s = new Snapshot(now, listWindows());
            cache = s;
=======
            synchronized (this) {
                s = cache;
                if (s == null || now - s.at > SNAPSHOT_TTL_MS) {
                    s = new Snapshot(now, listWindows());
                    cache = s;
                }
            }
>>>>>>> Stashed changes
        }
        return s.windows;
    }

    @Override
    public boolean isSupported() {
        return true;
    }

    @Override
    public String platformName() {
        return "Windows";
    }

    @Override
    public List<WindowInfo> listWindows() {
        List<WindowInfo> result = new ArrayList<>();
        WNDENUMPROC callback = (hwnd, lParam) -> {
            if (isEligible(hwnd)) {
                WindowInfo info = describe(hwnd);
                if (info != null) {
                    result.add(info);
                }
            }
            return true;
        };
        User32Ex.INSTANCE.EnumWindows(callback, null);
        result.sort(Comparator.comparing(WindowInfo::getTitle, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private boolean isEligible(HWND hwnd) {
        if (hwnd == null || !User32Ex.INSTANCE.IsWindow(hwnd)) {
            return false;
        }
        if (!User32Ex.INSTANCE.IsWindowVisible(hwnd)) {
            return false;
        }
        // «Призрачные» окна (скрыты DWM: другое виртуальное рабочее столы, зависшие UWP и т.п.)
        IntByReference cloaked = new IntByReference();
        if (DwmapiEx.INSTANCE.DwmGetWindowAttribute(hwnd, DwmapiEx.DWMWA_CLOAKED, cloaked.getPointer(), 4) == 0
                && cloaked.getValue() != 0) {
            return false;
        }
        IntByReference pidRef = new IntByReference();
        User32Ex.INSTANCE.GetWindowThreadProcessId(hwnd, pidRef);
        int pid = pidRef.getValue();
        if (pid == OWN_PID) {
            return false;
        }
        // Окна с владельцем (диалоги, меню) не включаем
        if (User32Ex.INSTANCE.GetWindow(hwnd, GW_OWNER) != null) {
            return false;
        }
        if (User32Ex.INSTANCE.GetWindowTextLengthW(hwnd) <= 0) {
            return false;
        }
        // Крошечные tool-окна (иконка Radmin VPN в трее и т.п.) — не управляемые окна
        long exStyle = User32Ex.INSTANCE.GetWindowLongPtrW(hwnd, GWL_EXSTYLE);
        RECT rc = new RECT();
        User32Ex.INSTANCE.GetWindowRect(hwnd, rc);
        int w = Math.max(0, rc.right - rc.left);
        int h = Math.max(0, rc.bottom - rc.top);
        if ((exStyle & WS_EX_TOOLWINDOW) != 0 && w < MIN_MANAGEABLE_SIZE && h < MIN_MANAGEABLE_SIZE) {
            return false;
        }
        if (pid > 0 && getProcessName(pid).equalsIgnoreCase(EXPLORER_PROCESS)) {
            return false;
        }
        return true;
    }

    private WindowInfo describe(HWND hwnd) {
        String title = getTitle(hwnd);
        if (title.isEmpty()) {
            return null;
        }
        IntByReference pidRef = new IntByReference();
        User32Ex.INSTANCE.GetWindowThreadProcessId(hwnd, pidRef);
        int pid = pidRef.getValue();
        String process = pid > 0 ? getProcessName(pid) : "";
        RECT rect = new RECT();
        User32Ex.INSTANCE.GetWindowRect(hwnd, rect);
        return new WindowInfo(
                Pointer.nativeValue(hwnd.getPointer()),
                title,
                process,
                pid,
                rect.left, rect.top,
                Math.max(0, rect.right - rect.left),
                Math.max(0, rect.bottom - rect.top));
    }

    private String getTitle(HWND hwnd) {
        int len = User32Ex.INSTANCE.GetWindowTextLengthW(hwnd);
        if (len <= 0) {
            return "";
        }
        char[] buf = new char[Math.min(len + 1, MAX_TITLE)];
        User32Ex.INSTANCE.GetWindowTextW(hwnd, buf, buf.length);
        return new String(buf).trim();
    }

    private String getProcessName(int pid) {
        HANDLE handle = Kernel32Ex.INSTANCE.OpenProcess(
                Kernel32Ex.PROCESS_QUERY_LIMITED_INFORMATION, false, pid);
        if (handle == null || handle.getPointer() == null) {
            return "";
        }
        try {
            char[] buf = new char[1024];
            IntByReference size = new IntByReference(buf.length);
            if (Kernel32Ex.INSTANCE.QueryFullProcessImageNameW(handle, 0, buf, size)) {
                String path = new String(buf, 0, size.getValue());
                return new File(path).getName();
            }
            return "";
        } finally {
            Kernel32Ex.INSTANCE.CloseHandle(handle);
        }
    }

    private Optional<WindowInfo> findInSnapshot(HWND hwnd) {
        if (hwnd == null) {
            return Optional.empty();
        }
        long handle = Pointer.nativeValue(hwnd.getPointer());
        return snapshot().stream()
                .filter(w -> w.getHandle() == handle)
                .findFirst();
    }

    @Override
    public WindowInfo getWindowAt(int x, int y) {
        HWND hwnd = User32Ex.INSTANCE.WindowFromPoint(x, y);
        if (hwnd == null) {
            return null;
        }
        // WindowFromPoint часто возвращает дочернее окно: поднимаемся к корню
        HWND root = User32Ex.INSTANCE.GetAncestor(hwnd, GA_ROOT);
        if (root != null) {
            hwnd = root;
        }
        // Диалоги с владельцем не в нашем списке: идём к владельцу
        HWND owner = User32Ex.INSTANCE.GetWindow(hwnd, GW_OWNER);
        while (owner != null) {
            hwnd = owner;
            owner = User32Ex.INSTANCE.GetWindow(hwnd, GW_OWNER);
        }
        return findInSnapshot(hwnd).orElse(null);
    }

    @Override
    public WindowInfo getActiveWindow() {
        return findInSnapshot(User32Ex.INSTANCE.GetForegroundWindow()).orElse(null);
    }

    @Override
    public void setLayer(WindowInfo window, int layer) {
        HWND hwnd = toHwnd(window);
        if (hwnd == null || !User32Ex.INSTANCE.IsWindow(hwnd)) {
            throw new WindowGoneException("Окно закрыто: " + window.getTitle());
        }
        // Явное действие пользователя — даём окну новый шанс
        stubborn.remove(window.getHandle());
        fightLog.remove(window.getHandle());

        if (layer <= Layers.NORMAL) {
            User32Ex.INSTANCE.SetWindowPos(hwnd, HWND_NOTOPMOST, 0, 0, 0, 0,
                    SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE);
            registry.set(window.getHandle(), Layers.NORMAL);
            return;
        }

        applyTopmost(hwnd, window.getHandle(), layer);
        registry.set(window.getHandle(), layer);
    }

    @Override
    public void enforceLayers() {
        for (Map.Entry<Long, Integer> e : registry.snapshot().entrySet()) {
            long handle = e.getKey();
            int layer = e.getValue();
            HWND hwnd = new HWND(new Pointer(handle));
            if (!User32Ex.INSTANCE.IsWindow(hwnd)) {
                registry.remove(handle);
                stubborn.remove(handle);
                fightLog.remove(handle);
                continue;
            }
            if (layer <= Layers.NORMAL) {
                // Приложения (игры) сами возвращают себе topmost — удерживаем слой 0
                if (isTopmost(hwnd) && !fightLimitReached(handle)) {
                    User32Ex.INSTANCE.SetWindowPos(hwnd, HWND_NOTOPMOST, 0, 0, 0, 0,
                            SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE);
                }
            } else if (!isTopmost(hwnd)) {
                if (!fightLimitReached(handle)) {
                    applyTopmost(hwnd, handle, layer);
                }
            } else if (stubbornAbove(hwnd)) {
                // Самнастойчивое окно перепрыгнуло выше нашего закреплённого — возвращаем
                User32Ex.INSTANCE.SetWindowPos(hwnd, HWND_TOPMOST, 0, 0, 0, 0,
                        SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE);
            }
        }
    }

    /** Есть ли «самнастойчивое» окно выше данного в topmost-ленте. */
    private boolean stubbornAbove(HWND hwnd) {
        if (stubborn.isEmpty()) {
            return false;
        }
        HWND prev = User32Ex.INSTANCE.GetWindow(hwnd, GW_HWNDPREV);
        for (int i = 0; i < STUBBORN_WALK_LIMIT && prev != null; i++) {
            long value = Pointer.nativeValue(prev.getPointer());
            if (stubborn.contains(value)) {
                return true;
            }
            prev = User32Ex.INSTANCE.GetWindow(prev, GW_HWNDPREV);
        }
        return false;
    }

    @Override
    public boolean isSelfTopmost(WindowInfo window) {
        HWND hwnd = toHwnd(window);
        if (hwnd == null || !User32Ex.INSTANCE.IsWindow(hwnd)) {
            return false;
        }
        return stubborn.contains(window.getHandle()) && isTopmost(hwnd);
    }

    private boolean isTopmost(HWND hwnd) {
        return (User32Ex.INSTANCE.GetWindowLongPtrW(hwnd, GWL_EXSTYLE) & WS_EX_TOPMOST) != 0;
    }

    /** Слишком частые исправления подряд — окно само настойчиво меняет состояние, прекращаем борьбу. */
    private boolean fightLimitReached(long handle) {
        if (stubborn.contains(handle)) {
            return true;
        }
        long now = System.currentTimeMillis();
        Deque<Long> log = fightLog.computeIfAbsent(handle, k -> new ConcurrentLinkedDeque<>());
        log.addLast(now);
        while (!log.isEmpty() && now - log.peekFirst() > FIGHT_WINDOW_MS) {
            log.pollFirst();
        }
        if (log.size() > FIGHT_LIMIT) {
            stubborn.add(handle);
            fightLog.remove(handle);
            return true;
        }
        return false;
    }

    /** Ставит окно в topmost-ленту ниже окна с ближайшим меньшим слоем. */
    private void applyTopmost(HWND hwnd, long handle, int layer) {
<<<<<<< Updated upstream
        HWND insertAfter = HWND_TOPMOST;
        long bestBelowLayer = -1;
        for (Map.Entry<Long, Integer> e : registry.snapshot().entrySet()) {
            if (e.getKey() == handle) {
                continue;
            }
            if (e.getValue() <= Layers.NORMAL || e.getValue() >= layer || e.getValue() <= bestBelowLayer) {
                continue;
            }
            if (User32Ex.INSTANCE.IsWindow(new HWND(new Pointer(e.getKey())))) {
                insertAfter = new HWND(new Pointer(e.getKey()));
                bestBelowLayer = e.getValue();
            }
        }
        User32Ex.INSTANCE.SetWindowPos(hwnd, insertAfter, 0, 0, 0, 0,
=======
        HWND[] insertAfter = {HWND_TOPMOST};
        long[] bestBelowLayer = {-1};
        registry.forEach((h, l) -> {
            if (h == handle) {
                return;
            }
            if (l <= Layers.NORMAL || l >= layer || l <= bestBelowLayer[0]) {
                return;
            }
            if (User32Ex.INSTANCE.IsWindow(new HWND(new Pointer(h)))) {
                insertAfter[0] = new HWND(new Pointer(h));
                bestBelowLayer[0] = l;
            }
        });
        User32Ex.INSTANCE.SetWindowPos(hwnd, insertAfter[0], 0, 0, 0, 0,
>>>>>>> Stashed changes
                SWP_NOMOVE | SWP_NOSIZE | SWP_NOACTIVATE);
    }

    @Override
    public int getLayer(WindowInfo window) {
        HWND hwnd = toHwnd(window);
        if (hwnd == null || !User32Ex.INSTANCE.IsWindow(hwnd)) {
            return Layers.NORMAL;
        }
        int registered = registry.get(window.getHandle());
        long exStyle = User32Ex.INSTANCE.GetWindowLongPtrW(hwnd, GWL_EXSTYLE);
        boolean topmost = (exStyle & WS_EX_TOPMOST) != 0;
        if (topmost) {
            return Math.max(registered, Layers.TOP);
        }
        return registered;
    }

<<<<<<< Updated upstream
=======
    @Override
    public PinRegistry getRegistry() {
        return registry;
    }

>>>>>>> Stashed changes
    private HWND toHwnd(WindowInfo window) {
        if (window == null) {
            return null;
        }
        return new HWND(new Pointer(window.getHandle()));
    }
}