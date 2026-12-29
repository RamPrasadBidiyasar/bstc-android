package com.bstcabhyas.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.DisplayMetrics;
import android.util.Log;
import android.widget.ImageView;
import java.io.IOException;
import java.io.InputStream;

/**
 * Pictures of questions and options, from assets/pics. They are black lines on white, so they sit on
 * white in the dark look too.
 */
public final class Pictures {
    private Pictures() {}

    /** tools/pack_bank.py draws two pixels per dp. */
    private static final int DENSITY = DisplayMetrics.DENSITY_XHIGH;
    private static final int PADDING_DP = 8, RADIUS_DP = 10;

    /**
     * Makes a view of one picture at its drawn size, shrunk when it is wider than its parent.
     *
     * @param context     Context of the screen
     * @param name        Picture name from the bank
     * @param maxHeightDp Greatest height, padding included
     * @param description Text for screen readers
     * @return The view; blank when the picture cannot be read
     */
    public static ImageView view(final Context context, final String name, final float maxHeightDp, final String description) {
        ImageView view = new ImageView(context);
        view.setAdjustViewBounds(true);
        view.setMaxHeight(UI.dp(context, maxHeightDp));
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setBackground(UI.rr(context, 0xFFFFFFFF, RADIUS_DP));
        UI.pad(view, PADDING_DP, PADDING_DP, PADDING_DP, PADDING_DP);
        view.setContentDescription(description);
        try (InputStream in = context.getAssets().open("pics/" + name + ".png")) {
            Bitmap picture = BitmapFactory.decodeStream(in);
            picture.setDensity(DENSITY);
            view.setImageBitmap(picture);
        } catch (IOException ex) {
            Log.e("BstcPictures", "could not read picture " + name, ex);
        }
        return view;
    }
}
