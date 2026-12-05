# Development tools

These helpers are not shipped in the mod jar.

## `generate_textures.py`

Regenerates the 128×128 mod icon and the 32×32 portable-radio item texture
using only the Python standard library:

```bash
python tools/generate_textures.py
```

## `StreamProbe.java`

A small standalone probe that opens a real station, strips ICY metadata,
decodes MP3 with JLayer and (optionally) plays a few seconds through Java
Sound. It uses the same `IcyInputStream` as the mod.

Download JLayer once:

```bash
mkdir -p tools/lib
curl -L -o tools/lib/jlayer-1.0.1.jar \
  https://repo1.maven.org/maven2/javazoom/jlayer/1.0.1/jlayer-1.0.1.jar
```

Compile and run:

```bash
javac -encoding UTF-8 -d tools/probe-classes \
  -cp tools/lib/jlayer-1.0.1.jar \
  src/main/java/com/fmradio/client/IcyInputStream.java \
  tools/StreamProbe.java

# play 5 seconds
java -cp "tools/probe-classes;tools/lib/jlayer-1.0.1.jar" \
  com.fmradio.client.StreamProbe "https://example.com/stream.mp3" 5

# decode without touching the audio device
java -cp "tools/probe-classes;tools/lib/jlayer-1.0.1.jar" \
  com.fmradio.client.StreamProbe "https://example.com/stream.mp3" 3 silent
```

On Linux/macOS use `:` instead of `;` in the classpath.

## `client-smoke.ps1`

Windows-only smoke test. It starts `gradlew runClient` without a daemon,
waits up to eight minutes for the `[FM Radio] Client ready` log line, then
closes the whole process tree. Useful for checking that the client entrypoint
and config loading work without joining a world.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools/client-smoke.ps1
```
