package com.gather.app.ui;

import android.net.Uri;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;

import com.gather.app.R;
import com.gather.app.util.Async;
import com.gather.app.util.Images;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Multimedia bonus: a picture from the gallery or from the camera application.
 * Neither needs a permission: the user chooses one picture and Android gives us only that one.
 * Create it in a field of the screen (Android requires the registration before the screen starts).
 */
class ImagePicker {
    private final Supplier<BaseActivity> screen;
    private final boolean square;
    private final Consumer<String> chosen;
    private final ActivityResultLauncher<PickVisualMediaRequest> gallery;
    private final ActivityResultLauncher<Uri> camera;
    /** Id of the shown picture; "isNew" when it must still be uploaded. */
    String imageId;
    boolean isNew;

    /** For a form that contains image_picker.xml. */
    ImagePicker(BaseActivity form) {
        this(form, () -> form, false, id -> Images.show(form.findViewById(R.id.image), id));
    }

    /** @param chosen receives the id of the new picture, already copied into the app */
    ImagePicker(ActivityResultCaller owner, Supplier<BaseActivity> screen, boolean square, Consumer<String> chosen) {
        this.screen = screen;
        this.square = square;
        this.chosen = chosen;
        gallery = owner.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::use);
        camera = owner.registerForActivityResult(new ActivityResultContracts.TakePicture(), taken -> {
            if (taken) {
                use(photo());
            }
        });
    }

    void connect(String current) {
        imageId = current;
        Images.show(screen.get().findViewById(R.id.image), current);
        screen.get().click(R.id.gallery, this::fromGallery);
        screen.get().click(R.id.camera, this::fromCamera);
    }

    void fromGallery() {
        gallery.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
    }

    void fromCamera() {
        try {
            camera.launch(photo());
        } catch (android.content.ActivityNotFoundException e) {
            screen.get().message(screen.get().getString(R.string.no_app));
        }
    }

    private Uri photo() {
        File folder = new File(screen.get().getCacheDir(), "camera");
        folder.mkdirs();
        return FileProvider.getUriForFile(screen.get(), "com.gather.app.files", new File(folder, "photo.jpg"));
    }

    private void use(Uri uri) {
        if (uri == null) {
            return; // the user changed their mind
        }
        BaseActivity a = screen.get();
        Async.load(() -> {
            try {
                return Images.importFrom(a, uri, square);
            } catch (IOException | SecurityException e) {
                return null;
            }
        }, id -> {
            if (id == null) {
                a.message(a.getString(R.string.err_picture));
            } else {
                imageId = id;
                isNew = true;
                chosen.accept(id);
            }
        });
    }
}
