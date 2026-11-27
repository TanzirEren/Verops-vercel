package com.verops.jxs.utility;

import android.content.ContentResolver;
import android.net.Uri;
import com.verops.jxs.model.AppModels;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class ZipProjectExtractor {
    private static final int MAX_FILES = 600;
    private static final long MAX_TOTAL_BYTES = 35L * 1024L * 1024L;
    private static final long MAX_SINGLE_FILE_BYTES = 10L * 1024L * 1024L;

    private ZipProjectExtractor() {}

    public static List<AppModels.LocalProjectFile> extractFromUri(ContentResolver resolver, Uri zipUri) throws IOException {
        try (InputStream is = resolver.openInputStream(zipUri)) {
            if (is == null) {
                throw new IOException("Unable to open selected ZIP archive.");
            }
            return extractFromStream(is);
        }
    }

    public static List<AppModels.LocalProjectFile> extractFromStream(InputStream rawStream) throws IOException {
        List<AppModels.LocalProjectFile> rawFiles = new ArrayList<>();
        long totalBytes = 0;

        try (ZipInputStream zis = new ZipInputStream(rawStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zis.closeEntry();
                    continue;
                }
                String normalized = sanitizeZipEntryPath(entry.getName());
                if (normalized == null || shouldIgnorePath(normalized)) {
                    zis.closeEntry();
                    continue;
                }
                if (rawFiles.size() >= MAX_FILES) {
                    throw new IOException("Archive exceeds safe mobile upload limit of " + MAX_FILES + " files.");
                }

                byte[] bytes = readEntryBytes(zis, MAX_SINGLE_FILE_BYTES);
                totalBytes += bytes.length;
                if (totalBytes > MAX_TOTAL_BYTES) {
                    throw new IOException("Extracted project exceeds 35 MB mobile upload limit.");
                }

                String sha = Sha1Utils.sha1Hex(bytes);
                rawFiles.add(new AppModels.LocalProjectFile(normalized, bytes, sha, bytes.length));
                zis.closeEntry();
            }
        }

        if (rawFiles.isEmpty()) {
            throw new IOException("No deployable project files found inside the ZIP archive.");
        }

        return stripCommonSingleRootFolder(rawFiles);
    }

    static String sanitizeZipEntryPath(String name) throws IOException {
        if (name == null) return null;
        String clean = name.replace('\\', '/').trim();
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        if (clean.isEmpty()) return null;
        String[] parts = clean.split("/");
        for (String p : parts) {
            if ("..".equals(p)) {
                throw new IOException("Blocked unsafe path traversal entry in archive: " + name);
            }
        }
        return clean;
    }

    private static boolean shouldIgnorePath(String path) {
        String lower = path.toLowerCase();
        return lower.startsWith("node_modules/")
                || lower.contains("/node_modules/")
                || lower.startsWith(".git/")
                || lower.contains("/.git/")
                || lower.startsWith(".next/")
                || lower.contains("/.next/")
                || lower.startsWith("__macosx/")
                || lower.endsWith(".ds_store");
    }

    private static List<AppModels.LocalProjectFile> stripCommonSingleRootFolder(List<AppModels.LocalProjectFile> files) {
        if (files.size() <= 1) return files;
        String first = files.get(0).getRelativePath();
        int slash = first.indexOf('/');
        if (slash <= 0) return files;
        String rootPrefix = first.substring(0, slash + 1);
        for (AppModels.LocalProjectFile f : files) {
            if (!f.getRelativePath().startsWith(rootPrefix)) {
                return files;
            }
        }
        List<AppModels.LocalProjectFile> stripped = new ArrayList<>(files.size());
        for (AppModels.LocalProjectFile f : files) {
            String rel = f.getRelativePath().substring(rootPrefix.length());
            if (!rel.isEmpty()) {
                stripped.add(new AppModels.LocalProjectFile(rel, f.getBytes(), f.getSha1(), f.getSize()));
            }
        }
        return stripped;
    }

    private static byte[] readEntryBytes(InputStream is, long maxBytes) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        long count = 0;
        while ((read = is.read(buffer)) != -1) {
            count += read;
            if (count > maxBytes) {
                throw new IOException("Single file inside archive exceeds 10 MB limit.");
            }
            baos.write(buffer, 0, read);
        }
        return baos.toByteArray();
    }
}
