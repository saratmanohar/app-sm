package com.sm.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.audio.mp3.MP3File;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.id3.ID3v23Tag;

public class MP3FilenameCleaner {

    private static final String DEFAULT_DIRECTORY = "E:\\Music\\3_MAL DEC 26";
    private static final String DEFAULT_YEAR = "2026";
    private static final String DEFAULT_ARTIST = "ALL";

    public static void main(String[] args) {
        String directoryName = args.length > 0 ? args[0] : DEFAULT_DIRECTORY;
        Path root = Paths.get(directoryName);

        if (!Files.exists(root)) {
            System.err.println("Error: Directory does not exist: " + root);
            return;
        }
        if (!Files.isDirectory(root)) {
            System.err.println("Error: Path is not a directory: " + root);
            return;
        }

        try (Stream<Path> paths = Files.walk(root)) {
            List<Path> directories = new ArrayList<>();
            paths.filter(Files::isDirectory)
                    .sorted(Comparator.comparing(Path::toString))
                    .forEach(directories::add);

            int renamedCount = 0;
            int playlistCount = 0;

            for (Path directory : directories) {
                if (hasMp3InChildDirectory(directory, directories)) {
                    continue;
                }

                List<Path> mp3Files;
                try (Stream<Path> files = Files.list(directory)) {
                    mp3Files = files.filter(Files::isRegularFile)
                            .filter(MP3FilenameCleaner::isMp3)
                            .sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                            .collect(java.util.stream.Collectors.toList());
                }

                if (mp3Files.isEmpty()) {
                    continue;
                }

                String folderAlbumGenre = cleanFolderName(directory.getFileName().toString());
                if (folderAlbumGenre.isEmpty()) {
                    folderAlbumGenre = root.getFileName() == null
                            ? "UNKNOWN"
                            : cleanFolderName(root.getFileName().toString());
                }

                for (Path file : mp3Files) {
                    try {
                        if (renameFile(file, folderAlbumGenre)) {
                            renamedCount++;
                        }
                    } catch (IOException | RuntimeException exception) {
                        System.err.println("Failed to process " + file.getFileName() + ": " + exception.getMessage());
                    }
                }

                updateFolderPlaylist(directory, folderAlbumGenre);
                playlistCount++;
            }

            System.out.println("Finished! Renamed " + renamedCount + " MP3 files and updated "
                    + playlistCount + " folder playlists.");
        } catch (IOException exception) {
            System.err.println("Error scanning directory: " + exception.getMessage());
        }
    }

