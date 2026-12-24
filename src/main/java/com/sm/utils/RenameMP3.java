package com.sm.utils;

import java.io.File;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RenameMP3 {
    public static void main(String[] args) {
        // Change this to your actual MP3 folder path
        String folderPath = "E:\\Music\\3_Malayalam\\100 MAL"; 
        
        File folder = new File(folderPath);
        
        if (!folder.exists() || !folder.isDirectory()) {
            System.out.println("Error: Invalid folder path!");
            return;
        }

        // Filter to only process .mp3 files
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".mp3"));

        if (files == null || files.length == 0) {
            System.out.println("No MP3 files found in the directory.");
            return;
        }

        // Regex pattern: matches digits at the start, followed by an underscore, and the rest
        Pattern pattern = Pattern.compile("^(\\d+)(_.*)");

        int successCount = 0;

        for (File file : files) {
            String oldName = file.getName();
            Matcher matcher = pattern.matcher(oldName);

            if (matcher.find()) {
                String numberPart = matcher.group(1);
                String restOfName = matcher.group(2); // This includes the underscore and the rest

                // Skip if the number part is already 4 or more digits
                if (numberPart.length() >= 4) {
                    continue; 
                }

                try {
                    // Pad the number part to exactly 4 digits
                    String newNumberPart = String.format("%04d", Integer.parseInt(numberPart));
                    String newName = newNumberPart + restOfName;

                    File newFile = new File(folder, newName);
                    
                    if (file.renameTo(newFile)) {
                        System.out.println("Renamed: " + oldName + " -> " + newName);
                        successCount++;
                    } else {
                        System.out.println("Failed to rename: " + oldName);
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Skipping invalid number format in file: " + oldName);
                }
            }
        }
        
        System.out.println("\nFinished! Successfully renamed " + successCount + " files.");
    }
}
