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

package com.blockes.waot.settings;

import com.blockes.waot.Main;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.WinReg;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class StartupManager {

    private static final String RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run";
    private static final String REGISTRY_VALUE = "BlockesWAOT";
    private static final String DESKTOP_FILE = "com.blockeswaot.BlockesWAOT.desktop";
    private static final String LAUNCH_AGENT = "com.blockeswaot.BlockesWAOT.plist";

    private StartupManager() {
    }

    public static void setEnabled(boolean enabled) throws IOException {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            updateWindows(enabled);
        } else if (os.startsWith("mac")) {
            updateMacOs(enabled);
        } else if (os.startsWith("linux")) {
            updateLinux(enabled);
        } else {
            throw new IOException("Automatic startup is not supported on this operating system");
        }
    }

    public static boolean isEnabled() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.startsWith("windows")) {
                return Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, REGISTRY_VALUE);
            }
            if (os.startsWith("mac")) {
                return Files.exists(Path.of(System.getProperty("user.home"), "Library", "LaunchAgents", LAUNCH_AGENT));
            }
            if (os.startsWith("linux")) {
                return Files.exists(Path.of(System.getProperty("user.home"), ".config", "autostart", DESKTOP_FILE));
            }
        } catch (RuntimeException e) {
            return false;
        }
        return false;
    }

    private static void updateWindows(boolean enabled) throws IOException {
        try {
            if (enabled) {
                Path jar = applicationJar();
                Path launcher = windowsAppLauncher(jar);
                String command = launcher == null
                        ? quoteWindows(javaExecutable(true).toString()) + " -jar " + quoteWindows(jar.toString())
                        : quoteWindows(launcher.toString());
                Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, REGISTRY_VALUE, command);
            } else if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, RUN_KEY, REGISTRY_VALUE)) {
                Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, RUN_KEY, REGISTRY_VALUE);
            }
        } catch (RuntimeException e) {
            throw new IOException("Could not update the current-user startup registry value", e);
        }
    }

    private static Path windowsAppLauncher(Path jar) {
        Path appDirectory = jar.getParent();
        if (appDirectory == null || !"app".equalsIgnoreCase(appDirectory.getFileName().toString())) {
            return null;
        }
        Path appImage = appDirectory.getParent();
        if (appImage == null) {
            return null;
        }
        Path launcher = appImage.resolve("BlockesWAOT.exe");
        return Files.isRegularFile(launcher) ? launcher : null;
    }

    private static void updateLinux(boolean enabled) throws IOException {
        Path entry = Path.of(System.getProperty("user.home"), ".config", "autostart", DESKTOP_FILE);
        if (!enabled) {
            Files.deleteIfExists(entry);
            return;
        }
        Path java = javaExecutable(false);
        Path jar = applicationJar();
        String contents = "[Desktop Entry]\n"
                + "Type=Application\n"
                + "Name=BlockesWAOT\n"
                + "Comment=Manage window stacking layers\n"
                + "Exec=" + desktopEscape(java.toString()) + " -jar " + desktopEscape(jar.toString()) + "\n"
                + "Terminal=false\n"
                + "X-GNOME-Autostart-enabled=true\n";
        writePrivateFile(entry, contents);
    }

    private static void updateMacOs(boolean enabled) throws IOException {
        Path entry = Path.of(System.getProperty("user.home"), "Library", "LaunchAgents", LAUNCH_AGENT);
        if (!enabled) {
            Files.deleteIfExists(entry);
            return;
        }
        Path java = javaExecutable(false);
        Path jar = applicationJar();
        String contents = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<!DOCTYPE plist PUBLIC \"-//Apple//DTD PLIST 1.0//EN\" "
                + "\"http://www.apple.com/DTDs/PropertyList-1.0.dtd\">\n"
                + "<plist version=\"1.0\"><dict>\n"
                + "<key>Label</key><string>com.blockeswaot.BlockesWAOT</string>\n"
                + "<key>ProgramArguments</key><array><string>" + xmlEscape(java.toString())
                + "</string><string>-jar</string><string>" + xmlEscape(jar.toString()) + "</string></array>\n"
                + "<key>RunAtLoad</key><true/>\n"
                + "</dict></plist>\n";
        writePrivateFile(entry, contents);
    }

    private static Path applicationJar() throws IOException {
        try {
            Path location = Path.of(Main.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI()).toAbsolutePath().normalize();
            if (Files.isRegularFile(location) && location.getFileName().toString().endsWith(".jar")) {
                return location;
            }
            throw new IOException("Automatic startup requires the packaged BlockesWAOT JAR");
        } catch (URISyntaxException e) {
            throw new IOException("Could not resolve the application JAR location", e);
        }
    }

    private static Path javaExecutable(boolean windowsGui) {
        String executable = windowsGui ? "javaw.exe"
                : System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")
                ? "java.exe" : "java";
        return Path.of(System.getProperty("java.home"), "bin", executable).toAbsolutePath().normalize();
    }

    private static String quoteWindows(String value) {
        return "\"" + value.replace("\"", "\\\"") + "\"";
    }

    private static String desktopEscape(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("$", "\\$").replace("`", "\\`") + "\"";
    }

    private static String xmlEscape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    private static void writePrivateFile(Path file, String contents) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, contents);
    }
}
