package com.github.superchao9.myopenclaw.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * File Controller
 * Handles file browsing, preview, and download
 *
 * @author superchao9
 * @version 1.0.0
 * @since 2026-03-06
 */

@Slf4j
@RestController
@RequestMapping("/api/v1/files")
public class FileController {

    /**
     * List files in directory
     */
    @GetMapping("/list")
    public Map<String, Object> listFiles(@RequestParam String path) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> files = new ArrayList<>();

        try {
            Path dirPath = Paths.get(path);

            if (!Files.exists(dirPath)) {
                result.put("code", 404);
                result.put("msg", "Path not found: " + path);
                result.put("data", files);
                return result;
            }

            if (!Files.isDirectory(dirPath)) {
                result.put("code", 400);
                result.put("msg", "Not a directory: " + path);
                result.put("data", files);
                return result;
            }

            // Read directory contents
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dirPath)) {
                for (Path entry : stream) {
                    Map<String, Object> fileInfo = new HashMap<>();
                    BasicFileAttributes attrs = Files.readAttributes(entry, BasicFileAttributes.class);

                    fileInfo.put("name", entry.getFileName().toString());
                    fileInfo.put("path", entry.toString());
                    fileInfo.put("type", Files.isDirectory(entry) ? "directory" : "file");
                    fileInfo.put("size", attrs.size());
                    fileInfo.put("modifiedTime", attrs.lastModifiedTime().toString());

                    files.add(fileInfo);
                }
            }

            // Sort: directories first, then files, sorted by name
            files.sort((a, b) -> {
                boolean aIsDir = "directory".equals(a.get("type"));
                boolean bIsDir = "directory".equals(b.get("type"));
                if (aIsDir != bIsDir) {
                    return aIsDir ? -1 : 1;
                }
                return ((String) a.get("name")).compareToIgnoreCase((String) b.get("name"));
            });

            result.put("code", 200);
            result.put("msg", "success");
            result.put("data", files);

        } catch (Exception e) {
            log.error("List files error: {}", e.getMessage());
            result.put("code", 500);
            result.put("msg", "Failed to read directory: " + e.getMessage());
            result.put("data", files);
        }

        return result;
    }

    /**
     * Get file content
     */
    @GetMapping("/content")
    public Map<String, Object> getFileContent(@RequestParam String path) {
        Map<String, Object> result = new HashMap<>();

        try {
            Path filePath = Paths.get(path);

            if (!Files.exists(filePath)) {
                result.put("code", 404);
                result.put("msg", "File not found");
                return result;
            }

            if (Files.isDirectory(filePath)) {
                result.put("code", 400);
                result.put("msg", "Cannot read directory content");
                return result;
            }

            // Check file size (limit 10MB)
            long size = Files.size(filePath);
            if (size > 10 * 1024 * 1024) {
                result.put("code", 400);
                result.put("msg", "File too large to read (limit 10MB)");
                return result;
            }

            // Read file content
            String content = Files.readString(filePath, StandardCharsets.UTF_8);

            result.put("code", 200);
            result.put("msg", "success");
            result.put("data", content);

        } catch (Exception e) {
            log.error("Read file error: {}", e.getMessage());
            result.put("code", 500);
            result.put("msg", "Failed to read file: " + e.getMessage());
        }

        return result;
    }

    /**
     * Download file
     */
    @GetMapping("/download")
    public ResponseEntity<byte[]> downloadFile(@RequestParam String path) {
        try {
            Path filePath = Paths.get(path);

            if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
                return ResponseEntity.notFound().build();
            }

            byte[] content = Files.readAllBytes(filePath);
            String fileName = filePath.getFileName().toString();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", fileName);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(content);

        } catch (Exception e) {
            log.error("Download file error: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get system info (username, disk list, etc.)
     */
    @GetMapping("/system-info")
    public Map<String, Object> getSystemInfo() {
        Map<String, Object> result = new HashMap<>();

        // Get user home directory
        String userHome = System.getProperty("user.home");
        String userName = System.getProperty("user.name");
        String osName = System.getProperty("os.name");

        // Get all drives (Windows)
        List<String> drives = new ArrayList<>();
        if (osName.toLowerCase().contains("windows")) {
            File[] roots = File.listRoots();
            for (File root : roots) {
                drives.add(root.getAbsolutePath());
            }
        }

        // Build default workspace path
        String defaultWorkspace = userHome + File.separator + ".openclaw" + File.separator + "workspace";

        result.put("code", 200);
        result.put("msg", "success");
        result.put("data", Map.of(
                "userHome", userHome,
                "userName", userName,
                "osName", osName,
                "isWindows", osName.toLowerCase().contains("windows"),
                "drives", drives,
                "defaultWorkspace", defaultWorkspace
        ));

        return result;
    }
}
