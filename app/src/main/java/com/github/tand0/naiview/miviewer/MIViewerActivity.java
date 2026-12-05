package com.github.tand0.naiview.miviewer;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.github.tand0.naiview.R;

/**
 * Moving image viewer activity. The work is done by {@link MISurfaceView}.
 * @author T.Ando
 */
public class MIViewerActivity extends AppCompatActivity {
    /**
     * on create
     * @param savedInstanceState saved state, or null
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_mi_viewer);
    }

    /**
     * on resume
     */
    @Override
    public void onResume() {
        super.onResume();
    }

    /**
     * on pause
     */
    @Override
    public void onPause() {
        super.onPause();
    }

    /**
     * on stop
     */
    @Override
    public void onStop() {
        super.onStop();
    }

    /**
     * on destroy. Shows a message that the viewer was closed.
     */
    @Override
    public void onDestroy() {
        Toast.makeText(this,R.string.mi_back_text,Toast.LENGTH_SHORT).show();
        super.onDestroy();
    }
}
