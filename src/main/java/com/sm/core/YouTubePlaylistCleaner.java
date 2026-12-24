package com.sm.core;

import java.io.File;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class YouTubePlaylistCleaner {

    public static void main(String[] args) {
        String folderPath = "E:\\Music\\3_Malayalam\\100 MAL";
        processFolder(folderPath);
    }

    public static void processFolder(String folderPath) {
        File folder = new File(folderPath);

        if (!folder.exists() || !folder.isDirectory()) {
            System.err.println("Invalid directory path: " + folderPath);
            return;
        }

        File[] files = folder.listFiles();
        if (files == null || files.length == 0) {
            System.out.println("No files found in the directory.");
            return;
        }

        // Regex to parse: Group 1 = Seq Number, Group 2 = Song Name, Group 3 = YouTube ID
        // Expected format: NUMBER_SONGNAME[ID].mp3
        Pattern filePattern = Pattern.compile("^(\\d+)_(.*?)\\[([^\\]]+)\\]\\.mp3$", Pattern.CASE_INSENSITIVE);

        // Map to keep track of unique IDs and their corresponding File object
        // If a duplicate ID is found, we keep the one with the smaller sequence number (or first found)
        Map<String, File> uniqueSongsMap = new LinkedHashMap<>();
        List<File> duplicatesToDelete = new ArrayList<>();

        for (File file : files) {
            if (file.isFile() && file.getName().toLowerCase().endsWith(".mp3")) {
                Matcher matcher = filePattern.matcher(file.getName());
                if (matcher.find()) {
                    String ytId = matcher.group(3);
                    if (uniqueSongsMap.containsKey(ytId)) {
                        duplicatesToDelete.add(file);
                    } else {
                        uniqueSongsMap.put(ytId, file);
                    }
                } else {
                    System.out.println("Skipping file (does not match expected format): " + file.getName());
                }
            }
        }

        // Task 1: Delete duplicate songs
        System.out.println("--- Task 1: Deleting Duplicates ---");
        for (File duplicate : duplicatesToDelete) {
            System.out.println("Deleting duplicate file: " + duplicate.getName());
            // if (duplicate.delete()) {
            //     System.out.println("Deleted duplicate file: " + duplicate.getName());
            // } else {
            //     System.err.println("Failed to delete duplicate file: " + duplicate.getName());
            // }
        }

        // Task 2: Reset sequencing and ensure 4-digit formatting
        System.out.println("\n--- Task 2: Resetting Sequence Numbers ---");
        
        // Get the remaining unique files and sort them by their original sequence number to maintain current order
        List<File> remainingFiles = new ArrayList<>(uniqueSongsMap.values());
        remainingFiles.sort((f1, f2) -> {
            int seq1 = getSequenceNumber(f1.getName(), filePattern);
            int seq2 = getSequenceNumber(f2.getName(), filePattern);
            return Integer.compare(seq1, seq2);
        });

        int newSequence = 1;
        for (File file : remainingFiles) {
            Matcher matcher = filePattern.matcher(file.getName());
            if (matcher.find()) {
                String songName = matcher.group(2);
                String ytId = matcher.group(3);

                // Format sequence to 4 digits (e.g., 0001)
                String formattedSeq = String.format("%04d", newSequence);
                String newFileName = formattedSeq + "_" + songName + "[" + ytId + "].mp3";

                File newFile = new File(folder, newFileName);
                
                // Rename if the name actually changes
                if (!file.getName().equals(newFileName)) {
                    if (file.renameTo(newFile)) {
                        System.out.println("Renamed: " + file.getName() + " -> " + newFileName);
                    } else {
                        System.err.println("Failed to rename: " + file.getName());
                    }
                } else {
                    System.out.println("Already correctly named: " + file.getName());
                }
                newSequence++;
            }
        }
        System.out.println("\nProcess completed successfully.");
    }

    private static int getSequenceNumber(String fileName, Pattern pattern) {
        Matcher matcher = pattern.matcher(fileName);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return Integer.MAX_VALUE; // Push unmatched files to the end
    }
}
