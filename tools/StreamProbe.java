package com.fmradio.client;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Development-only probe: opens a real station, strips ICY metadata, decodes
 * MP3 and (if an audio device exists) plays it for a few seconds.
 * Not shipped in the mod jar.
 */
public final class StreamProbe {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("usage: StreamProbe <url> [seconds]");
            return;
        }
        String url = args[0];
        int seconds = args.length > 1 ? Integer.parseInt(args[1]) : 4;
        boolean playAudio = args.length < 3 || !"silent".equalsIgnoreCase(args[2]);

        HttpURLConnection connection = null;
        URL current = new URL(url);
        for (int hop = 0; hop < 6; hop++) {
            connection = (HttpURLConnection) current.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(15_000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; FMRadioMod/1.0)");
            connection.setRequestProperty("Icy-MetaData", "1");
            connection.connect();
            int code = connection.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String location = connection.getHeaderField("Location");
                System.out.println("HTTP " + code + " -> " + location);
                connection.disconnect();
                if (location == null || location.isBlank()) {
                    throw new java.io.IOException("Redirect without Location");
                }
                current = new URL(current, location);
                continue;
            }
            System.out.println("HTTP " + code
                    + " type=" + connection.getContentType()
                    + " icy-metaint=" + connection.getHeaderField("icy-metaint")
                    + " icy-name=" + connection.getHeaderField("icy-name"));
            break;
        }

        InputStream raw = new BufferedInputStream(connection.getInputStream(), 64 * 1024);
        InputStream input = raw;
        String metaInterval = connection.getHeaderField("icy-metaint");
        if (metaInterval != null) {
            input = new IcyInputStream(raw, Integer.parseInt(metaInterval.trim()),
                    title -> {
                        System.out.println("TITLE: " + title);
                        StringBuilder points = new StringBuilder("TITLE-POINTS:");
                        title.codePoints().limit(80)
                                .forEach(cp -> points.append(' ').append(String.format("U+%04X", cp)));
                        System.out.println(points);
                    });
        }

        Bitstream bitstream = new Bitstream(input);
        Decoder decoder = new Decoder();
        SourceDataLine line = null;
        long started = System.currentTimeMillis();
        int frames = 0;
        long samples = 0;

        while (System.currentTimeMillis() - started < seconds * 1000L) {
            Header header = bitstream.readFrame();
            if (header == null) {
                System.out.println("EOF");
                break;
            }
            SampleBuffer sample = (SampleBuffer) decoder.decodeFrame(header, bitstream);
            if (frames == 0) {
                AudioFormat format = new AudioFormat(sample.getSampleFrequency(), 16,
                        sample.getChannelCount(), true, false);
                System.out.println("FORMAT " + format);
                if (playAudio) {
                    try {
                        line = AudioSystem.getSourceDataLine(format);
                        line.open(format, 1 << 16);
                        line.start();
                        System.out.println("AUDIO LINE OPEN");
                    } catch (Exception e) {
                        System.out.println("NO AUDIO LINE: " + e);
                        line = null;
                    }
                } else {
                    System.out.println("SILENT MODE (audio line skipped)");
                }
            }
            int count = sample.getBufferLength();
            if (line != null && count > 0) {
                short[] pcm = sample.getBuffer();
                byte[] bytes = new byte[count * 2];
                for (int i = 0; i < count; i++) {
                    short value = pcm[i];
                    bytes[i * 2] = (byte) (value & 0xFF);
                    bytes[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
                }
                line.write(bytes, 0, bytes.length);
            }
            samples += count;
            frames++;
            bitstream.closeFrame();
        }

        System.out.println("FRAMES " + frames + " SAMPLES " + samples);
        bitstream.close();
        if (line != null) {
            line.drain();
            line.stop();
            line.close();
        }
        connection.disconnect();
    }
}
