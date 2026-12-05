package com.fmradio.config;

/**
 * One tunable station. Frequencies are cosmetic labels; the actual audio comes
 * from the stream URL. Users can edit config/fmradio/stations.json freely.
 */
public record Station(String name, String frequency, String band, String genre, String url) {
    public String displayFrequency() {
        String f = frequency == null ? "" : frequency.trim();
        String b = band == null ? "" : band.trim();
        return (f + " " + b).trim();
    }

    public boolean isValid() {
        if (name == null || name.isBlank() || url == null) {
            return false;
        }
        String trimmed = url.trim();
        return trimmed.regionMatches(true, 0, "http://", 0, 7)
                || trimmed.regionMatches(true, 0, "https://", 0, 8);
    }
}
