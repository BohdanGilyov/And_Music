package sk.upjs.ics.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class AudioStorageServiceTest {
    @TempDir Path temp;

    // Synthetic MPEG header for file handling tests; not a playable song.
    static byte[] mp3Header() { return new byte[]{(byte) 0xff, (byte) 0xfb, (byte) 0x90, 0x64, 0, 0, 0, 0}; }

    @Test void copiesWithUniqueNamesWithoutChangingOriginal() throws Exception {
        Path source = Files.write(temp.resolve("song.MP3"), mp3Header());
        AudioStorageService storage = new AudioStorageService(temp.resolve("uploads"), 1024);
        Path first = storage.store(source);
        Path second = storage.store(source);
        assertNotEquals(first, second);
        assertEquals(storage.getDirectory(), first.getParent());
        assertArrayEquals(mp3Header(), Files.readAllBytes(first));
        assertArrayEquals(mp3Header(), Files.readAllBytes(source));
        assertTrue(storage.deleteManaged(first.toString()));
        assertFalse(Files.exists(first));
        assertTrue(Files.exists(second));
        assertTrue(Files.exists(source));
    }

    @Test void rejectsWrongExtensionAndInvalidHeader() throws Exception {
        AudioStorageService storage = new AudioStorageService(temp.resolve("uploads"), 1024);
        Path text = Files.writeString(temp.resolve("wrong.txt"), "not audio");
        Path fake = Files.writeString(temp.resolve("wrong.mp3"), "not audio");
        assertThrows(IllegalArgumentException.class, () -> storage.store(text));
        assertThrows(IllegalArgumentException.class, () -> storage.store(fake));
        try (var files = Files.list(storage.getDirectory())) { assertEquals(0, files.count()); }
    }

    @Test void rejectsEmptyOversizedAndMissingFiles() throws Exception {
        AudioStorageService storage = new AudioStorageService(temp.resolve("uploads"), 4);
        Path empty = Files.createFile(temp.resolve("empty.mp3"));
        Path large = Files.write(temp.resolve("large.mp3"), mp3Header());
        assertThrows(IllegalArgumentException.class, () -> storage.store(empty));
        assertThrows(IllegalArgumentException.class, () -> storage.store(large));
        assertThrows(IllegalArgumentException.class, () -> storage.store(temp.resolve("missing.mp3")));
        assertFalse(Files.exists(storage.getDirectory()));
    }

    @Test void refusesToDeleteUnmanagedFiles() throws Exception {
        AudioStorageService storage = new AudioStorageService(temp.resolve("uploads"), 1024);
        Files.createDirectories(storage.getDirectory());
        Path outside = Files.write(temp.resolve(UUID.randomUUID() + ".mp3"), mp3Header());
        Path inside = Files.write(storage.getDirectory().resolve("original.mp3"), mp3Header());
        assertFalse(storage.deleteManaged(outside.toString()));
        assertFalse(storage.deleteManaged(inside.toString()));
        assertTrue(Files.exists(outside));
        assertTrue(Files.exists(inside));
    }

    @Test void acceptsId3TagFollowedByMp3Frame() throws Exception {
        byte[] tag = {'I', 'D', '3', 4, 0, 0, 0, 0, 0, 0};
        byte[] bytes = new byte[tag.length + mp3Header().length];
        System.arraycopy(tag, 0, bytes, 0, tag.length);
        System.arraycopy(mp3Header(), 0, bytes, tag.length, mp3Header().length);
        Path source = Files.write(temp.resolve("tagged.mp3"), bytes);
        AudioStorageService storage = new AudioStorageService(temp.resolve("uploads"), 1024);
        assertArrayEquals(bytes, Files.readAllBytes(storage.store(source)));
    }
}
