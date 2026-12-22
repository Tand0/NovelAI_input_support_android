package com.github.tand0.naiview.image;

import com.github.tand0.naiview.R;

import com.github.tand0.naiview.MyApplication;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.github.tand0.naiview.adapter.UriEtc;

/**
 * Handles swipes on the image view: move to the previous / next image of the media store,
 * open the image list, open the moving image viewer, or show the dialog (tap).
 * Also saves the current image with the Storage Access Framework.
 * @author T.Ando
 */
public class ImageJumper {
    /** activity */
    private final ComponentActivity activity;
    /** image view */
    private final ImageJumperCallBack callback;
    /** squared minimum distance (pixels^2) recognized as a swipe; shorter moves are taps */
    public final float SWIPE_DISTANCE = 45.0f * 45.0f;
    /** launcher of {@link ImageListActivity} */
    private final ActivityResultLauncher<Intent> resultImageListLauncher;
    /** launcher of the "create document" picker for saving the image */
    private final ActivityResultLauncher<Intent> resultLauncherSave;
    /** permissions to read the photos. On Android 14+ the user may allow only some photos */
    private static final String[] PHOTO_PERMISSIONS = {
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    };
    /** launcher of the photo permission request */
    private final ActivityResultLauncher<String[]> readImagesPermissionLauncher;
    /** true while the user is changing the selected photos ({@link #requestPhotoSelection()}) */
    private boolean reselecting = false;

    /** enum swipe flag */
    public enum SWIPE_FLAG {
        /** nothing */
        NONE,
        /** previous image (newer) */
        MOVE_BACK,
        /** next image (older) */
        MOVE_FORWARD,
        /** open the image list */
        IMAGE_LIST,
        /** show the dialog */
        SHOW_DIALOG,
        /** zoomed by pinch; swipes move the image */
        EXPAND,
        /** open the moving image viewer */
        DOWN_SELECT
    }

    /** swipe flag */
    protected SWIPE_FLAG swipeFlag = SWIPE_FLAG.NONE;

