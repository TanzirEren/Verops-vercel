package com.verops.jxs.utility;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import androidx.documentfile.provider.DocumentFile;
import com.verops.jxs.model.AppModels;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class SafDirectoryScanner {
    private static final int MAX_FILES = 600;
    private static final long MAX_TOTAL_BYTES = 35L * 1024L * 1024L;

    private SafDirectoryScanner() {}

    public static List<AppModels.LocalProjectFile> scanTree(Context context, Uri treeUri) throws IOException {
        DocumentFile root = DocumentFile.fromTreeUri(context, treeUri);
        if (root == null || !root.exists() || !root.isDirectory()) {
            throw new IOException("Selected folder is inaccessible.");
        }
        List<AppModels.LocalProjectFile> result = new ArrayList<>();
        long[] totalBytes = new long[]{0L};
        walkDirectory(context.getContentResolver(), root, "", result, totalBytes);
        if (result.isEmpty()) {
            throw new IOException("Selected folder contains no deployable files.");
        }
        return result;
    }

    private static void walkDirectory(ContentResolver resolver, DocumentFile dir, String prefix,
                                      List<AppModels.LocalProjectFile> out, long[] totalBytes) throws IOException {
        DocumentFile[] children = dir.listFiles();
        for (DocumentFile child : children) {
            String name = child.getName();
            if (name == null || shouldSkipName(name)) {
                continue;
            }
            String relPath = prefix.isEmpty() ? name : prefix + "/" + name;
            if (child.isDirectory()) {
                walkDirectory(resolver, child, relPath, out, totalBytes);
            } else if (child.isFile()) {
                if (out.size() >= MAX_FILES) {
                    throw new IOException("Project exceeds mobile upload limit of " + MAX_FILES + " files.");
                }
                byte[] bytes = readAllBytes(resolver, child.getUri());
                totalBytes[0] += bytes.length;
                if (totalBytes[0] > MAX_TOTAL_BYTES) {
                    throw new IOException("Project exceeds 35 MB mobile upload limit.");
                }
                out.add(new AppModels.LocalProjectFile(relPath, bytes, Sha1Utils.sha1Hex(bytes), bytes.length));
            }
        }
    }

    private static boolean shouldSkipName(String name) {
        return "node_modules".equals(name)
                || ".git".equals(name)
                || ".next".equals(name)
                || ".vercel".equals(name)
                || "build".equals(name)
                || ".DS_Store".equals(name);
    }

    private static byte[] readAllBytes(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream is = resolver.openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Unable to read file: " + uri);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        }
    }
}
