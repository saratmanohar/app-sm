package com.sm.utils;

import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.audio.mp3.MP3File;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.id3.ID3v23Tag;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public class MP3SingleFileRepair {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: MP3SingleFileRepair <mp3-file>");
        }

        Path file = Paths.get(args[0]);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("MP3 file not found: " + file);
        }

        MP3File mp3File = (MP3File) AudioFileIO.read(file.toFile());
        Tag oldTag = mp3File.getTag();
        String title = oldTag == null ? null : oldTag.getFirst(FieldKey.TITLE);
        String artist = oldTag == null ? null : oldTag.getFirst(FieldKey.ARTIST);
        String album = oldTag == null ? null : oldTag.getFirst(FieldKey.ALBUM);
        String albumArtist = oldTag == null ? null : oldTag.getFirst(FieldKey.ALBUM_ARTIST);
        String genre = oldTag == null ? null : oldTag.getFirst(FieldKey.GENRE);
        String year = oldTag == null ? null : oldTag.getFirst(FieldKey.YEAR);

        long audioStart = findFirstMpegFrame(file);
        if (audioStart < 0) {
            throw new IOException("No MPEG audio frame found in: " + file);
        }

        Path tempFile = Files.createTempFile(file.getParent(), "mp3-repair-", ".mp3");
        try (FileChannel input = FileChannel.open(file, StandardOpenOption.READ);
             FileChannel output = FileChannel.open(tempFile, StandardOpenOption.WRITE,
                     StandardOpenOption.TRUNCATE_EXISTING)) {
            input.position(audioStart);
            output.transferFrom(input, 0, input.size() - audioStart);
        }

        MP3File cleanFile = (MP3File) AudioFileIO.read(tempFile.toFile());
        ID3v23Tag cleanTag = new ID3v23Tag();
        setIfPresent(cleanTag, FieldKey.TITLE, title);
        setIfPresent(cleanTag, FieldKey.ARTIST, artist);
        setIfPresent(cleanTag, FieldKey.ALBUM, album);
        setIfPresent(cleanTag, FieldKey.ALBUM_ARTIST, albumArtist);
        setIfPresent(cleanTag, FieldKey.GENRE, genre);
        setIfPresent(cleanTag, FieldKey.YEAR, year);
        cleanFile.setTag(cleanTag);
        AudioFileIO.write(cleanFile);

        Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("Removed leading bytes and rebuilt ID3 tags: " + file);
        System.out.println("Actual MPEG frame started at offset 0x" + Long.toHexString(audioStart));
    }

    private static long findFirstMpegFrame(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            ByteBuffer buffer = ByteBuffer.allocate(64 * 1024);
            long absolutePosition = 0;

            while (true) {
                int read = channel.read(buffer, absolutePosition);
                if (read <= 0) break;

                buffer.flip();
                for (int i = 0; i + 2 < buffer.limit(); i++) {
                    int first = buffer.get(i) & 0xff;
                    int second = buffer.get(i + 1) & 0xff;
                    int third = buffer.get(i + 2) & 0xff;
                    if (first == 0xff
                            && (second & 0xe0) == 0xe0
                            && (second & 0x18) != 0x08
                            && (second & 0x06) != 0
                            && (third & 0xf0) != 0xf0) {
                        return absolutePosition + i;
                    }
                }

                absolutePosition += read;
                buffer.clear();
            }
        }
        return -1;
    }

    private static void setIfPresent(ID3v23Tag tag, FieldKey key, String value) throws Exception {
        if (value != null && !value.trim().isEmpty()) {
            tag.setField(key, value.trim());
        }
    }
}
