package com.fmradio.client;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Strips ICY metadata blocks out of an MP3 stream and reports StreamTitle
 * values ("Artist - Song") to the UI. The MP3 bytes are passed through
 * untouched, so JLayer sees a clean stream.
 */
final class IcyInputStream extends FilterInputStream {
    private final int metadataInterval;
    private final Consumer<String> titleConsumer;
    private int remaining;

    IcyInputStream(InputStream input, int metadataInterval, Consumer<String> titleConsumer) {
        super(input);
        this.metadataInterval = metadataInterval;
        this.titleConsumer = titleConsumer;
        this.remaining = metadataInterval;
    }

    @Override
    public int read() throws IOException {
        if (remaining == 0) {
            readMetadata();
        }
        int value = super.read();
        if (value >= 0) {
            remaining--;
        }
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        if (length == 0) {
            return 0;
        }
        if (remaining == 0) {
            readMetadata();
        }
        int read = super.read(buffer, offset, Math.min(length, remaining));
        if (read > 0) {
            remaining -= read;
        }
        return read;
    }

    private void readMetadata() throws IOException {
        int lengthByte = super.read();
        if (lengthByte < 0) {
            throw new IOException("Unexpected end of ICY stream");
        }
        int length = lengthByte * 16;
        if (length > 0) {
            byte[] data = new byte[length];
            int offset = 0;
            while (offset < length) {
                int read = super.read(data, offset, length - offset);
                if (read < 0) {
                    throw new IOException("Unexpected end of ICY metadata");
                }
                offset += read;
            }
            String text = decode(data).replace("\u0000", "").trim();
            int start = text.indexOf("StreamTitle='");
            if (start >= 0) {
                int end = text.indexOf("';", start + 13);
                if (end < 0) {
                    end = text.length();
                }
                String title = unescapeHtml(text.substring(start + 13, end).trim());
                if (!title.isEmpty()) {
                    titleConsumer.accept(title);
                }
            }
        }
        remaining = metadataInterval;
    }

    private static String decode(byte[] data) {
        String utf8 = new String(data, StandardCharsets.UTF_8);
        if (utf8.indexOf('\uFFFD') >= 0) {
            return new String(data, StandardCharsets.ISO_8859_1);
        }
        return utf8;
    }

    /**
     * Some broadcasters send HTML entities in StreamTitle (for example the
     * Saudi Tartel stream sends &#1587;&#1608;&#1585;&#1577;...). Decode the
     * common named and numeric forms so the HUD shows real text.
     */
    private static String unescapeHtml(String text) {
        if (text.indexOf('&') < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c != '&') {
                out.append(c);
                i++;
                continue;
            }
            int semi = text.indexOf(';', i + 1);
            if (semi < 0 || semi - i > 10) {
                out.append(c);
                i++;
                continue;
            }
            String decoded = decodeEntity(text.substring(i + 1, semi));
            if (decoded == null) {
                out.append(c);
                i++;
                continue;
            }
            out.append(decoded);
            i = semi + 1;
        }
        return out.toString();
    }

    private static String decodeEntity(String entity) {
        if (entity.isEmpty()) {
            return null;
        }
        if (entity.charAt(0) == '#') {
            try {
                int codePoint;
                if (entity.length() > 1 && (entity.charAt(1) == 'x' || entity.charAt(1) == 'X')) {
                    codePoint = Integer.parseInt(entity.substring(2), 16);
                } else {
                    codePoint = Integer.parseInt(entity.substring(1), 10);
                }
                if (Character.isValidCodePoint(codePoint)) {
                    return new String(Character.toChars(codePoint));
                }
            } catch (NumberFormatException ignored) {
            }
            return null;
        }
        return switch (entity) {
            case "amp" -> "&";
            case "quot" -> "\"";
            case "apos" -> "'";
            case "lt" -> "<";
            case "gt" -> ">";
            case "nbsp" -> " ";
            default -> null;
        };
    }
}
