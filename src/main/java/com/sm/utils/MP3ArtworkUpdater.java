package com.sm.utils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;
import org.jaudiotagger.tag.images.ArtworkFactory;

public class MP3ArtworkUpdater {
    public static void main(String[] args) throws Exception {
        Path folder = Paths.get(args.length > 0
                ? args[0]
                : "E:\\Music\\2_Dhruv Selections");
        Path photosFolder = Paths.get(args.length > 1
                ? args[1]
                : "C:\\Users\\Sarath\\eclipse-selenium4\\app-sm\\photos");

        if (!Files.isDirectory(folder)) {
            System.err.println("MP3 folder not found: " + folder);
            return;
        }

        List<Path> images = new java.util.ArrayList<>();
        if (Files.isRegularFile(photosFolder)) {
            if (isSupportedImage(photosFolder)) {
                images.add(photosFolder);
            } else {
                System.err.println("Unsupported artwork image: " + photosFolder);
                return;
            }
        } else if (Files.isDirectory(photosFolder)) {
            try (java.util.stream.Stream<Path> imagePaths = Files.list(photosFolder)) {
                images.addAll(imagePaths
                        .filter(Files::isRegularFile)
                        .filter(MP3ArtworkUpdater::isSupportedImage)
                        .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                        .toList());
            }
        } else {
            System.err.println("Artwork image or folder not found: " + photosFolder);
            return;
        }

        if (images.isEmpty()) {
            System.err.println("No supported image files found in: " + photosFolder);
            return;
        }

        try {
            List<Path> mp3s;
            try (java.util.stream.Stream<Path> mp3Paths = Files.list(folder)) {
                mp3s = mp3Paths
                        .filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                        .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                        .toList();
            }

            int success = 0;
            int failed = 0;

            for (int i = 0; i < mp3s.size(); i++) {
                Path mp3 = mp3s.get(i);
                Path image = images.get(i % images.size());

                try {
                    AudioFile audioFile = AudioFileIO.read(mp3.toFile());
                    Tag tag = audioFile.getTagOrCreateAndSetDefault();
                    tag.deleteArtworkField();

                    Artwork artwork = ArtworkFactory.createArtworkFromFile(image.toFile());
                    artwork.setMimeType(getMimeType(image));
                    artwork.setDescription("Cover Art");
                    artwork.setPictureType(3);
                    tag.setField(artwork);
                    audioFile.commit();

                    AudioFile verifyFile = AudioFileIO.read(mp3.toFile());
                    if (verifyFile.getTag() == null || verifyFile.getTag().getFirstArtwork() == null) {
                        throw new Exception("Artwork tag was not persisted");
                    }

                    System.out.println(mp3.getFileName() + " -> " + image.getFileName());
                    success++;
                } catch (Exception e) {
                    System.err.println("Failed: " + mp3.getFileName() + " - " + e.getMessage());
                    failed++;
                }
            }

            System.out.println("Images used (in sequence): " + images);
            System.out.println("Complete: " + success + " updated, " + failed + " failed.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean isSupportedImage(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png");
    }

    private static String getMimeType(Path image) {
        String name = image.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".png")) {
            return "image/png";
        }
        return "image/jpeg";
    }
}
