package io.github.retrooper.packetevents.it;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

final class ArtifactDownloader {
    private static final String USER_AGENT = "packetevents-integration-tests/1.0 (+https://github.com/danielmillar/packetevents)";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final Path cacheDir;

    ArtifactDownloader(Path cacheDir) {
        this.cacheDir = cacheDir;
    }

    Path downloadPaper(String mcVersion) throws IOException, InterruptedException {
        Path paperDir = cacheDir.resolve("paper").resolve(mcVersion);
        Files.createDirectories(paperDir);

        String metaUrl = "https://fill.papermc.io/v3/projects/paper/versions/" + mcVersion + "/builds/latest";
        JsonObject build = fetchJson(metaUrl).getAsJsonObject();
        int buildId = build.get("id").getAsInt();
        String downloadUrl = build.getAsJsonObject("downloads")
                .getAsJsonObject("server:default")
                .get("url")
                .getAsString();

        Path target = paperDir.resolve("paper-" + mcVersion + "-" + buildId + ".jar");
        return downloadIfMissing(downloadUrl, target);
    }

    Path downloadVelocity(String requestedVersion) throws IOException, InterruptedException {
        String chosenVersion = requestedVersion;
        if (chosenVersion == null || chosenVersion.isBlank() || "latest".equalsIgnoreCase(chosenVersion)) {
            JsonObject project = fetchJson("https://fill.papermc.io/v3/projects/velocity").getAsJsonObject();
            JsonObject versionGroups = project.getAsJsonObject("versions");
            String firstFallback = null;
            for (String groupKey : versionGroups.keySet()) {
                JsonArray list = versionGroups.getAsJsonArray(groupKey);
                for (int i = 0; i < list.size(); i++) {
                    String ver = list.get(i).getAsString();
                    if (firstFallback == null) {
                        firstFallback = ver;
                    }
                    if (!ver.contains("SNAPSHOT")) {
                        chosenVersion = ver;
                        break;
                    }
                }
                if (chosenVersion != null) {
                    break;
                }
            }
            if (chosenVersion == null) {
                chosenVersion = firstFallback;
            }
        }
        if (chosenVersion == null) {
            throw new IOException("No Velocity versions found on PaperMC Fill v3 API");
        }

        Path velocityDir = cacheDir.resolve("velocity").resolve(chosenVersion);
        Files.createDirectories(velocityDir);

        String metaUrl = "https://fill.papermc.io/v3/projects/velocity/versions/" + chosenVersion + "/builds/latest";
        JsonObject build = fetchJson(metaUrl).getAsJsonObject();
        int buildId = build.get("id").getAsInt();
        String downloadUrl = build.getAsJsonObject("downloads")
                .getAsJsonObject("server:default")
                .get("url")
                .getAsString();

        Path target = velocityDir.resolve("velocity-" + chosenVersion + "-" + buildId + ".jar");
        return downloadIfMissing(downloadUrl, target);
    }

    Path downloadModrinthPlugin(String projectSlug) throws IOException, InterruptedException {
        Path pluginDir = cacheDir.resolve("plugins");
        Files.createDirectories(pluginDir);

        String url = "https://api.modrinth.com/v2/project/" + projectSlug + "/version?loaders=%5B%22paper%22%5D&limit=1";
        JsonArray versions = fetchJson(url).getAsJsonArray();
        if (versions.isEmpty()) {
            throw new IOException("No Paper versions found on Modrinth for " + projectSlug);
        }
        JsonObject latest = versions.get(0).getAsJsonObject();
        JsonObject file = latest.getAsJsonArray("files").get(0).getAsJsonObject();
        String filename = file.get("filename").getAsString();
        String downloadUrl = file.get("url").getAsString();
        return downloadIfMissing(downloadUrl, pluginDir.resolve(filename));
    }

    private static com.google.gson.JsonElement fetchJson(String url) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IOException("HTTP " + resp.statusCode() + " fetching " + url);
        }
        return JsonParser.parseString(resp.body());
    }

    private static Path downloadIfMissing(String url, Path target) throws IOException, InterruptedException {
        if (Files.isRegularFile(target) && Files.size(target) > 0) {
            return target;
        }
        Path temp = target.resolveSibling(target.getFileName() + ".part");
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofMinutes(2))
                .GET()
                .build();
        HttpResponse<InputStream> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
        if (resp.statusCode() != 200) {
            throw new IOException("HTTP " + resp.statusCode() + " downloading " + url);
        }
        try (InputStream in = resp.body()) {
            Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        return target;
    }
}
