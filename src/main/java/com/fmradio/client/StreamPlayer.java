package com.fmradio.client;

import com.fmradio.FmRadioMod;
import com.fmradio.config.Station;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * One background thread per tuned stream. Downloads an MP3 radio stream,
 * decodes it with JLayer and writes PCM to a Java Sound line whose gain is
 * controlled by the radio's volume slider.
 */
@Environment(EnvType.CLIENT)
final class StreamPlayer {
    private final Station station;
    private final RadioManager manager;

    private volatile float volume = 0.7f;
    private volatile boolean hardwareVolume;
    private volatile boolean running;
    private volatile Thread thread;
    private volatile SourceDataLine line;
    private volatile InputStream stream;
    private volatile HttpURLConnection connection;

    StreamPlayer(Station station, RadioManager manager) {
        this.station = station;
        this.manager = manager;
    }

    void start() {
        running = true;
        Thread worker = new Thread(this::run, "FM-Radio-" + station.name());
        worker.setDaemon(true);
        thread = worker;
        worker.start();
    }

    void setVolume(float value) {
        volume = value;
        applyVolume();
    }

    void stop() {
        running = false;
        closeQuietly(stream);
        HttpURLConnection current = connection;
        if (current != null) {
            current.disconnect();
        }
        SourceDataLine currentLine = line;
        if (currentLine != null) {
            try {
                currentLine.stop();
                currentLine.flush();
                currentLine.close();
            } catch (Exception ignored) {
            }
        }
        Thread worker = thread;
        if (worker != null) {
            worker.interrupt();
        }
    }

    private void run() {
        if (!running) {
            return;
        }
        try {
            HttpURLConnection connection = openConnection(station.url().trim());

            String contentType = connection.getContentType();
            if (contentType != null) {
                String type = contentType.toLowerCase(Locale.ROOT);
                if (type.startsWith("text/html") || type.contains("mpegurl")) {
                    throw new IOException("Not an MP3 stream (" + contentType + ")");
                }
            }

            InputStream raw = new BufferedInputStream(connection.getInputStream(), 64 * 1024);
            this.stream = raw;
            InputStream mp3 = raw;

            String metaInterval = connection.getHeaderField("icy-metaint");
            if (metaInterval != null) {
                try {
                    int interval = Integer.parseInt(metaInterval.trim());
                    if (interval > 0) {
                        mp3 = new IcyInputStream(raw, interval, title -> manager.onMetadata(this, title));
                    }
                } catch (NumberFormatException ignored) {
                }
            }

            decode(mp3);
            if (running) {
                manager.onEnded(this);
            }
        } catch (Exception e) {
            if (running) {
                FmRadioMod.LOGGER.warn("Radio stream '{}' failed: {}", station.name(), e.toString());
                manager.onError(this, friendlyError(e));
            }
        } finally {
            closeQuietly(stream);
            stream = null;
            HttpURLConnection currentConnection = connection;
            connection = null;
            if (currentConnection != null) {
                currentConnection.disconnect();
            }
            SourceDataLine currentLine = line;
            if (currentLine != null) {
                try {
                    currentLine.stop();
                    currentLine.close();
                } catch (Exception ignored) {
                }
            }
            line = null;
            running = false;
        }
    }

