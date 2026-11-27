package com.verops.jxs.utility;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public final class ExternalLinkHelper {
    private ExternalLinkHelper() {}

    public static void openUrl(Context context, String url) {
        if (context == null || url == null || url.trim().isEmpty()) return;
        String trimmed = url.trim();
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            trimmed = "https://" + trimmed;
        }
        Uri uri = Uri.parse(trimmed);
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
            Toast.makeText(context, "Blocked unsupported link scheme.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "No browser found to open link.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void copyToClipboard(Context context, String label, String content) {
        if (context == null || content == null) return;
        ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, content));
            Toast.makeText(context, label + " copied.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void shareText(Context context, String subject, String body) {
        if (context == null || body == null) return;
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, subject);
        share.putExtra(Intent.EXTRA_TEXT, LogRedactor.redact(body));
        context.startActivity(Intent.createChooser(share, subject));
    }
}
