package com.verops.jxs.utility;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.verops.jxs.R;

public final class GlassStyleHelper {
    private GlassStyleHelper() {}

    public static void applyOptionalBackdropBlur(View backdropView, boolean lowOverheadMode) {
        if (backdropView == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (lowOverheadMode) {
                backdropView.setRenderEffect(null);
            } else {
                backdropView.setRenderEffect(
                        RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)
                );
            }
        }
    }

    public static void styleDeploymentStateBadge(TextView badge, String state) {
        if (badge == null) return;
        Context ctx = badge.getContext();
        String norm = state != null ? state.toUpperCase() : "QUEUED";
        badge.setText(norm);

        int fgRes;
        int bgRes;
        switch (norm) {
            case "READY":
            case "VERIFIED":
            case "CONNECTED":
            case "ACTIVE":
                fgRes = R.color.status_ready_fg;
                bgRes = R.color.status_ready_bg;
                break;
            case "BUILDING":
            case "INITIALIZING":
            case "PENDING":
                fgRes = R.color.status_building_fg;
                bgRes = R.color.status_building_bg;
                break;
            case "ERROR":
            case "FAILED":
            case "CANCELED":
            case "DISCONNECTED":
                fgRes = R.color.status_error_fg;
                bgRes = R.color.status_error_bg;
                break;
            default:
                fgRes = R.color.status_queued_fg;
                bgRes = R.color.status_queued_bg;
                break;
        }
        badge.setTextColor(ContextCompat.getColor(ctx, fgRes));
        badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes)));
    }
}
