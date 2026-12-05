package com.fmradio.config;

import com.fmradio.FmRadioMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads/writes config/fmradio/stations.json and config/fmradio/settings.json.
 * The default station list is copied out of the mod jar on first launch.
 */
public final class RadioConfig {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
    private static final String DEFAULT_STATIONS = "/assets/fmradio/stations.json";

    private RadioConfig() {
    }

    public static Path baseDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("fmradio");
    }

    public static Path stationsPath() {
        return baseDir().resolve("stations.json");
    }

    private static Path settingsPath() {
        return baseDir().resolve("settings.json");
    }

    public static List<Station> loadStations() throws IOException {
        Files.createDirectories(baseDir());
        Path path = stationsPath();
        if (!Files.exists(path)) {
            copyDefaultStations(path);
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            StationsFile file = GSON.fromJson(reader, StationsFile.class);
            if (file == null || file.stations == null) {
                throw new IOException("stations.json has no 'stations' array");
            }
            List<Station> stations = new ArrayList<>();
            for (Station station : file.stations) {
                if (station != null && station.isValid()) {
                    stations.add(station);
                }
            }
            if (stations.isEmpty()) {
                throw new IOException("stations.json contains no valid stations");
            }
            return stations;
        } catch (JsonParseException e) {
            throw new IOException("Invalid stations.json: " + e.getMessage(), e);
        }
    }

    private static void copyDefaultStations(Path target) throws IOException {
        try (InputStream in = RadioConfig.class.getResourceAsStream(DEFAULT_STATIONS)) {
            if (in == null) {
                throw new IOException("Built-in stations.json is missing from the mod jar");
            }
            Files.copy(in, target);
        }
    }

    public static Settings loadSettings() {
        try {
            Path path = settingsPath();
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                    Settings settings = GSON.fromJson(reader, Settings.class);
                    if (settings != null) {
                        return settings;
                    }
                }
            }
        } catch (Exception e) {
            FmRadioMod.LOGGER.warn("Could not read radio settings, using defaults", e);
        }
        return new Settings(0.7f, "");
    }

    public static void saveSettings(float volume, String lastStation) {
        try {
            Files.createDirectories(baseDir());
            try (Writer writer = Files.newBufferedWriter(settingsPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(new Settings(volume, lastStation == null ? "" : lastStation), writer);
            }
        } catch (IOException e) {
            FmRadioMod.LOGGER.warn("Could not save radio settings", e);
        }
    }

    public record Settings(float volume, String lastStation) {
    }

    private static final class StationsFile {
        private List<Station> stations;
    }
}
