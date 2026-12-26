package com.github.tand0.naiview.image;

import com.github.tand0.naiview.R;

import com.github.tand0.naiview.MyApplication;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Locale;

import com.github.tand0.naiview.miviewer.MIViewerActivity;
import com.github.tand0.naiview.prompt.PromptActivity;

/** my image view.
 * Shows the image buffer of {@link MyApplication}, rotated to fit the screen orientation.
 * Supports pinch zoom / move, and passes swipes / taps to {@link ImageJumper}.
 * @author T.Ando
 */
public class ImageMyView extends androidx.appcompat.widget.AppCompatImageView implements ImageJumperCallBack {

    /** activity */
    private final Activity activity;
    /** application */
    final MyApplication a;
    /** image matrix before zooming (to restore it), null if not zoomed */
    private float[] matrixBaseValue = null;

    /** bitmap width */
    private int bitmapX = 0;

    /** bitmap height */
    private int bitmapY = 0;

    /** detector for click */
    private GestureDetector gestureDetector;

    /** detector for scale */
    private ScaleGestureDetector scaleGestureDetector;

    /** swipe handler */
    private ImageJumper jumper;

    /**
     * constructor
     * @param context activity
     */
    public ImageMyView(@NonNull Context context) {
        this(context, null);
    }

    /**
     * constructor used by the layout inflater
     * @param context activity
     * @param attrs attributes
     */
    public ImageMyView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        this.activity = (Activity)getContext();
        this.a = ((MyApplication)this.activity.getApplication());
    }

    /**
     * set the swipe handler
     * @param jumper swipe handler
     */
    public void setJump(ImageJumper jumper) {
        this.jumper = jumper;
    }

    /** create the gesture detectors. Call from the activity's onCreate(). */
    public void onMyCreate() {
        scaleGestureDetector = new ScaleGestureDetector(activity, mScaleGestureDetector);
        gestureDetector = new GestureDetector(activity, mSimpleOnGestureListener);
    }
    /**
     * on touch event
     * @param event The touch screen event being processed.
     *
     * @return if used then true
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        boolean flag1 = false;
        if ((event.getAction() & MotionEvent.ACTION_MASK) == MotionEvent.ACTION_UP) {
            flag1 = mSimpleOnGestureListener.onUp(event);
        }
        boolean flag2 = gestureDetector.onTouchEvent(event);
        boolean flag3 = scaleGestureDetector.onTouchEvent(event);
        boolean flagAll =  flag1 || flag2 || flag3 || super.onTouchEvent(event);
        if (flagAll) performClick();
        return flagAll;
    }
    /**
     * perform click (for accessibility)
     * @return result of super
     */
    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** repaint data. Decode the image buffer (the default image if empty) and show it. */
    @Override
    public void onMyLoadBitmap() {
        if (a.getImageBuffer() == null) {
            a.updateImageBuffer(activity,null,null);
        }
        if (a.getImageBuffer() == null) {
            return;
        }
        try (InputStream stream = new ByteArrayInputStream(a.getImageBuffer())){
            BitmapFactory.Options options = new BitmapFactory.Options();
            Bitmap bitmap = BitmapFactory.decodeStream(stream, null, options);
            if (bitmap == null) {
                throw new IOException("BitmapFactory is failed");
            }
            bitmapX = bitmap.getWidth();
            bitmapY = bitmap.getHeight();
            // In the first onResume() the view is not laid out yet (size 0),
            // so fall back to the screen size to decide the orientation.
            int viewX = this.getWidth();
            int viewY = this.getHeight();
            if ((viewX == 0) || (viewY == 0)) {
                android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
                viewX = dm.widthPixels;
                viewY = dm.heightPixels;
            }
            if ((bitmapX - bitmapY) != 0) {
                if (((bitmapX - bitmapY) > 0)
                        ^ ((viewX - viewY) > 0) ) {
                    float degrees;
                    if ((bitmapX - bitmapY) > 0) {
                        degrees = -90;
                    } else {
                        degrees = 90;
                    }
                    Matrix m = new Matrix();
                    m.setRotate(degrees,bitmapX,bitmapY);
                    bitmap = Bitmap.createBitmap(bitmap,0,0,bitmapX,bitmapY,m,true);
                }
            }
            this.setImageBitmap(bitmap);
            invalidateImageView();
            //
            // clear
            matrixBaseValue = null;
            //
        } catch (Exception e) {
            a.appendLog(this.getClass().getName() + " onMyResume() failed");
            a.appendLog(e.getMessage());
        }
    }

    /** listener for pinch zoom. Zooming switches to {@link ImageJumper.SWIPE_FLAG#EXPAND}. */
    public ScaleGestureDetector.OnScaleGestureListener mScaleGestureDetector =new ScaleGestureDetector.OnScaleGestureListener() {
        private float touchPointX = 0;
        private float touchPointY = 0;

        @Override
        public boolean onScaleBegin(ScaleGestureDetector detector) {
            jumper.swipeFlag = ImageJumper.SWIPE_FLAG.EXPAND;
            touchPointX = detector.getFocusX();
            touchPointY = detector.getFocusY();
            return true;
        }
        @Override
        public void onScaleEnd(@NonNull ScaleGestureDetector detector) {
            //EMPTY
        }
        @Override
        public boolean onScale(@NonNull ScaleGestureDetector detector) {
            float lastScaleFactor = detector.getScaleFactor();
            imageViewScale(lastScaleFactor, touchPointX, touchPointY);
            return true;
        }
    };
    /** listener for taps and swipes. The direction of a swipe is fixed by its first move (horizontal or vertical). */
    public OnGestureListener mSimpleOnGestureListener = new OnGestureListener() {
        private float directionX = 0;
        private float directionY = 0;
        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            if (jumper.swipeFlag == ImageJumper.SWIPE_FLAG.EXPAND) {
                return false;
            }
            directionX = 0;
            directionY = 0;
            return true;
        }
        @Override
        public void onShowPress(@NonNull MotionEvent e) {
        }
        @Override
        public void onLongPress(@NonNull MotionEvent e) {
        }
        @Override
        public boolean onScroll(@Nullable MotionEvent e1, @NonNull MotionEvent e2,
                                float distanceX, float distanceY) {
            if (jumper.swipeFlag == ImageJumper.SWIPE_FLAG.EXPAND) {
                directionX = 0;
                directionY = 0;
            } else {
                if ((directionX == 0) && (directionY == 0)) {
                    float dx = distanceX * distanceX;
                    float dy = distanceY * distanceY;
                    if (dx < dy) {
                        distanceX = 0;
                        directionY = distanceY;
                    } else {
                        directionX = distanceX;
                        distanceY = 0;
                    }
                } else {
                    if (directionX != 0) {
                        directionX += distanceX;
                        distanceY = 0;
                    } else {
                        distanceX = 0;
                        directionY += distanceY;
                    }
                }
            }
            return imageViewMove(distanceX,distanceY);
        }
        public boolean onUp(@NonNull MotionEvent e) {
            if (jumper.swipeFlag == ImageJumper.SWIPE_FLAG.EXPAND) {
                return false; // Use onDoubleTapEvent() instead
            }
            jumper.jump(directionX,directionY);
            return true;
        }
        @Override
        public boolean onSingleTapUp(@NonNull MotionEvent event) {
            return false; // Use onUp() instead
        }
        @Override
        public boolean onFling(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float velocityX,
                               float velocityY) {
            return false; // Use onUp() instead
        }
        @Override
        public boolean onDoubleTap(@NonNull MotionEvent e) {
            if (jumper.swipeFlag != ImageJumper.SWIPE_FLAG.EXPAND) {
                return false; // Use onUp() instead
            }
            jumper.swipeFlag = ImageJumper.SWIPE_FLAG.NONE;
            return onClearImage();
        }
        @Override
        public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
            return false; // Use onUp() instead
        }
        @Override
        public boolean onDoubleTapEvent(@NonNull MotionEvent e) {
            return false; // Use onUp() instead
        }
    };


    /**
     * repaint. The background is white while zoomed, black otherwise.
     */
    private void invalidateImageView() {
        int color = Color.BLACK;
        if (jumper.swipeFlag == ImageJumper.SWIPE_FLAG.EXPAND) {
            color = Color.WHITE;
        }
        this.setBackgroundColor(color);
        this.invalidate();
    }



    /**
     * remember the image matrix before zooming
     * @param matrix current image matrix
     */
    private void createMatrixBaseValue(Matrix matrix) {
        matrixBaseValue = new float[9];
        matrix.getValues(matrixBaseValue);
    }
    /**
     * zoom the image. The zoom is limited between 0.75 and 4 times of the base.
     * @param lastScaleFactor scale factor of this step
     * @param touchPointX focus x
     * @param touchPointY focus y
     */
    private void imageViewScale(float lastScaleFactor,float touchPointX,float touchPointY) {
        Matrix matrix = this.getImageMatrix();
        if (matrixBaseValue == null) {
            createMatrixBaseValue(matrix);
        }
        float[] matrixLocalValue = new float[9];
        matrix.getValues(matrixLocalValue);
        float baseScale = matrixBaseValue[Matrix.MSCALE_X];
        float localScale = matrixLocalValue[Matrix.MSCALE_X];
        float result = localScale / baseScale;
        if (((result < 0.75f) && (lastScaleFactor < 1.0f)) || ((4.0f < result) && (1.0f < lastScaleFactor))) {
            return;
        }
        matrix.postScale(lastScaleFactor, lastScaleFactor, touchPointX, touchPointY);
        invalidateImageView();
    }
    /**
     * move the image
     * @param x distance x (display pixels)
     * @param y distance y (display pixels)
     * @return true if moved
     */
    private boolean imageViewMove(float x, float y) {
        if ((x == 0.0f) && (y == 0.0f)) {
            return false;
        }
        Matrix matrix = this.getImageMatrix();
        if (matrixBaseValue == null) {
            createMatrixBaseValue(matrix);
        }
        float[] matrixLocalValue = new float[9];
        matrix.getValues(matrixLocalValue);
        float baseScale = matrixBaseValue[Matrix.MSCALE_X];
        float localScale = matrixLocalValue[Matrix.MSCALE_X];
        if (0 != localScale) {
            x = x * localScale / baseScale;
            y = y * localScale / baseScale;
            matrix.postTranslate(-x,-y);
            invalidateImageView();
        } else {
            return false;
        }
        return true;
    }

    /**
     * show the dialog: save (enabled when the image is not saved yet), back, reload the list, and share the image
     */
    @Override
    public void onMyShowDialog() {
        String title = (a.getDownloadFlag() ? "*" : "")
                + this.getResources().getString(R.string.menu_move)
                + "(No." + a.getImagePosition() + ")";
        if (0 < bitmapX) {
            title = String.format(Locale.ENGLISH, "%s(%dx%d)", title, bitmapX,bitmapY);
        }
        View dialogView = activity.getLayoutInflater().inflate(R.layout.raw_switch, null);
        Button actionBackButton = dialogView.findViewById(R.id.action_back);
        Button actionPromptButton = dialogView.findViewById(R.id.action_prompt);
        Button shareImageButton = dialogView.findViewById(R.id.action_share_image);
        Button selectPhotosButton = dialogView.findViewById(R.id.action_select_photos);
        //
        a.appendLog(title);
        AlertDialog alertDialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton(R.string.action_save_external,(dialog,which)-> jumper.saveForASF())
                .setNeutralButton(R.string.menu_cancel,(dialog,which)-> a.setDownloadFlag(false))
                .create();
        //
        actionBackButton.setOnClickListener((v)-> {alertDialog.dismiss(); activity.finish();});
        actionPromptButton.setOnClickListener((v)-> {alertDialog.dismiss(); openPrompt();});
        shareImageButton.setEnabled(a.getImageBuffer() != null);
        shareImageButton.setOnClickListener((v)-> {alertDialog.dismiss(); shareImage();});
        // shown only when the user allowed only some photos (Android 14+)
        selectPhotosButton.setVisibility(
                MyApplication.getPhotoAccess(activity) == MyApplication.PhotoAccess.PARTIAL
                        ? View.VISIBLE : View.GONE);
        selectPhotosButton.setOnClickListener((v)-> {alertDialog.dismiss(); jumper.requestPhotoSelection();});
        //
        alertDialog.show();
        alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(a.getDownloadFlag());
    }

    /**
     * open the prompt activity. When this image activity was opened from the prompt activity,
     * just go back to it, so that the prompt activities do not pile up.
     */
    private void openPrompt() {
        if (activity.getIntent().getBooleanExtra(ImageActivity.EXTRA_FROM_PROMPT, false)) {
            activity.finish();
        } else {
            activity.startActivity(new Intent(activity, PromptActivity.class));
        }
    }

    /**
     * share the image buffer with other applications.
     * The buffer is written to the cache as is and passed by {@link FileProvider}.
     */
    private void shareImage() {
        byte[] imageBuffer = a.getImageBuffer();
        if (imageBuffer == null) {
            return;
        }
        try {
            String mime = a.getImageMimeType();
            if (mime == null) {
                mime = MyApplication.IMAGE_PNG;
            }
            String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
            if (extension == null) {
                extension = "png";
            }
            File directory = new File(activity.getCacheDir(), "share");
            Files.createDirectories(directory.toPath());
            deleteOldSharedImages(directory);
            // Use a new name each time: the receiver may still be reading the previous file.
            long now = System.currentTimeMillis();
            File file = new File(directory, "image_" + now + "." + extension);
            Files.write(file.toPath(), imageBuffer);
            //
            Uri uri = FileProvider.getUriForFile(
                    activity, activity.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mime);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.setClipData(ClipData.newRawUri(null, uri)); // for the preview of the share sheet
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(
                    intent, activity.getResources().getString(R.string.action_share_image)));
        } catch (IOException e) {
            a.appendLog(e.getClass().getName() + "\n" + e.getMessage());
            Toast.makeText(activity, R.string.share_image_failed, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * delete the shared images older than one day
     * @param directory directory of the shared images
     */
    private void deleteOldSharedImages(File directory) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }
        long limit = System.currentTimeMillis() - 24L * 60 * 60 * 1000;
        for (File file : files) {
            if ((file.lastModified() < limit) && !file.delete()) {
                a.appendLog("delete failed: " + file.getName());
            }
        }
    }

    /**
     * gesture listener with an additional "up" event
     */
    public interface OnGestureListener extends GestureDetector.OnGestureListener, GestureDetector.OnDoubleTapListener {
        /**
         * called when the finger is lifted
         * @param e touch event
         * @return true if used
         */
        boolean onUp(@NonNull MotionEvent e);
    }
    /**
     * restore the image matrix before zooming
     * @return true if restored, false if not zoomed
     */
    @Override
    public boolean onClearImage() {
        if (matrixBaseValue == null) {
            return false;
        }
        Matrix matrix = this.getImageMatrix();
        matrix.reset();
        matrix.setValues(matrixBaseValue);
        this.setBackgroundColor(Color.BLACK);
        invalidateImageView();
        matrixBaseValue = null;
        return true;
    }

    /**
     * open the moving image viewer ({@link MIViewerActivity})
     */
    @Override
    public void onMyDownSelect() {
        jumper.swipeFlag = ImageJumper.SWIPE_FLAG.NONE;
        String movingModeText = "Action: " + activity.getResources().getString(R.string.mi_moving_mode);
        final MyApplication a =
                ((MyApplication)activity.getApplication());
        a.appendLog(movingModeText);
        Toast.makeText(activity,R.string.mi_moving_mode,Toast.LENGTH_SHORT).show();
        //
        Intent intent = new Intent(activity, MIViewerActivity.class);
        activity.startActivity( intent );
        //
    }
}