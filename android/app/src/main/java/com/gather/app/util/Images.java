package com.gather.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ExifInterface;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;

import com.gather.app.sync.ApiClient;
import com.gather.app.sync.ApiException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/** Pictures are files in the app's private folder, named by their id. */
public final class Images {
    private static final int MAX_SIDE = 1600, AVATAR_SIDE = 512;
    /** Pictures already decoded: a list that is redrawn or scrolled shows them at once. At most 24 MB. */
    private static final LruCache<String, Bitmap> RECENT = new LruCache<String, Bitmap>(24 << 20) {
        @Override
        protected int sizeOf(String id, Bitmap b) { return b.getByteCount(); }
    };

    private Images() { }

    private static File folder(Context c) {
        File f = new File(c.getFilesDir(), "images");
        f.mkdirs();
        return f;
    }

    public static File file(Context c, String id) {
        return new File(folder(c), id);
    }

    /**
     * Copies a chosen picture, reduced to a reasonable size. Returns its new id. Background thread.
     * square = profile picture: only the middle is kept, 512 x 512 at most.
     */
    public static String importFrom(Context c, Uri uri, boolean square) throws IOException {
        BitmapFactory.Options size = new BitmapFactory.Options();
        size.inJustDecodeBounds = true;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, size);
        }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = 1;
        while (Math.max(size.outWidth, size.outHeight) / (o.inSampleSize * 2) >= MAX_SIDE) {
            o.inSampleSize *= 2;
        }
        Bitmap bitmap;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, o);
        }
        if (bitmap == null) {
            throw new IOException("Not a picture");
        }
        int turn = rotation(c, uri);
        int w = bitmap.getWidth(), h = bitmap.getHeight();
        if (square) {
            int side = Math.min(w, h);
            bitmap = Bitmap.createBitmap(bitmap, (w - side) / 2, (h - side) / 2, side, side);
            w = h = side;
        }
        float scale = Math.min(1f, (float) (square ? AVATAR_SIDE : MAX_SIDE) / Math.max(w, h));
        Matrix m = new Matrix();
        m.postScale(scale, scale);
        m.postRotate(turn);
        bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), m, true);
        String id = UUID.randomUUID().toString();
        // Saving again as JPEG also removes hidden data such as the place where the photo was taken.
        try (OutputStream out = new FileOutputStream(file(c, id))) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
        }
        return id;
    }

    /** Cameras often save a sideways picture plus a note saying how to turn it. */
    private static int rotation(Context c, Uri uri) throws IOException {
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            switch (new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        }
    }

    /** Shows the picture, downloading it once if this phone does not have it. Hidden when there is none. */
    public static void show(ImageView view, String id) {
        view.setTag(id);
        Bitmap known = id == null ? null : RECENT.get(id);
        view.setImageBitmap(known);
        view.setVisibility(known == null ? View.GONE : View.VISIBLE);
        if (id == null || known != null) {
            return;
        }
        Context c = view.getContext().getApplicationContext();
        Async.load(() -> {
            File f = file(c, id);
            if (!f.exists()) {
                try {
                    new ApiClient(c).download("image.php?id=" + id, f);
                } catch (IOException | ApiException e) {
                    return null; // offline and never downloaded: the screen works without it
                }
            }
            return BitmapFactory.decodeFile(f.getPath());
        }, bitmap -> {
            if (bitmap != null) {
                RECENT.put(id, bitmap);
            }
            if (id.equals(view.getTag())) { // the row may show another item by now
                view.setImageBitmap(bitmap);
                view.setVisibility(bitmap == null ? View.GONE : View.VISIBLE);
            }
        });
    }

    public static void deleteAll(Context c) {
        RECENT.evictAll();
        File[] files = folder(c).listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
    }
}