    static boolean isMp3(Path file) {
        return file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".mp3");
    }

    static boolean renameFile(Path file, String folderAlbumGenre) throws IOException {
        String originalName = file.getFileName().toString();
        String baseName = originalName.substring(0, originalName.length() - 4);

        // Remove all trailing YouTube-style or bracketed suffixes, including brackets and spaces.
        baseName = baseName.replaceAll("(?i)\\s*(?:\\[[^\\]]*\\]\u0020*)+$", "");

        baseName = removeCorruptMixedScriptText(baseName);

        // Normalize compatible Unicode forms and preserve Malayalam/other-script marks.
        baseName = Normalizer.normalize(baseName, Normalizer.Form.NFKC);
        baseName = Normalizer.normalize(baseName, Normalizer.Form.NFC);

        StringBuilder cleaned = new StringBuilder(baseName.length());
        for (int i = 0; i < baseName.length(); i++) {
            char current = baseName.charAt(i);
            int codePoint = baseName.codePointAt(i);

            if (Character.isLetter(codePoint)
                    || Character.isDigit(codePoint)
                    || Character.getType(codePoint) == Character.NON_SPACING_MARK
                    || Character.getType(codePoint) == Character.COMBINING_SPACING_MARK
                    || Character.getType(codePoint) == Character.ENCLOSING_MARK) {
                cleaned.appendCodePoint(codePoint);
            } else if (Character.isWhitespace(current)) {
                cleaned.append(' ');
            } else {
                cleaned.append('_');
            }

            if (Character.charCount(codePoint) == 2) {
                i++;
            }
        }

        String cleanedName = collapseRuns(cleaned.toString()).trim();
        cleanedName = cleanedName.replaceAll("^[ _]+|[ _]+$", "");

        if (cleanedName.isEmpty()) {
            cleanedName = "Untitled";
        }

        String newName = cleanedName + ".mp3";
        Path target = file.resolveSibling(newName);
        boolean renamed = false;

        if (!newName.equals(originalName)) {
            target = getAvailableTarget(target);
            if (!target.getFileName().toString().equals(originalName)) {
                Files.move(file, target, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("Renamed: " + originalName + " -> " + target.getFileName());
                renamed = true;
            }
        }

        try {
            updateMp3Metadata(target, cleanedName, folderAlbumGenre);
            System.out.println("Updated MP3 metadata: " + cleanedName
                    + " [Album/Genre: " + folderAlbumGenre + "]");
        } catch (Exception exception) {
            System.err.println("Metadata update failed for " + target.getFileName()
                    + ": " + exception.getMessage());
        }

        return renamed;
    }

    private static String collapseRuns(String value) {
        StringBuilder result = new StringBuilder(value.length());
        int i = 0;

        while (i < value.length()) {
            char current = value.charAt(i);

            if (Character.isWhitespace(current) || current == '_') {
                boolean containsUnderscore = false;
                boolean containsSpace = false;

                int j = i;
                while (j < value.length()) {
                    char runChar = value.charAt(j);
                    if (runChar == '_') {
                        containsUnderscore = true;
                    } else if (Character.isWhitespace(runChar)) {
                        containsSpace = true;
                    } else {
                        break;
                    }
                    j++;
                }

                if (containsUnderscore && containsSpace) {
                    result.append(' ');
                } else if (containsUnderscore) {
                    result.append('_');
                } else {
                    result.append(' ');
                }
                i = j;
            } else {
                result.append(current);
                i++;
            }
        }

        return result.toString();
    }

    private static Path getAvailableTarget(Path requestedTarget) {
        if (!Files.exists(requestedTarget)) {
            return requestedTarget;
        }

        String name = requestedTarget.getFileName().toString();
        String baseName = name.substring(0, name.length() - 4);
        int counter = 1;

        Path candidate;
        do {
            candidate = requestedTarget.resolveSibling(baseName + "_" + counter + ".mp3");
            counter++;
        } while (Files.exists(candidate));

        return candidate;
    }

    private static String removeCorruptMixedScriptText(String value) {
        StringBuilder result = new StringBuilder(value.length());
        boolean removedCorruption = false;

        for (int i = 0; i < value.length(); i++) {
            int codePoint = value.codePointAt(i);
            char character = value.charAt(i);

            if (codePoint <= 127) {
                if (removedCorruption && Character.isLetterOrDigit(codePoint)) {
                    if (result.length() > 0 && Character.isLetterOrDigit(result.charAt(result.length() - 1))) {
                        result.append(' ');
                    }
                    removedCorruption = false;
                }

                if (!removedCorruption || character != ' ' && character != '_' && character != '-') {
                    result.append(character);
                }
            } else {
                removedCorruption = true;
            }

            i += Character.charCount(codePoint) - 1;
        }

        return result.toString().replaceAll("^[\\s_-]+|[\\s_-]+$", "");
    }

    private static void updateMp3Metadata(Path file, String title, String folderAlbumGenre) throws Exception {
        MP3File mp3File = (MP3File) AudioFileIO.read(file.toFile());

        mp3File.setID3v1Tag(null);
        mp3File.setID3v2Tag(null);
        AudioFileIO.delete(mp3File);

        mp3File = (MP3File) AudioFileIO.read(file.toFile());
        ID3v23Tag freshTag = new ID3v23Tag();
        freshTag.setField(FieldKey.TITLE, title);
        freshTag.setField(FieldKey.ALBUM, folderAlbumGenre);
        freshTag.setField(FieldKey.GENRE, folderAlbumGenre);
        freshTag.setField(FieldKey.YEAR, DEFAULT_YEAR);
        freshTag.setField(FieldKey.ARTIST, DEFAULT_ARTIST);
        freshTag.setField(FieldKey.ALBUM_ARTIST, DEFAULT_ARTIST);
        mp3File.setTag(freshTag);
        AudioFileIO.write(mp3File);
    }

    private static void updateFolderPlaylist(Path directory, String albumGenre) throws IOException {
        List<Path> mp3Files;
        try (Stream<Path> files = Files.list(directory)) {
            mp3Files = files.filter(Files::isRegularFile)
                    .filter(MP3FilenameCleaner::isMp3)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                    .collect(java.util.stream.Collectors.toList());
        }

        if (mp3Files.isEmpty()) {
            return;
        }

        String playlistName = cleanFileName(albumGenre);
        if (playlistName.isEmpty()) {
            playlistName = "Playlist";
        }
        Path playlist = directory.resolve(playlistName + ".m3u");

        try (Stream<Path> files = Files.list(directory)) {
            List<Path> existingPlaylists = files.filter(Files::isRegularFile)
                    .filter(path -> {
                        String name = path.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                        return name.endsWith(".m3u") || name.endsWith(".m3u8") || name.endsWith(".pls");
                    })
                    .collect(java.util.stream.Collectors.toList());

            for (Path existing : existingPlaylists) {
                if (!existing.toAbsolutePath().equals(playlist.toAbsolutePath())) {
                    Files.deleteIfExists(existing);
                }
            }
        }

        List<String> entries = new ArrayList<>();
        for (Path mp3 : mp3Files) {
            entries.add(mp3.getFileName().toString());
        }
        Files.write(playlist, entries, StandardCharsets.UTF_8);
        System.out.println("Updated playlist: " + playlist);
    }

    private static String cleanFolderName(String folderName) {
        String cleaned = removeCorruptMixedScriptText(folderName);
        cleaned = Normalizer.normalize(cleaned, Normalizer.Form.NFKC);
        cleaned = collapseRuns(cleaned.trim());
        return cleaned.replaceAll("^[ _]+|[ _]+$", "");
    }

    private static String cleanFileName(String value) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (Character.isLetterOrDigit(current) || Character.isWhitespace(current)
                    || current == '_' || current == '-') {
                result.append(current);
            } else {
                result.append('_');
            }
        }
        return collapseRuns(result.toString()).replaceAll("^[ _]+|[ _]+$", "");
    }

    private static boolean hasMp3InChildDirectory(Path directory, List<Path> allDirectories) {
        for (Path descendant : allDirectories) {
            if (descendant.equals(directory) || !descendant.startsWith(directory)) {
                continue;
            }

            try (Stream<Path> files = Files.list(descendant)) {
                if (files.filter(Files::isRegularFile)
                        .anyMatch(MP3FilenameCleaner::isMp3)) {
                    return true;
                }
            } catch (IOException exception) {
                // Ignore unreadable descendants and continue scanning.
            }
        }
        return false;
    }
}
