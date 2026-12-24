package com.sm.utils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;

public class MP3ArtworkVerifier {
    public static void main(String[] args) throws Exception {
        Path folder = Paths.get(args.length > 0 ? args[0] : "E:\\Music\\2_Dhruv Selections");
        byte[] expected = Files.readAllBytes(Paths.get(args[1]));
        int mp3Count = 0;
        int validCount = 0;

        try (java.util.stream.Stream<Path> files = Files.walk(folder)) {
            java.util.List<Path> mp3s = files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().toLowerCase().endsWith(".mp3"))
                    .sorted()
                    .toList();

            for (Path mp3 : mp3s) {
                mp3Count++;
                boolean valid = false;
                try {
                    AudioFile audio = AudioFileIO.read(mp3.toFile());
                    Tag tag = audio.getTag();
                    Artwork artwork = tag == null ? null : tag.getFirstArtwork();
                    if (artwork != null) {
                        valid = Arrays.equals(expected, artwork.getBinaryData());
                    }
                } catch (Exception e) {
                    System.out.println("ERROR: " + mp3.getFileName() + " | " + e.getMessage());
                }

                System.out.println((valid ? "VALID " : "MISSING/Wrong ") + mp3.getFileName());
                if (valid) validCount++;
            }
        }

        System.out.println("SUMMARY: " + validCount + " valid / " + mp3Count + " MP3 files");
    }
}
