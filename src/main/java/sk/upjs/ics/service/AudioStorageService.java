package sk.upjs.ics.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/** Stores independent copies of local MP3 files; never deletes the original. */
public class AudioStorageService {
    public static final long DEFAULT_MAX_BYTES = 50L * 1024 * 1024;
    private static final Pattern MANAGED_NAME = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.mp3");
    private static final Logger LOG = Logger.getLogger(AudioStorageService.class.getName());
    private final Path directory;
    private final long maxBytes;

    public AudioStorageService() {
        this(defaultDirectory(), DEFAULT_MAX_BYTES);
    }

    public AudioStorageService(Path directory, long maxBytes) {
        this.directory = Objects.requireNonNull(directory).toAbsolutePath().normalize();
        if (maxBytes <= 0) throw new IllegalArgumentException("Invalid file size limit.");
        this.maxBytes = maxBytes;
    }

    private static Path defaultDirectory() {
        String configured = System.getenv("MUSIC_UPLOAD_DIR");
        return configured == null || configured.isBlank()
                ? Path.of("audio", "uploads") : Path.of(configured);
    }

    public Path getDirectory() { return directory; }

    public Path store(Path source) throws IOException {
        if (source == null || !Files.isRegularFile(source) || !Files.isReadable(source)) {
            throw new IllegalArgumentException("Select a readable audio file.");
        }
        if (!source.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3")) {
            throw new IllegalArgumentException("Only MP3 files are supported.");
        }
        long size = Files.size(source);
        if (size == 0 || size > maxBytes) {
            throw new IllegalArgumentException("Audio file must be nonempty and within the size limit.");
        }
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "upload-", ".tmp");
        try {
            // Enforce the size limit while copying too, in case the source changes.
            try (InputStream input = Files.newInputStream(source);
                 OutputStream output = Files.newOutputStream(temporary)) {
                byte[] buffer = new byte[8192];
                long copied = 0;
                int count;
                while ((count = input.read(buffer)) != -1) {
                    copied += count;
                    if (copied > maxBytes) throw new IllegalArgumentException("Audio file is too large.");
                    output.write(buffer, 0, count);
                }
            }
            validateHeader(temporary);
            Path destination = directory.resolve(UUID.randomUUID() + ".mp3");
            // No REPLACE_EXISTING: a collision must never overwrite another song.
            return Files.move(temporary, destination);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    // Lightweight MPEG Layer III signature check, not a full audio decoder.
    private void validateHeader(Path file) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            byte[] header = input.readNBytes(10);
            if (header.length >= 10 && header[0] == 'I' && header[1] == 'D' && header[2] == '3') {
                int version = header[3] & 0xff;
                if (version < 2 || version > 4) throw new IllegalArgumentException("Invalid ID3 version.");
                int tagSize = 0;
                for (int i = 6; i < 10; i++) {
                    int value = header[i] & 0xff;
                    if (value > 127) throw new IllegalArgumentException("Invalid ID3 tag size.");
                    tagSize = (tagSize << 7) | value;
                }
                long skip = tagSize + (version == 4 && (header[5] & 0x10) != 0 ? 10L : 0L);
                if (skip > Files.size(file) - 14) throw new IllegalArgumentException("MP3 has no audio frame.");
                input.skipNBytes(skip);
                header = input.readNBytes(4);
            }
            if (header.length < 4 || (header[0] & 0xff) != 0xff
                    || (header[1] & 0xe0) != 0xe0 || (header[1] & 0x18) == 0x08
                    || (header[1] & 0x06) != 0x02 || (header[2] & 0xf0) == 0xf0
                    || (header[2] & 0xf0) == 0 || (header[2] & 0x0c) == 0x0c) {
                throw new IllegalArgumentException("File does not have a supported MP3 header.");
            }
        }
    }

    /** Deletes only generated UUID.mp3 names directly inside our configured directory. */
    public boolean deleteManaged(String storedPath) throws IOException {
        if (storedPath == null || storedPath.isBlank()) return false;
        Path path = Path.of(storedPath).toAbsolutePath().normalize();
        if (!directory.equals(path.getParent())
                || !MANAGED_NAME.matcher(path.getFileName().toString()).matches()) return false;
        return Files.deleteIfExists(path);
    }

    // A DB transaction has already finished; file cleanup cannot undo its outcome.
    void cleanup(String storedPath) {
        try {
            deleteManaged(storedPath);
        } catch (IOException | RuntimeException e) {
            LOG.log(Level.WARNING, "Could not remove managed audio file: " + storedPath, e);
        }
    }
}
