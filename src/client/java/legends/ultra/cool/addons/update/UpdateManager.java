package legends.ultra.cool.addons.update;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import legends.ultra.cool.addons.LegendsAddon;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class UpdateManager {
    private static final String MANIFEST_URL =
            "https://raw.githubusercontent.com/ChrisDuss/legends-addon-1.21.11/main/update-26.2.json";
    private static final String MOD_JAR_PREFIX = "legends-addon";
    private static final Pattern SHA256_PATTERN = Pattern.compile("^[a-fA-F0-9]{64}$");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private static volatile State state = State.NOT_CHECKED;
    private static volatile UpdateManifest availableManifest;
    private static volatile String statusMessage = "Not checked";

    private UpdateManager() {
    }

    public static void init() {
        checkForUpdates();
    }

    public static void checkForUpdates() {
        if (state == State.CHECKING || state == State.DOWNLOADING) {
            return;
        }

        state = State.CHECKING;
        statusMessage = "Checking for updates";

        HttpRequest request = HttpRequest.newBuilder(URI.create(MANIFEST_URL))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        HTTP_CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(UpdateManager::handleManifestResponse)
                .exceptionally(throwable -> {
                    failCheck("Could not check for updates", throwable);
                    return null;
                });
    }

    public static Component getButtonText() {
        return switch (state) {
            case NOT_CHECKED -> Component.literal("Legends Addon: Check update");
            case CHECKING -> Component.literal("Legends Addon: Checking...");
            case UP_TO_DATE -> Component.literal("Legends Addon: Up to date");
            case AVAILABLE -> Component.literal("Update Legends Addon");
            case FAILED -> Component.literal("Legends Addon: Retry update check");
            case DOWNLOADING -> Component.literal("Legends Addon: Updating...");
            case INSTALLED -> Component.literal("Legends Addon: Restart required");
            case INSTALL_FAILED -> Component.literal("Legends Addon: Retry update");
        };
    }

    public static boolean isButtonActive() {
        return state == State.NOT_CHECKED
                || state == State.AVAILABLE
                || state == State.FAILED
                || state == State.INSTALL_FAILED;
    }

    public static boolean canDownloadUpdate() {
        return (state == State.AVAILABLE || state == State.INSTALL_FAILED) && availableManifest != null;
    }

    public static UpdateManifest getAvailableManifest() {
        return availableManifest;
    }

    public static String getInstalledVersion() {
        return FabricLoader.getInstance()
                .getModContainer(LegendsAddon.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("0.0.0");
    }

    public static String getStatusMessage() {
        return statusMessage;
    }

    public static void downloadAndInstall(Minecraft client) {
        UpdateManifest manifest = availableManifest;
        if (manifest == null || state == State.DOWNLOADING) {
            return;
        }

        String downloadUrl = safeTrim(manifest.downloadUrl());
        if (downloadUrl.isBlank()) {
            failInstall(client, "Release is missing a download URL", null);
            return;
        }

        state = State.DOWNLOADING;
        statusMessage = "Downloading " + manifest.version();

        HttpRequest request = HttpRequest.newBuilder(URI.create(downloadUrl))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/java-archive,application/octet-stream,*/*")
                .GET()
                .build();

        HTTP_CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
                .thenAccept(response -> {
                    try {
                        if (response.statusCode() < 200 || response.statusCode() >= 300) {
                            throw new IOException("Download failed with HTTP " + response.statusCode() + " for " + downloadUrl);
                        }
                        boolean deferredInstall = installDownloadedJar(manifest, response.body());
                        state = State.INSTALLED;
                        statusMessage = deferredInstall
                                ? "Downloaded " + manifest.version() + ". Close and reopen Minecraft."
                                : "Installed " + manifest.version() + ". Restart Minecraft.";
                        showToast(
                                client,
                                "Legends Addon updated",
                                deferredInstall ? "Close Minecraft to finish." : "Restart Minecraft to finish."
                        );
                    } catch (Exception exception) {
                        failInstall(client, "Could not install update", exception);
                    }
                })
                .exceptionally(throwable -> {
                    failInstall(client, "Could not download update", throwable);
                    return null;
                });
    }

    public static void openReleasePage() {
        UpdateManifest manifest = availableManifest;
        String url = manifest == null ? "" : safeTrim(manifest.releasePage());
        if (url.isBlank()) {
            url = "https://github.com/ChrisDuss/legends-addon-1.21.11/releases";
        }
        Util.getPlatform().openUri(url);
    }

    private static void handleManifestResponse(HttpResponse<String> response) {
        try {
            if (response.statusCode() == 404) {
                availableManifest = null;
                state = State.UP_TO_DATE;
                statusMessage = "No update published for Minecraft 26.2";
                return;
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IOException("Update manifest failed with HTTP " + response.statusCode());
            }

            UpdateManifest manifest = parseManifest(response.body());
            String manifestMinecraftVersion = safeTrim(manifest.minecraftVersion());
            String currentMinecraftVersion = FabricLoader.getInstance().getRawGameVersion();
            if (!manifestMinecraftVersion.isBlank() && !manifestMinecraftVersion.equals(currentMinecraftVersion)) {
                availableManifest = null;
                state = State.UP_TO_DATE;
                statusMessage = "No update for Minecraft " + currentMinecraftVersion;
                return;
            }

            if (isRemoteVersionNewer(manifest.version())) {
                validateUpdateManifest(manifest);
                availableManifest = manifest;
                state = State.AVAILABLE;
                statusMessage = "Update " + manifest.version() + " available";
            } else {
                availableManifest = null;
                state = State.UP_TO_DATE;
                statusMessage = "Up to date";
            }
        } catch (Exception exception) {
            failCheck("Could not read update manifest", exception);
        }
    }

    private static void validateUpdateManifest(UpdateManifest manifest) throws IOException {
        String downloadUrl = safeTrim(manifest.downloadUrl());
        if (downloadUrl.isBlank()) {
            throw new IOException("Update manifest is missing a download URL");
        }

        String sha256 = safeTrim(manifest.sha256());
        if (!isValidSha256(sha256)) {
            throw new IOException("Update manifest is missing a valid SHA-256");
        }
    }

    private static UpdateManifest parseManifest(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        return new UpdateManifest(
                getString(root, "version"),
                getString(root, "minecraftVersion"),
                getString(root, "jarName"),
                getString(root, "downloadUrl"),
                getString(root, "sha256"),
                getString(root, "releasePage")
        );
    }

    private static String getString(JsonObject root, String key) {
        if (!root.has(key) || root.get(key).isJsonNull()) {
            return "";
        }
        return root.get(key).getAsString();
    }

    private static boolean isRemoteVersionNewer(String remoteVersion) throws VersionParsingException {
        String remote = safeTrim(remoteVersion);
        if (remote.isBlank()) {
            return false;
        }

        String installed = getInstalledVersion();
        try {
            return Version.parse(remote).compareTo(Version.parse(installed)) > 0;
        } catch (VersionParsingException exception) {
            return compareLooseVersions(remote, installed) > 0;
        }
    }

    private static int compareLooseVersions(String left, String right) {
        String[] leftParts = normalizeVersion(left).split("\\.");
        String[] rightParts = normalizeVersion(right).split("\\.");
        int count = Math.max(leftParts.length, rightParts.length);
        for (int index = 0; index < count; index++) {
            int leftValue = index < leftParts.length ? parseVersionPart(leftParts[index]) : 0;
            int rightValue = index < rightParts.length ? parseVersionPart(rightParts[index]) : 0;
            if (leftValue != rightValue) {
                return Integer.compare(leftValue, rightValue);
            }
        }
        return 0;
    }

    private static String normalizeVersion(String version) {
        String normalized = version.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("v")) {
            normalized = normalized.substring(1);
        }
        return normalized.replaceAll("[^0-9]+", ".");
    }

    private static int parseVersionPart(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static boolean installDownloadedJar(UpdateManifest manifest, byte[] jarBytes) throws IOException {
        String jarName = safeJarName(manifest.jarName());
        verifySha256(manifest, jarBytes);

        Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods");
        Files.createDirectories(modsDir);

        Path target = modsDir.resolve(jarName);
        Path temp = modsDir.resolve(jarName + ".tmp");
        Files.write(temp, jarBytes);

        List<MovedJar> movedJars = new ArrayList<>();
        try {
            for (Path oldJar : findActiveAddonJars(modsDir)) {
                Path disabledPath = nextDisabledPath(oldJar);
                Files.move(oldJar, disabledPath, StandardCopyOption.REPLACE_EXISTING);
                movedJars.add(new MovedJar(oldJar, disabledPath));
            }

            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            deleteMovedJars(movedJars);
            return false;
        } catch (IOException exception) {
            rollbackMovedJars(movedJars);
            Files.deleteIfExists(temp);
            if (isLikelyFileLock(exception)) {
                stageDeferredInstall(jarBytes, modsDir, target);
                return true;
            }
            throw exception;
        }
    }

    private static String safeJarName(String jarName) throws IOException {
        String safeName = safeTrim(jarName);
        if (safeName.isBlank() || !safeName.endsWith(".jar")) {
            throw new IOException("Manifest jarName must end with .jar");
        }

        Path fileName = Path.of(safeName).getFileName();
        if (fileName == null || !fileName.toString().equals(safeName)) {
            throw new IOException("Manifest jarName must be a plain file name");
        }
        return safeName;
    }

    private static void verifySha256(UpdateManifest manifest, byte[] jarBytes) throws IOException {
        String expected = safeTrim(manifest.sha256()).toLowerCase(Locale.ROOT);
        if (!isValidSha256(expected)) {
            throw new IOException("Update manifest is missing a valid SHA-256");
        }

        String actual;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            actual = HexFormat.of().formatHex(digest.digest(jarBytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IOException("SHA-256 is not available", exception);
        }

        if (!actual.equals(expected)) {
            throw new IOException("Downloaded jar SHA-256 did not match manifest. Expected " + expected + " but got " + actual);
        }
    }

    private static boolean isValidSha256(String value) {
        return value != null && SHA256_PATTERN.matcher(value.trim()).matches();
    }

    private static void stageDeferredInstall(byte[] jarBytes, Path modsDir, Path target) throws IOException {
        Path stagingDir = modsDir.resolve(".legends-addon-update");
        Files.createDirectories(stagingDir);

        Path stagedJar = stagingDir.resolve(target.getFileName().toString());
        Files.write(stagedJar, jarBytes);

        List<MovedJar> jarsToMove = new ArrayList<>();
        for (Path oldJar : findActiveAddonJars(modsDir)) {
            jarsToMove.add(new MovedJar(oldJar, nextDisabledPath(oldJar)));
        }

        Path script = createDeferredInstallScript(stagingDir, stagedJar, target, jarsToMove);
        launchDeferredInstallScript(script);
    }

    private static Path createDeferredInstallScript(
            Path stagingDir,
            Path stagedJar,
            Path target,
            List<MovedJar> jarsToMove
    ) throws IOException {
        boolean windows = isWindows();
        Path script = stagingDir.resolve(windows ? "apply-legends-addon-update.cmd" : "apply-legends-addon-update.sh");
        StringBuilder builder = new StringBuilder();
        long currentPid = ProcessHandle.current().pid();

        if (windows) {
            builder.append("@echo off\r\n");
            builder.append("setlocal\r\n");
            builder.append(":wait\r\n");
            builder.append("tasklist /FI \"PID eq ").append(currentPid).append("\" /FO CSV 2>NUL | findstr /C:\"")
                    .append(currentPid).append("\" >NUL\r\n");
            builder.append("if not errorlevel 1 (\r\n");
            builder.append("  timeout /T 1 /NOBREAK >NUL\r\n");
            builder.append("  goto wait\r\n");
            builder.append(")\r\n");
            for (MovedJar movedJar : jarsToMove) {
                builder.append("move /Y ").append(quoteWindowsPath(movedJar.originalPath())).append(' ')
                        .append(quoteWindowsPath(movedJar.disabledPath())).append(" >NUL\r\n");
                builder.append("if errorlevel 1 exit /B 1\r\n");
            }
            builder.append("move /Y ").append(quoteWindowsPath(stagedJar)).append(' ')
                    .append(quoteWindowsPath(target)).append(" >NUL\r\n");
            builder.append("if errorlevel 1 exit /B 1\r\n");
            for (MovedJar movedJar : jarsToMove) {
                builder.append("del /F /Q ").append(quoteWindowsPath(movedJar.disabledPath()))
                        .append(" >NUL 2>NUL\r\n");
            }
            builder.append("rmdir /S /Q ").append(quoteWindowsPath(stagingDir)).append(" >NUL 2>NUL\r\n");
        } else {
            builder.append("#!/bin/sh\n");
            builder.append("while kill -0 ").append(currentPid).append(" 2>/dev/null; do\n");
            builder.append("  sleep 1\n");
            builder.append("done\n");
            for (MovedJar movedJar : jarsToMove) {
                builder.append("mv -f ").append(quoteShellPath(movedJar.originalPath())).append(' ')
                        .append(quoteShellPath(movedJar.disabledPath())).append(" || exit 1\n");
            }
            builder.append("mv -f ").append(quoteShellPath(stagedJar)).append(' ')
                    .append(quoteShellPath(target)).append(" || exit 1\n");
            for (MovedJar movedJar : jarsToMove) {
                builder.append("rm -f ").append(quoteShellPath(movedJar.disabledPath())).append("\n");
            }
            builder.append("rm -rf ").append(quoteShellPath(stagingDir)).append("\n");
        }

        Files.writeString(script, builder.toString(), StandardCharsets.UTF_8);
        if (!windows) {
            script.toFile().setExecutable(true);
        }
        return script;
    }

    private static void launchDeferredInstallScript(Path script) throws IOException {
        if (isWindows()) {
            new ProcessBuilder("cmd.exe", "/c", "start", "\"\"", "/min", script.toAbsolutePath().toString()).start();
            return;
        }
        new ProcessBuilder("sh", script.toAbsolutePath().toString()).start();
    }

    private static boolean isLikelyFileLock(IOException exception) {
        if (!isWindows()) {
            return false;
        }

        String message = exception.getMessage();
        return message != null && message.toLowerCase(Locale.ROOT).contains("process");
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    private static String quoteWindowsPath(Path path) {
        return "\"" + path.toAbsolutePath().toString().replace("\"", "\\\"") + "\"";
    }

    private static String quoteShellPath(Path path) {
        return "'" + path.toAbsolutePath().toString().replace("'", "'\"'\"'") + "'";
    }

    private static List<Path> findActiveAddonJars(Path modsDir) throws IOException {
        List<Path> jars = new ArrayList<>();
        if (!Files.isDirectory(modsDir)) {
            return jars;
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, MOD_JAR_PREFIX + "*.jar")) {
            for (Path path : stream) {
                if (!Files.isRegularFile(path)) {
                    continue;
                }
                jars.add(path);
            }
        }
        return jars;
    }

    private static Path nextDisabledPath(Path jarPath) {
        Path disabledPath = jarPath.resolveSibling(jarPath.getFileName() + ".disabled");
        int suffix = 1;
        while (Files.exists(disabledPath)) {
            disabledPath = jarPath.resolveSibling(jarPath.getFileName() + ".disabled." + suffix);
            suffix++;
        }
        return disabledPath;
    }

    private static void deleteMovedJars(List<MovedJar> movedJars) {
        for (MovedJar movedJar : movedJars) {
            try {
                Files.deleteIfExists(movedJar.disabledPath());
            } catch (IOException exception) {
                LegendsAddon.LOGGER.warn("Could not delete disabled mod jar {}", movedJar.disabledPath(), exception);
            }
        }
    }

    private static void rollbackMovedJars(List<MovedJar> movedJars) {
        for (int index = movedJars.size() - 1; index >= 0; index--) {
            MovedJar movedJar = movedJars.get(index);
            try {
                if (Files.exists(movedJar.disabledPath())) {
                    Files.move(movedJar.disabledPath(), movedJar.originalPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException exception) {
                LegendsAddon.LOGGER.warn("Could not restore disabled mod jar {}", movedJar.originalPath(), exception);
            }
        }
    }

    private static void failCheck(String message, Throwable throwable) {
        availableManifest = null;
        state = State.FAILED;
        statusMessage = message;
        LegendsAddon.LOGGER.warn(message, throwable);
    }

    private static void failInstall(Minecraft client, String message, Throwable throwable) {
        state = State.INSTALL_FAILED;
        String detail = throwable == null ? "" : safeTrim(throwable.getMessage());
        statusMessage = detail.isBlank() ? message : message + ": " + detail;
        if (throwable != null) {
            LegendsAddon.LOGGER.warn(message, throwable);
        }
        showToast(client, "Legends Addon update failed", statusMessage);
    }

    private static void showToast(Minecraft client, String title, String description) {
        if (client == null) {
            return;
        }

        client.execute(() -> SystemToast.addOrUpdate(
                client.gui.toastManager(),
                SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                Component.literal(title),
                Component.literal(description)
        ));
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    public enum State {
        NOT_CHECKED,
        CHECKING,
        UP_TO_DATE,
        AVAILABLE,
        FAILED,
        DOWNLOADING,
        INSTALLED,
        INSTALL_FAILED
    }

    private record MovedJar(Path originalPath, Path disabledPath) {
    }
}