    /**
     * Opens the station URL and follows redirects manually. Java's
     * HttpURLConnection refuses to follow an HTTPS -> HTTP redirect, and
     * several radio providers (Radio Jar, for example) use exactly that to
     * hand out a short-lived stream token.
     */
    private HttpURLConnection openConnection(String urlText) throws IOException {
        URL url = URI.create(urlText).toURL();
        for (int hop = 0; hop < 6; hop++) {
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            this.connection = connection;
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(15_000);
            // Some broadcasters (Radio Paradise, for one) reject requests that
            // do not look like a browser, so keep the Mozilla prefix.
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; FMRadioMod/1.0)");
            connection.setRequestProperty("Accept", "*/*");
            connection.setRequestProperty("Icy-MetaData", "1");
            connection.connect();

            int code = connection.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String location = connection.getHeaderField("Location");
                connection.disconnect();
                if (location == null || location.isBlank()) {
                    throw new IOException("Redirect without a Location header");
                }
                url = new URL(url, location);
                continue;
            }
            if (code < 200 || code >= 400) {
                throw new IOException("HTTP " + code);
            }
            return connection;
        }
        throw new IOException("Too many redirects");
    }

    private void decode(InputStream input) throws Exception {
        Bitstream bitstream = new Bitstream(input);
        Decoder decoder = new Decoder();
        SourceDataLine localLine = null;
        try {
            while (running) {
                Header header = bitstream.readFrame();
                if (header == null) {
                    break;
                }

                SampleBuffer sample = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                int sampleCount = sample.getBufferLength();
                if (sampleCount > 0) {
                    if (localLine == null) {
                        AudioFormat format = new AudioFormat(
                                sample.getSampleFrequency(),
                                16,
                                sample.getChannelCount(),
                                true,
                                false
                        );
                        localLine = AudioSystem.getSourceDataLine(format);
                        localLine.open(format, 1 << 18);
                        localLine.start();
                        line = localLine;
                        hardwareVolume = localLine.isControlSupported(FloatControl.Type.MASTER_GAIN);
                        applyVolume();
                        manager.onPlaying(this);
                    }

                    short[] pcm = sample.getBuffer();
                    byte[] bytes = new byte[sampleCount * 2];
                    // If the sound card has no master-gain control, scale the
                    // PCM samples ourselves so the volume slider still works.
                    float softwareGain = hardwareVolume ? 1.0f : volume;
                    for (int i = 0; i < sampleCount; i++) {
                        int value = pcm[i];
                        if (softwareGain != 1.0f) {
                            value = Math.round(value * softwareGain);
                            value = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
                        }
                        bytes[i * 2] = (byte) (value & 0xFF);
                        bytes[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
                    }
                    localLine.write(bytes, 0, bytes.length);
                }
                bitstream.closeFrame();
            }
        } finally {
            try {
                bitstream.close();
            } catch (Exception ignored) {
            }
            if (localLine != null) {
                try {
                    if (running) {
                        localLine.drain();
                    }
                    localLine.stop();
                    localLine.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void applyVolume() {
        SourceDataLine currentLine = line;
        if (currentLine == null || !hardwareVolume) {
            return;
        }
        try {
            FloatControl gain = (FloatControl) currentLine.getControl(FloatControl.Type.MASTER_GAIN);
            float value = volume;
            float decibels = value <= 0.0001f
                    ? gain.getMinimum()
                    : (float) (20.0 * Math.log10(value));
            decibels = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), decibels));
            gain.setValue(decibels);
        } catch (Exception e) {
            // Fall back to scaling samples in the decode loop.
            hardwareVolume = false;
        }
    }

    private static String friendlyError(Exception e) {
        if (e instanceof UnknownHostException) {
            return "Unknown host";
        }
        if (e instanceof SocketTimeoutException) {
            return "Connection timed out";
        }
        if (e instanceof ConnectException) {
            return "Connection refused";
        }
        if (e instanceof javax.sound.sampled.LineUnavailableException) {
            return "No audio output device";
        }
        if (e instanceof javax.net.ssl.SSLException) {
            return "TLS/certificate error (try an http:// stream)";
        }
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getClass().getSimpleName();
        }
        message = message.replace('\n', ' ').replace('\r', ' ').trim();
        if (message.length() > 80) {
            message = message.substring(0, 80) + "...";
        }
        return message;
    }

    private static void closeQuietly(InputStream input) {
        if (input != null) {
            try {
                input.close();
            } catch (IOException ignored) {
            }
        }
    }
}
