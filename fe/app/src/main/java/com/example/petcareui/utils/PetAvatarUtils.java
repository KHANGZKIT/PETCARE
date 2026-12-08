package com.example.petcareui.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import com.example.petcareui.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public final class PetAvatarUtils {

    private static final String AVATAR_DIR = "pet_avatars";

    private static final int[] DOG_AVATARS = new int[]{
            R.drawable.img_pet_mochi,
            R.drawable.img_pet_corgi,
            R.drawable.img_pet_golden,
            R.drawable.img_pet_luu
    };

    private PetAvatarUtils() {
    }

    public static File getCustomAvatarFile(Context context, Long petId) {
        if (context == null || petId == null) return null;
        File dir = new File(context.getApplicationContext().getFilesDir(), AVATAR_DIR);
        return new File(dir, "pet_" + petId + ".jpg");
    }

    public static boolean saveCustomAvatar(Context context, Long petId, Uri sourceUri) {
        if (context == null || petId == null || sourceUri == null) return false;
        File target = getCustomAvatarFile(context, petId);
        if (target == null) return false;
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }
        try (InputStream in = context.getContentResolver().openInputStream(sourceUri)) {
            if (in == null) return false;
            Bitmap decoded = BitmapFactory.decodeStream(in);
            if (decoded == null) return false;
            int maxDim = 512;
            int w = decoded.getWidth();
            int h = decoded.getHeight();
            Bitmap toSave = decoded;
            if (w > maxDim || h > maxDim) {
                float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                toSave = Bitmap.createScaledBitmap(decoded, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
                if (toSave != decoded) {
                    decoded.recycle();
                }
            }
            try (FileOutputStream out = new FileOutputStream(target)) {
                toSave.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
            toSave.recycle();
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void deleteCustomAvatar(Context context, Long petId) {
        File f = getCustomAvatarFile(context, petId);
        if (f != null && f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    public static boolean bindPetAvatar(ImageView imageView, Long petId, int fallbackResId) {
        if (imageView == null) return false;
        File custom = getCustomAvatarFile(imageView.getContext(), petId);
        if (custom != null && custom.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(custom.getAbsolutePath());
            if (bmp != null) {
                imageView.setImageBitmap(bmp);
                return true;
            }
        }
        if (fallbackResId != 0) {
            imageView.setImageResource(fallbackResId);
        }
        return false;
    }

    public static int resolvePetAvatar(Long petId, String petName, String species, String breed) {
        String combined = ((species != null ? species : "") + " "
                + (breed != null ? breed : "") + " "
                + (petName != null ? petName : "")).toLowerCase(Locale.ROOT);

        if (combined.contains("mèo") || combined.contains("meo") || combined.contains("cat")
                || combined.contains("anh lông ngắn") || combined.contains("british")
                || combined.contains("scottish") || combined.contains("bông")
                || combined.contains("mimi") || combined.contains("miu")) {
            if (combined.contains("anh") || combined.contains("british")
                    || combined.contains("scottish") || combined.contains("miu")) {
                return R.drawable.img_pet_cat_british;
            }
            if (combined.contains("mướp") || combined.contains("tabby") || combined.contains("bông")) {
                return R.drawable.img_pet_bong;
            }
            return (petId != null && petId % 2 == 0)
                    ? R.drawable.img_pet_cat_british
                    : R.drawable.img_pet_bong;
        }

        if (combined.contains("thỏ") || combined.contains("rabbit")
                || combined.contains("hamster") || combined.contains("chuột")
                || combined.contains("chim") || combined.contains("bò sát")
                || combined.contains("khác")) {
            return R.drawable.img_pet_other;
        }

        if (combined.contains("pomeranian") || combined.contains("phốc") || combined.contains("phoc")
                || combined.contains("mochi")) {
            return R.drawable.img_pet_mochi;
        }
        if (combined.contains("corgi")) {
            return R.drawable.img_pet_corgi;
        }
        if (combined.contains("golden") || combined.contains("labrador")
                || combined.contains("husky") || combined.contains("samoyed")
                || combined.contains("alaska")) {
            return R.drawable.img_pet_golden;
        }
        if (combined.contains("shiba") || combined.contains("poodle")
                || combined.contains("beagle") || combined.contains("pug")
                || combined.contains("lưu") || combined.contains("luu")
                || combined.contains("lulu")) {
            return R.drawable.img_pet_luu;
        }

        long seed = petId != null ? Math.abs(petId) : Math.abs((long) combined.hashCode());
        return DOG_AVATARS[(int) (seed % DOG_AVATARS.length)];
    }
}