    /**
     * constructor. Must be called before the activity is started (registers activity result launchers).
     * @param activity activity
     * @param callback image view
     */
    public ImageJumper(@NonNull ComponentActivity activity, @NonNull ImageJumperCallBack callback) {
        this.activity = activity;
        this.callback = callback;
        //
        resultImageListLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        loadForASFResult();
                    }
                });
        //
        resultLauncherSave = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        Intent resultData  = result.getData();
                        if (resultData  != null) {
                            Uri uri = resultData.getData();
                            if (uri != null) {
                                this.saveForASFResult(uri);
                            }
                        }
                    }
                });

        readImagesPermissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> onPhotoPermissionResult());
    }

    /**
     * square
     * @param sqrt value
     * @return value * value
     */
    private float getDirectionSquared(float sqrt) {
        return sqrt * sqrt;
    }

    /**
     * decide the action from the total scroll distance of a gesture and execute it
     * @param directionX total scroll distance x (GestureDetector distance: positive to the left)
     * @param directionY total scroll distance y (GestureDetector distance: positive upward)
     */
    public void jump(float directionX, float directionY) {
        final float dx = getDirectionSquared(directionX);
        final float dy = getDirectionSquared(directionY);
        final SWIPE_FLAG state;
        final MyApplication a = (MyApplication)activity.getApplication();
        if (a.getDownloadFlag()) {
            state = SWIPE_FLAG.SHOW_DIALOG;
        } else if ((dy < SWIPE_DISTANCE) && (dx < SWIPE_DISTANCE)) {
            state = SWIPE_FLAG.SHOW_DIALOG;
        } else {
            state = dx < dy ?
                    (directionY < 0 ? SWIPE_FLAG.IMAGE_LIST : SWIPE_FLAG.DOWN_SELECT) :
                    (directionX < 0 ? SWIPE_FLAG.MOVE_BACK : SWIPE_FLAG.MOVE_FORWARD);
        }
        jump(state);
    }

    /**
     * execute the action
     * @param state action
     */
    public void jump(final SWIPE_FLAG state) {
        try {
            switch (state) {
                case SHOW_DIALOG:
                    // the dialog (back, share, save) does not need the photo permission
                    callback.onClearImage();
                    swipeFlag = state;
                    callback.onMyShowDialog();
                    break;
                case IMAGE_LIST:
                case MOVE_BACK:
                case MOVE_FORWARD:
                    callback.onClearImage();
                    swipeFlag = state;
                    onMyFling();
                    break;
                case DOWN_SELECT:
                    callback.onMyDownSelect();
                    break;
                default:
                    break;
            }
        } catch (IllegalStateException e) {
            final MyApplication a =
                    ((MyApplication)activity.getApplication());
            a.appendLog(e.getMessage());
        }
    }

    /**
     * request the photo permission if there is no access, then {@link #onMyNextFling()}.
     * With access to only some photos, the selected photos are used as they are
     * (the user changes them with {@link #requestPhotoSelection()}).
     */
    private void onMyFling() {
        final MyApplication a = ((MyApplication)activity.getApplication());
        a.refreshUriEtcListIfAccessChanged(activity);
        if (MyApplication.getPhotoAccess(activity) == MyApplication.PhotoAccess.NONE) {
            launchPhotoPermission();
        } else {
            onMyNextFling();
        }
    }

    /**
     * ask the user again which photos the app may use.
     * Used when only some photos are allowed. The newest selected photo is shown afterwards.
     */
    public void requestPhotoSelection() {
        reselecting = true;
        launchPhotoPermission();
    }

    /** launch the photo permission request */
    private void launchPhotoPermission() {
        try {
            readImagesPermissionLauncher.launch(PHOTO_PERMISSIONS);
        } catch (IllegalStateException e) {
            reselecting = false;
            final MyApplication a = ((MyApplication)activity.getApplication());
            a.appendLog(e.getMessage());
        }
    }

    /**
     * result of the photo permission request.
     * The image list is built again, because the photos the app may use can have changed.
     */
    private void onPhotoPermissionResult() {
        final MyApplication a = ((MyApplication)activity.getApplication());
        final boolean wasReselecting = reselecting;
        reselecting = false;
        MyApplication.PhotoAccess access = MyApplication.getPhotoAccess(activity);
        a.appendLog("Photo access: " + access);
        if (access == MyApplication.PhotoAccess.NONE) {
            MyApplication.showAccessDeniedDialog(activity,
                    R.string.photo_access_denied_title, R.string.photo_access_denied);
            return;
        }
        a.getUriEtcList().clear();
        if (access == MyApplication.PhotoAccess.PARTIAL) {
            Toast.makeText(activity, R.string.photo_access_partial, Toast.LENGTH_LONG).show();
        }
        if (wasReselecting) {
            // show the newest of the selected photos
            a.setImagePosition(-1);
            swipeFlag = SWIPE_FLAG.MOVE_FORWARD;
        }
        onMyNextFling();
    }

    /**
     * execute the action in {@link #swipeFlag}.
     * The media store image list is built here when it is empty.
     */
    private void onMyNextFling() {
        final MyApplication a =
                ((MyApplication)activity.getApplication());
        a.setDownloadFlag(false);
        //
        if (a.getUriEtcList().isEmpty()) {
            // remember the media store state, to find new images later
            a.markUriEtcListLoaded(activity);
            ContentResolver cr = activity.getContentResolver();
            Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            String[] projection = new String[]{
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.MIME_TYPE,
                    MediaStore.Images.Media.DATE_ADDED,
                    MediaStore.Images.Media.DATA
            };
            String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC";// ASC or DESC;
            try (Cursor cursor = cr.query(
                    uri, projection, null, null, sortOrder)) {
                if (cursor == null) {
                    throw new IllegalArgumentException("");
                }
                int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                int mimeColumn =
                        cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE);
                // O(1) duplicate check (LinkedList.contains() in the loop was O(n^2))
                Set<Uri> added = new HashSet<>();
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idColumn);
                    String mime = cursor.getString(mimeColumn);
                    if ((mime == null) || !mime.contains("image")) {
                        continue;
                    }
                    Uri contentUri = ContentUris.withAppendedId(uri, id);
                    if (added.add(contentUri)) {
                        a.getUriEtcList().add(new UriEtc(contentUri, mime));
                    }
                }
            } catch (IllegalArgumentException e) {
                // NONE
            } catch (RuntimeException ex) {
                System.out.println(ex.getMessage());
            }
        }
        int max = a.getUriEtcList().size() - 1;
        if (max < 0) {
            a.setImagePosition(-1);
            return;
        }
        // the list may have become shorter (fewer photos selected, images deleted)
        if (max < a.getImagePosition()) {
            a.setImagePosition(max);
        }
        if (swipeFlag == SWIPE_FLAG.MOVE_BACK) {
            int index = a.getImagePosition() - 1;
            a.setImagePosition(index);
            loadForASFResult();
        } else if (swipeFlag == SWIPE_FLAG.MOVE_FORWARD) {
            int index = Math.min(max, a.getImagePosition() + 1);
            a.setImagePosition(index);
            loadForASFResult();
        } else if (swipeFlag == SWIPE_FLAG.IMAGE_LIST) {
            int imagePosition = a.getImagePosition();
            int index = Math.clamp(imagePosition, 0, max);
            a.setImagePosition(index);
            a.appendLog("Action: ImageList");
            Toast.makeText(activity,R.string.action_image_list,Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(activity, ImageListActivity.class);
            resultImageListLauncher.launch(intent);
        }
    }

    /** load the image at {@link MyApplication#getImagePosition()} and show it.
     * Position -1 shows the default image, a position below -1 closes the activity.
     */
    private void loadForASFResult() {
        final MyApplication a =((MyApplication)activity.getApplication());
        int position = a.getImagePosition();
        if (position == -1) {
            a.setImageBuffer(null);
            callback.onMyLoadBitmap();
            return;
        } else if (position < -1) {
            a.setImagePosition(-1);
            activity.finish();
            return;
        }
        int max = a.getUriEtcList().size() - 1;
        if ((max < 0) || (max < position)) {
            return;
        }
        UriEtc uriEtc = a.getUriEtcList().get(position);
        MyApplication application = (MyApplication) activity.getApplication();
        application.load(activity,uriEtc.uri,uriEtc.mime);
        callback.onMyLoadBitmap();
    }
    /** open the "create document" picker to save the current image.
     * The file name is the current date and time.
     * Used by Storage Access Framework
     */
    protected void saveForASF() {
        MyApplication a = (MyApplication) activity.getApplication();
        //
        Date date = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss_SSS", Locale.ENGLISH);
        String ext = this.getImageExt(a.getImageMimeType());
        String title = sdf.format(date) + ext;
        //
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(a.getImageMimeType())
                .putExtra(Intent.EXTRA_TITLE,title);
        //
        resultLauncherSave.launch(intent);
    }

    /** save for call back. Write the image and reset the image list
     * so that the saved image appears at the top.
     * Used by Storage Access Framework
     * @param uri uri of the file to write
     */
    private void saveForASFResult(Uri uri) {
        MyApplication a = (MyApplication) activity.getApplication();
        a.savingImageBuffer(uri);
        a.setImagePosition(0);
        a.getUriEtcList().clear();
        a.setDownloadFlag(false);
    }


    /**
     * get image extension from mime type
     * @param mimeType mime type
     * @return extension
     */
    public String getImageExt(String mimeType) {
        String ext;
        if (mimeType.contains(MyApplication.IMAGE_PNG)) {
            ext = ".png";
        } else if (mimeType.contains(MyApplication.IMAGE_GIF)) {
            ext = ".gif";
        } else {
            //"image/jpeg" or jpg
            ext = ".jpg";
        }
        return ext;
    }
}