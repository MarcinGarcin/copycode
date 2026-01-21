package com.demo;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public class Main {

    private static final Set<String> EXCLUDED_DIRS = Set.of(".git", ".idea", "node_modules");
    
    private static final Set<String> TEXT_EXTENSIONS = Set.of(
        "txt", "md", "markdown", "rst", "adoc", "tex",
        "html", "htm", "css", "scss", "less", "svg",
        "js", "jsx", "ts", "tsx", "vue", "json",
        "xml", "yml", "yaml", "toml", "ini", "properties",
        "csv", "tsv", "sql", "graphql", "env", "config", "conf",
        "java", "kt", "kts", "groovy", "scala",
        "py", "rb", "php", "pl", "pm",
        "c", "cpp", "cc", "cxx", "h", "hpp", "cs",
        "go", "rs", "swift", "lua", "r", "m",
        "sh", "bash", "zsh", "bat", "cmd", "ps1",
        "dockerfile", "gitignore", "gradle", "pom"
    );
    
    private static final Set<String> BINARY_EXTENSIONS = Set.of(
        "jpg", "jpeg", "png", "gif", "bmp", "tiff", "ico", "webp", "heic", "raw",
        "mp4", "mkv", "mov", "avi", "wmv", "flv", "webm", "m4v", "mpeg", "3gp",
        "mp3", "wav", "aac", "flac", "ogg", "wma", "m4a", "aiff", "mid", "midi",
        "zip", "tar", "gz", "rar", "7z", "bz2", "xz", "iso", "jar", "war", "ear",
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp",
        "exe", "dll", "so", "o", "obj", "class", "lib", "bin", "dat", "db", "sqlite",
        "psd", "ai", "indd", "sketch", "fig", "blend", "fbx", "stl", "dwg", "dxf",
        "eot", "ttf", "woff", "woff2", "otf"
    );
    
    private static final Set<String> TEXT_FILENAMES = Set.of(
        "makefile", "dockerfile", "containerfile", "readme", "license",
        "licence", "authors", "changelog", "contributing", "copying",
        "install", "todo", "news", "vagrantfile", "gemfile", "rakefile",
        "procfile", "brewfile", "justfile", "taskfile", "cmakelists.txt"
    );

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java DirectoryCrawler <directory-path>");
            System.exit(1);
        }

        Path rootPath = Paths.get(args[0]).toAbsolutePath().normalize();
        if (!Files.isDirectory(rootPath)) {
            System.err.println("Error: " + args[0] + " is not a valid directory");
            System.exit(1);
        }

        StringBuilder result = new StringBuilder();
        List<Path> files = collectFiles(rootPath);
        int processedCount = 0;
        
        for (Path file : files) {
            try {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                result.append("### FILE: ").append(file.toAbsolutePath()).append(" ###\n");
                result.append(content);
                if (!content.endsWith("\n")) {
                    result.append("\n");
                }
                result.append("\n");
                processedCount++;
            } catch (IOException | OutOfMemoryError e) {
                System.err.println("Warning: Could not read file: " + file);
            }
        }

        String finalContent = result.toString();
        if (finalContent.isEmpty()) {
            System.out.println("No text files in the specified directory.");
            return;
        }

        boolean success = copyToClipboard(finalContent);
        if (success) {
            System.out.println("Content copied to clipboard successfully!");
            System.out.println("Files processed: " + processedCount);
            System.out.println("Total size: " + formatSize(finalContent.length()));
        }
    }

    private static List<Path> collectFiles(Path rootPath) {
        List<Path> files = new ArrayList<>();
        try {
            Files.walkFileTree(rootPath, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    Path fileName = dir.getFileName();
                    if (fileName != null && EXCLUDED_DIRS.contains(fileName.toString())) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (attrs.isRegularFile() && shouldIncludeFile(file)) {
                        files.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            System.err.println("Error walking directory tree: " + e.getMessage());
        }
        Collections.sort(files);
        return files;
    }

    private static boolean shouldIncludeFile(Path file) {
        String fileName = file.getFileName().toString();
        String lowerName = fileName.toLowerCase();
        
        if (TEXT_FILENAMES.contains(lowerName)) {
            return true;
        }
        
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot == -1 || lastDot == fileName.length() - 1) {
            return isLikelyTextFile(file);
        }
        
        String extension = fileName.substring(lastDot + 1).toLowerCase();
        
        if (BINARY_EXTENSIONS.contains(extension)) {
            return false;
        }
        
        if (TEXT_EXTENSIONS.contains(extension)) {
            return true;
        }
        
        return isLikelyTextFile(file);
    }
    
    private static boolean isLikelyTextFile(Path file) {
        try {
            long size = Files.size(file);
            if (size == 0) {
                return true;
            }
            if (size > 10 * 1024 * 1024) {
                return false;
            }
            byte[] bytes = new byte[8192];
            int bytesRead;
            try (InputStream is = Files.newInputStream(file)) {
                bytesRead = is.read(bytes);
            }
            if (bytesRead <= 0) {
                return true;
            }
            for (int i = 0; i < bytesRead; i++) {
                if (bytes[i] == 0) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean copyToClipboard(String content) {
        try {
            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
                StringSelection selection = new StringSelection(content);
                clipboard.setContents(selection, null);
                return true;
            }
        } catch (Exception e) {
            System.err.println("AWT clipboard not available, trying native tools...");
        }

        if (tryNativeClipboard("wl-copy", content)) {
            return true;
        }

        if (tryNativeClipboard("xclip", content, "-selection", "clipboard")) {
            return true;
        }

        if (tryNativeClipboard("xsel", content, "--clipboard", "--input")) {
            return true;
        }

        System.err.println("Failed to copy to clipboard.");
        System.err.println("For Wayland: sudo dnf install wl-clipboard");
        return false;
    }

    private static boolean tryNativeClipboard(String command, String content, String... args) {
        try {
            List<String> cmdList = new ArrayList<>();
            cmdList.add(command);
            cmdList.addAll(Arrays.asList(args));
            
            ProcessBuilder pb = new ProcessBuilder(cmdList);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            
            Thread convergingThread = new Thread(() -> {
                try {
                    InputStream is = process.getInputStream();
                    while (is.read() != -1) {}
                } catch (IOException ignored) {}
            });
            convergingThread.start();
            
            try (OutputStream os = process.getOutputStream()) {
                byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
                int offset = 0;
                int chunkSize = 8192;
                while (offset < bytes.length) {
                    int len = Math.min(chunkSize, bytes.length - offset);
                    os.write(bytes, offset, len);
                    offset += len;
                }
                os.flush();
            }
            
            boolean finished = process.waitFor(30, java.util.concurrent.TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }
            
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.2f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }
}