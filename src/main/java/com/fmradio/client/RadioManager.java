package com.fmradio.client;

import com.fmradio.FmRadioMod;
import com.fmradio.config.RadioConfig;
import com.fmradio.config.Station;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Client-side radio state and stream lifecycle. All audio is played locally,
 * so each player tunes in independently (and other players cannot hear it).
 */
@Environment(EnvType.CLIENT)
public final class RadioManager {
    public enum State {
        IDLE,
        CONNECTING,
        PLAYING,
        ERROR
    }

    private static final RadioManager INSTANCE = new RadioManager();

    public static RadioManager get() {
        return INSTANCE;
    }

    private final List<Station> stations = new ArrayList<>();
    private volatile float volume = 0.7f;
    private volatile State state = State.IDLE;
    private volatile String nowPlaying = "";
    private volatile String error = "";
    private volatile StreamPlayer player;
    private int selectedIndex;
    private boolean powered;
    private boolean initialized;

    private RadioManager() {
    }

    public synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            stations.addAll(RadioConfig.loadStations());
        } catch (Exception e) {
            error = e.getMessage();
            state = State.ERROR;
            FmRadioMod.LOGGER.error("Could not load radio stations", e);
        }
        RadioConfig.Settings settings = RadioConfig.loadSettings();
        volume = MathHelper.clamp(settings.volume(), 0.0f, 1.0f);
        int saved = indexOfName(settings.lastStation());
        if (saved >= 0) {
            selectedIndex = saved;
        }
    }

    public synchronized void reloadStations() {
        try {
            List<Station> loaded = RadioConfig.loadStations();
            stations.clear();
            stations.addAll(loaded);
            if (selectedIndex >= stations.size()) {
                selectedIndex = 0;
            }
            error = "";
            if (powered) {
                startStream();
            } else {
                state = State.IDLE;
            }
            FmRadioMod.LOGGER.info("Loaded {} radio stations", stations.size());
        } catch (Exception e) {
            error = e.getMessage();
            state = State.ERROR;
            FmRadioMod.LOGGER.error("Could not reload radio stations", e);
        }
    }

    /** Changes the selected preset without changing the power state. */
    public synchronized void select(int index) {
        if (stations.isEmpty()) {
            return;
        }
        selectedIndex = Math.floorMod(index, stations.size());
        if (powered) {
            startStream();
        }
    }

    /** Selects a preset and starts playing it. */
    public synchronized void tune(int index) {
        if (stations.isEmpty()) {
            return;
        }
        selectedIndex = Math.floorMod(index, stations.size());
        powered = true;
        startStream();
    }

    public synchronized void togglePower() {
        if (powered && state != State.ERROR) {
            stop();
        } else {
            // From the error state, the power button retries the stream.
            powered = true;
            startStream();
        }
    }

    public synchronized void stop() {
        powered = false;
        stopPlayer();
        state = State.IDLE;
        nowPlaying = "";
        error = "";
    }

    private void startStream() {
        stopPlayer();
        if (stations.isEmpty()) {
            powered = false;
            state = State.ERROR;
            error = "No stations configured";
            return;
        }
        state = State.CONNECTING;
        error = "";
        nowPlaying = "";
        StreamPlayer next = new StreamPlayer(stations.get(selectedIndex), this);
        next.setVolume(volume);
        player = next;
        next.start();
    }

    private void stopPlayer() {
        StreamPlayer current = player;
        player = null;
        if (current != null) {
            current.stop();
        }
    }

    void onPlaying(StreamPlayer source) {
        if (source == player) {
            state = State.PLAYING;
        }
    }

    void onMetadata(StreamPlayer source, String title) {
        if (source == player && title != null && !title.isBlank()) {
            nowPlaying = title;
        }
    }

    void onError(StreamPlayer source, String message) {
        if (source == player) {
            state = State.ERROR;
            error = message == null || message.isBlank() ? "Unknown error" : message;
            // Stay "on" so the screen and HUD can show the error. Pressing
            // power again retries the same station.
        }
    }

    void onEnded(StreamPlayer source) {
        if (source == player) {
            state = State.IDLE;
            powered = false;
        }
    }

    public synchronized void setVolume(float value) {
        volume = MathHelper.clamp(value, 0.0f, 1.0f);
        StreamPlayer current = player;
        if (current != null) {
            current.setVolume(volume);
        }
    }

    public synchronized void shutdown() {
        stop();
        saveSettings();
    }

    public void saveSettings() {
        Station current = currentStation();
        RadioConfig.saveSettings(volume, current == null ? "" : current.name());
    }

    public synchronized List<Station> getStations() {
        return Collections.unmodifiableList(stations);
    }

    public synchronized Station currentStation() {
        if (stations.isEmpty()) {
            return null;
        }
        return stations.get(Math.floorMod(selectedIndex, stations.size()));
    }

    public synchronized int getSelectedIndex() {
        return selectedIndex;
    }

    public synchronized boolean isPowered() {
        return powered;
    }

    public float getVolume() {
        return volume;
    }

    public State getState() {
        return state;
    }

    public String getNowPlaying() {
        return nowPlaying;
    }

    public String getError() {
        return error;
    }

    private int indexOfName(String name) {
        if (name == null || name.isBlank()) {
            return -1;
        }
        for (int i = 0; i < stations.size(); i++) {
            if (stations.get(i).name().equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }
}
