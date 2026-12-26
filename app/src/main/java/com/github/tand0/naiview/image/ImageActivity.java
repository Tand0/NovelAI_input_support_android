package com.github.tand0.naiview.image;

import com.github.tand0.naiview.MyApplication;


import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.github.tand0.naiview.databinding.ActivityImageBinding;

/** image activity.
 * Shows the current image buffer of {@link MyApplication} with {@link ImageMyView}.
 * Swipes move to other images (see {@link ImageJumper}).
 * @author T.Ando
 */
public class ImageActivity extends AppCompatActivity {
    /**
     * Intent extra (boolean): true when opened from {@link com.github.tand0.naiview.prompt.PromptActivity}.
     * Then the "prompt" button of the dialog goes back instead of opening a new prompt activity.
     */
    public static final String EXTRA_FROM_PROMPT = "from_prompt";

    /** binding */
    private ActivityImageBinding binding;

    /**
     * create views
     * @param savedInstanceState If the activity is being re-initialized after
     *     previously being shut down then this Bundle contains the data it most
     *     recently supplied in {@link #onSaveInstanceState}.  <b><i>Note: Otherwise it is null.</i></b>
     *
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityImageBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.imageView.onMyCreate();
        binding.imageView.setJump(new ImageJumper(this,binding.imageView));
    }

    /** on resume. Reload the image. */
    @Override
    public void onResume() {
        super.onResume();
        onMyLoadBitmap();
    }

    /**
     * reload the image from the image buffer
     */
    public void onMyLoadBitmap() {
        binding.imageView.onMyLoadBitmap();
    }

    /** on pause */
    @Override
    public void onPause() {
        super.onPause();
    }
}
