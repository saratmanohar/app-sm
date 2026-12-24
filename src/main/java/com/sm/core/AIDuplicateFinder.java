package com.sm.core;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AIDuplicateFinder {

    // 0.75 means files matching 75% or higher are flagged as potential duplicates
    private static final double SIMILARITY_THRESHOLD = 0.75;
    private static int duplicatesMovedCount = 0;
    private static int duplicatesGroupsProcessed = 0;

    public static void main(String[] args) {
        String folderPath = "C:\\Users\\Sarath\\eclipse-selenium4\\app-sm\\Downloads\\Mix in Malayalam";
        processInteractiveDuplicates(folderPath);
    }

    public static void processInteractiveDuplicates(String folderPath) {
        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            System.err.println("Invalid directory path: " + folderPath);
            return;
        }

        File[] files = folder.listFiles();
        if (files == null || files.length == 0) {
            System.out.println("No files found.");
            return;
        }

        // Create backup folder for safe deletion
        String backupFolderName = "duplicates-backup-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        File backupFolder = new File(folder, backupFolderName);
        if (!backupFolder.exists()) {
            backupFolder.mkdirs();
        }
        System.out.println("Backup folder created: " + backupFolder.getAbsolutePath());
        System.out.println("Duplicates will be moved here for safe deletion\n");

        // Clean titles to strip sequence numbers and trailing [ID] expressions
        Pattern filePattern = Pattern.compile("^\\d+_(.*?)(?:\\s*\\[.*\\])?\\.mp3$", Pattern.CASE_INSENSITIVE);
        Map<String, File> songMap = new LinkedHashMap<>();

        for (File file : files) {
            if (file.isFile() && file.getName().toLowerCase().endsWith(".mp3")) {
                Matcher matcher = filePattern.matcher(file.getName());
                if (matcher.find()) {
                    String cleanName = matcher.group(1).replace("_", " ").trim().toLowerCase();
                    songMap.put(cleanName, file);
                }
            }
        }

        List<String> titles = new ArrayList<>(songMap.keySet());
        Set<String> processed = new HashSet<>();
        Scanner scanner = new Scanner(System.in);

        System.out.println("--- Starting AI-Powered Duplicate Detection ---");
        System.out.println("Total files scanned: " + files.length);
        System.out.println("Unique song titles found: " + songMap.size() + "\n");

        for (int i = 0; i < titles.size(); i++) {
            String titleA = titles.get(i);
            if (processed.contains(titleA)) continue;

            List<File> duplicateGroup = new ArrayList<>();
            duplicateGroup.add(songMap.get(titleA));

            for (int j = i + 1; j < titles.size(); j++) {
                String titleB = titles.get(j);
                if (processed.contains(titleB)) continue;

                double score = calculateSimilarity(titleA, titleB);
                if (score >= SIMILARITY_THRESHOLD) {
                    duplicateGroup.add(songMap.get(titleB));
                    processed.add(titleB);
                }
            }

            // If duplicates are detected, prompt the user choice immediately
            if (duplicateGroup.size() > 1) {
                handleUserChoice(duplicateGroup, scanner, backupFolder);
            }
            processed.add(titleA);
        }

        System.out.println("\n==================================================");
        System.out.println("✓ Scan and cleanup session completed successfully!");
        System.out.println("  Groups processed: " + duplicatesGroupsProcessed);
        System.out.println("  Duplicate files moved to backup: " + duplicatesMovedCount);
        System.out.println("  Backup location: " + backupFolder.getAbsolutePath());
        System.out.println("==================================================\n");
        scanner.close();
    }

    private static void handleUserChoice(List<File> duplicateGroup, Scanner scanner, File backupFolder) {
        System.out.println("\n==================================================");
        System.out.println("[Potential Duplicate Group #" + (duplicatesGroupsProcessed + 1) + " Found]");
        System.out.println("Similarity Score: 75%+ match detected\n");
        
        // Print tracks with index items so you can pick which one to keep
        for (int i = 0; i < duplicateGroup.size(); i++) {
            File file = duplicateGroup.get(i);
            long size = file.length() / 1024; // Size in KB
            System.out.println("[" + (i + 1) + "] " + file.getName() + " (" + size + " KB)");
        }
        System.out.println("[S] Skip this group (Keep all files)");
        System.out.print("Enter the item number to KEEP (all others will be moved to backup): ");

        String input = scanner.nextLine().trim().toLowerCase();

        if (input.equals("s")) {
            System.out.println(">>> Group skipped. No changes made.");
            return;
        }

        try {
            int keepIndex = Integer.parseInt(input) - 1;
            if (keepIndex >= 0 && keepIndex < duplicateGroup.size()) {
                File fileToKeep = duplicateGroup.get(keepIndex);
                int movedCount = 0;
                
                for (int i = 0; i < duplicateGroup.size(); i++) {
                    if (i != keepIndex) {
                        File fileToMove = duplicateGroup.get(i);
                        try {
                            // Safe move to backup folder
                            File backupFile = new File(backupFolder, fileToMove.getName());
                            Files.move(fileToMove.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                            System.out.println("  ✓ Moved to backup: " + fileToMove.getName());
                            movedCount++;
                            duplicatesMovedCount++;
                        } catch (IOException e) {
                            System.err.println("  ✗ Failed to move: " + fileToMove.getName() + " - " + e.getMessage());
                        }
                    }
                }
                System.out.println("✓ Kept: " + fileToKeep.getName());
                System.out.println("  [" + movedCount + " duplicate(s) moved to backup]");
                duplicatesGroupsProcessed++;
            } else {
                System.out.println("⚠ Invalid number. Skipping group to protect files.");
            }
        } catch (NumberFormatException e) {
            System.out.println("⚠ Invalid input. Skipping group to protect files.");
        }
    }

    private static double calculateSimilarity(String s1, String s2) {
        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) return 1.0;
        
        int[] costs = new int[s2.length() + 1];
        for (int i = 0; i <= s1.length(); i++) {
            int lastValue = i;
            for (int j = 0; j <= s2.length(); j++) {
                if (i == 0) {
                    costs[j] = j;
                } else if (j > 0) {
                    int newValue = costs[j - 1];
                    if (s1.charAt(i - 1) != s2.charAt(j - 1)) {
                        newValue = Math.min(Math.min(newValue, lastValue), costs[j]) + 1;
                    }
                    costs[j - 1] = lastValue;
                    lastValue = newValue;
                }
            }
            if (i > 0) costs[s2.length()] = lastValue;
        }
        return (maxLength - costs[s2.length()]) / (double) maxLength;
    }
}
