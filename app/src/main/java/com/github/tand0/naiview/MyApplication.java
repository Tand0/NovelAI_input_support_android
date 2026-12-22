package com.github.tand0.naiview;


import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import org.apache.commons.imaging.Imaging;
import org.apache.commons.imaging.common.ImageMetadata;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.github.tand0.naiview.image.ImageActivity;
import com.github.tand0.naiview.image.ImageJumper;
import com.github.tand0.naiview.license.OssLicenseActivity;
import com.github.tand0.naiview.prompt.PromptActivity;
import com.github.tand0.naiview.adapter.UriEtc;
import com.github.tand0.naiview.data.Data;
import com.github.tand0.naiview.prompt.PromptType;
import com.github.tand0.naiview.data.TextType;
import com.github.tand0.naiview.miviewer.MIViewerData;
import com.github.tand0.naiview.explorer.ExplorerActivity;
import com.github.tand0.naiview.explorer.MusicPlayer;
import com.github.tand0.naiview.memo.CalculateActivity;
import com.github.tand0.naiview.memo.CalculatorEngine;
import com.github.tand0.naiview.memo.MemoListActivity;
import com.github.tand0.naiview.memo.MemoDatabase;


/** application.
 * Holds the state shared by the activities: prompts, prompt tree, image buffer, image list and log.
 * Also reads the prompts from image metadata and builds the prompts from the tree.
 * @author T.Ando
 */
public class MyApplication  extends Application {
    /** log holder, created in onCreate() */
    private MainViewModel viewModel;

    /** mime type PNG */
    public static final String IMAGE_PNG = "image/png";
    /** mime type GIF */
    public static final String IMAGE_GIF = "image/gif";
    /**
     * default prompt
     */
    public static final String DEFAULT_PROMPT = "1girl, best quality, amazing quality, very aesthetic, absurdres";

    /**
     * default UC prompt
     */
    public static final String DEFAULT_PROMPT_UC = "lowres, bad anatomy, bad hands, text, error, missing fingers, extra digit, fewer digits, cropped, worst quality, low quality, normal quality, jpeg artifacts, signature, watermark, username, blurry";

    /** data of the moving image viewer */
    private final MIViewerData data = new MIViewerData();
    /**
     * get the data of the moving image viewer
     * @return data
     */
    public MIViewerData getMIViewerData() {
        return this.data;
    }

    /**
     * this is constructor
     */
    public MyApplication() {
        valueHashMap.put(PromptType.P_BASE_OK,DEFAULT_PROMPT);
        valueHashMap.put(PromptType.P_BASE_NG,DEFAULT_PROMPT_UC);
    }

    /**
     * on create
     */
    @Override
    public void onCreate() {
        super.onCreate();
        // Create the log holder and load the saved tree here, so that they are
        // available even when the process is restored into an activity other than MainActivity.
        this.viewModel = new MainViewModel();
        // the model setting ("prompt_model") was removed; delete the value saved by older versions
        PreferenceManager.getDefaultSharedPreferences(this).edit().remove("prompt_model").apply();
        loadInternal(this);
    }

    /**
     * getter for log holder
     * @return log holder
     */
    public MainViewModel getViewModel() {
        return this.viewModel;
    }

    /** music player of the explorer mode (created on first use). Plays until the app ends */
    private MusicPlayer musicPlayer;

    /**
     * getter for the music player. Use on the main thread.
     * @return music player
     */
    public MusicPlayer getMusicPlayer() {
        if (musicPlayer == null) {
            musicPlayer = new MusicPlayer(this);
        }
        return musicPlayer;
    }

    /** memo database (created on first use) */
    private MemoDatabase memoDatabase;

    /** calculator. Kept here so that the M and GT memories survive closing the calculator */
    private final CalculatorEngine calculator = new CalculatorEngine();

    /**
     * getter for memo database
     * @return memo database
     */
    public synchronized MemoDatabase getMemoDatabase() {
        if (memoDatabase == null) {
            memoDatabase = new MemoDatabase(this);
        }
        return memoDatabase;
    }

    /**
     * getter for calculator
     * @return calculator
     */
    public CalculatorEngine getCalculator() {
        return calculator;
    }

    /** append log
     * @param text log text
     */
    public void appendLog(String text) {
        this.viewModel.appendLog(text);
    }
    /**
     * prompt area
     */
    private final HashMap<PromptType,String> valueHashMap = new HashMap<>();

    /**
     * getter for prompt value
     *
     * @return prompt value
     */
    public String getPromptValue(PromptType pType) {
        String target = this.valueHashMap.get(pType);
        return (target == null) ? "" : target;
    }

    /**
     * setter for prompt value
     *
     * @param pType prompt type
     * @param data data
     */
    public void setPromptValue(PromptType pType, String data) {
        this.valueHashMap.put(pType,data);
    }

    /**
     * top (root) of tree
     */
    private JSONArray top = new JSONArray();

    /**
     * getter for top
     *
     * @return top
     */
    public JSONArray getTop() {
        return this.top;
    }

    /**
     * setter for top
     *
     * @param top top
     */
    public void setTop(@NonNull JSONArray top) {
        this.top = top;
    }

    /**
     * image buffer area.
     * Used by image activity
     */
    private byte[] imageBuffer;

    /**
     * getter for image buffer
     *
     * @return image buffer
     */
    public byte[] getImageBuffer() {
        return this.imageBuffer;
    }

    /**
     * setter for image buffer
     *
     * @param imageBuffer image buffer
     */
    public void setImageBuffer(byte[] imageBuffer) {
        this.imageBuffer = imageBuffer;
    }

    /**
     * image mime type area.
     * Used by image activity
     */
    private String imageMimeType;

    /**
     * getter for image mime type
     *
     * @return image mime type
     */
    public String getImageMimeType() {
        return this.imageMimeType;
    }

    /**
     * setter for image mime type
     *
     * @param imageMimeType image mime type
     */
    public void setImageMimeType(String imageMimeType) {
        this.imageMimeType = imageMimeType;
    }

    /**
     * cut data area (the tree item cut and not pasted yet).
     * Used by tree activity
     */
    private JSONObject cut;

    /**
     * getter for cut data
     *
     * @return cut data
     */
    public JSONObject getCut() {
        return this.cut;
    }

    /**
     * setter for cut data
     *
     * @param cut cut data
     */
    public void setCut(JSONObject cut) {
        this.cut = cut;
    }


    /**
     * download flag: true while the shown image is not saved yet (e.g. shared from another app).
     * Used by image activity
     */
    private boolean downloadFlag = false;

    /**
     * getter for downloadFlag data
     *
     * @return downloadFlag data
     */
    public boolean getDownloadFlag() {
        return this.downloadFlag;
    }

    /**
     * setter for downloadFlag data
     *
     * @param downloadFlag downloadFlag data
     */
    public void setDownloadFlag(boolean downloadFlag) {
        this.downloadFlag = downloadFlag;
    }

    /**
     * position of the shown image in the image list, -1 for the default image.
     * Used by image activity
     */
    private int imagePosition = -1;

    /**
     * getter for imagePosition data
     *
     * @return imagePosition data
     */
    public int getImagePosition() {
        return this.imagePosition;
    }

    /** image list of the media store (newest first) */
    private final LinkedList<UriEtc> uriEtcList = new LinkedList<>();
    /**
     * get the image list of the media store (newest first). Built by {@link ImageJumper}.
     * @return image list
     */
    public LinkedList<UriEtc> getUriEtcList() {
        return uriEtcList;
    }

    /** state of the media store when {@link #uriEtcList} was built (null if not built yet) */
    private String uriEtcListSignature = null;

    /** photo access when {@link #uriEtcList} was built */
    private PhotoAccess uriEtcListAccess = PhotoAccess.NONE;

    /** access to the photos of the media store */
    public enum PhotoAccess {
        /** all photos (READ_MEDIA_IMAGES) */
        FULL,
        /** only the photos selected by the user (READ_MEDIA_VISUAL_USER_SELECTED, Android 14+) */
        PARTIAL,
        /** no access */
        NONE
    }

    /**
     * get the current access to the photos
     * @param context context
     * @return access to the photos
     */
    public static PhotoAccess getPhotoAccess(Context context) {
        if (context.checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)
                == PackageManager.PERMISSION_GRANTED) {
            return PhotoAccess.FULL;
        }
        if (context.checkSelfPermission(android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                == PackageManager.PERMISSION_GRANTED) {
            return PhotoAccess.PARTIAL;
        }
        return PhotoAccess.NONE;
    }

    /**
     * get the current state of the media store.
     * It changes when an image is added, changed or deleted.
     * @param context context
     * @return media store version and generation of each external volume
     */
    private static String getMediaStoreSignature(Context context) {
        StringBuilder text = new StringBuilder(getPhotoAccess(context).name())
                .append(';').append(MediaStore.getVersion(context));
        for (String volume : MediaStore.getExternalVolumeNames(context)) {
            text.append(';').append(volume).append('=')
                    .append(MediaStore.getGeneration(context, volume));
        }
        return text.toString();
    }

    /**
     * remember the state of the media store. Call this just before building {@link #uriEtcList}.
     * @param context context
     */
    public void markUriEtcListLoaded(Context context) {
        uriEtcListAccess = getPhotoAccess(context);
        try {
            uriEtcListSignature = getMediaStoreSignature(context);
        } catch (RuntimeException e) {
            uriEtcListSignature = null;
        }
    }

    /**
     * clear {@link #uriEtcList} if the photo access has changed since it was built
     * (for example, the user changed the selected photos or revoked the permission).
     * @param context context
     */
    public void refreshUriEtcListIfAccessChanged(Context context) {
        if (!uriEtcList.isEmpty() && (getPhotoAccess(context) != uriEtcListAccess)) {
            uriEtcList.clear();
            appendLog("Image list refreshed (photo access changed)");
        }
    }

    /**
     * clear {@link #uriEtcList} if the media store has changed since it was built,
     * so that it is built again with the new images.
     * @param context context
     */
    public void refreshUriEtcListIfChanged(Context context) {
        if (uriEtcList.isEmpty()) {
            return;
        }
        String signature;
        try {
            signature = getMediaStoreSignature(context);
        } catch (RuntimeException e) {
            signature = null;
        }
        if ((signature == null) || !signature.equals(uriEtcListSignature)) {
            uriEtcList.clear();
            appendLog("Image list refreshed");
        }
    }
    /**
     * setter for imagePosition data
     *
     * @param imagePosition imagePosition data
     */
    public void setImagePosition(int imagePosition) {
        this.imagePosition = imagePosition;
    }
    /**
     * convert words for V4 models: "_" to space (emoticons such as "^_^" are kept).
     * @param values words, may be null
     * @return converted words
     */
    public String changeValuesForV4(String values) {
        values = (values == null) ? "" : values;
        values = values.replace("_"," ");
        // restore emoticons such as "^_^" which were broken by the replacement above
        return values.replaceAll("([\\^@])\\s+([\\^@])","$1_$2");
    }
    /**
     * setting: update the prompts from the image metadata
     * @param preferences preferences
     * @return true if enabled (default true)
     */
    public boolean getSettingExif(SharedPreferences preferences) {
        return preferences.getBoolean("setting_exif", true);
    }
    /**
     * setting: update the generation settings (steps, scale, sampler, ...) from the image
     * @param preferences preferences
     * @return true if enabled (default true)
     */
    public boolean getUpdateNAISetting(SharedPreferences preferences) {
        return preferences.getBoolean("setting_update", true);
    }
    /**
     * setting: update the seed from the image
     * @param preferences preferences
     * @return true if enabled (default true)
     */
    public boolean getUpdateNAISeed(SharedPreferences preferences) {
        return preferences.getBoolean("setting_update_seed", true);
    }
    /**
     * setting: when a song ends, play the next song in the same folder
     * @param preferences preferences
     * @return true for continuous play, false to stop (default true)
     */
    public boolean getMusicContinuous(SharedPreferences preferences) {
        return preferences.getBoolean("setting_music_continuous", true);
    }
    /**
     * setting: play the songs in random order
     * @param preferences preferences
     * @return true for random order, false for the order of the names (default false)
     */
    public boolean getMusicRandom(SharedPreferences preferences) {
        return preferences.getBoolean("setting_music_random", false);
    }
    /**
     * tell the user that the files cannot be shown, and offer to open the app settings.
     * After "don't allow" was chosen twice, the system no longer shows the permission request,
     * so the settings screen is the only way to allow the access.
     * @param activity activity
     * @param title title
     * @param message message
     */
    public static void showAccessDeniedDialog(Activity activity, int title, int message) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        new android.app.AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.action_open_settings, (dialog, which) -> {
                    Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", activity.getPackageName(), null));
                    activity.startActivity(intent);
                })
                .setNegativeButton(R.string.menu_cancel, null)
                .show();
    }
    /** preference keys of the character positions: ch1 x, ch1 y, ch2 x, ch2 y */
    public static final String[] LOCATIONS = {
            "prompt_int_location_ch1_x",
            "prompt_int_location_ch1_y",
            "prompt_int_location_ch2_x",
            "prompt_int_location_ch2_y"
    };
    /**
     * save the character positions
     * @param preferences preferences
     * @param values [x1, y1, x2, y2] in 0..10
     */
    public void setLocations(SharedPreferences preferences, int[] values) {
        final SharedPreferences.Editor editor = preferences.edit();
        for (int i = 0 ; i < LOCATIONS.length; i++) {
            editor.putInt(LOCATIONS[i], values[i]);
        }
        editor.apply();
    }

    /**
     * click action for button
     * @param context activity
     * @param id button id
     * @return if used then true
     */
    public boolean action(Context context, int id) {
        if (id == android.R.id.home) {
            if (context instanceof Activity) {
                ((Activity) context).finish();
                return true;
            }
        } else if (id == R.id.action_report) {
            String privacyPolicyUrl = this.getResources().getString(R.string.privacy_report_url);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(privacyPolicyUrl));
            context.startActivity(intent);
            return true;
        } else if (id == R.id.action_oss_licenses) {
            Intent intent = new Intent(context, OssLicenseActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_settings) {
            Intent intent = new Intent(context, SettingActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_prompt) {
            Intent intent = new Intent(context, PromptActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_tree) {
            Intent intent = new Intent(context, TreeActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_image) {
            refreshUriEtcListIfChanged(context);
            Intent intent = new Intent(context, ImageActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_explorer) {
            Intent intent = new Intent(context, ExplorerActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_memo) {
            Intent intent = new Intent(context, MemoListActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_calculator) {
            Intent intent = new Intent(context, CalculateActivity.class);
            context.startActivity( intent );
            return true;
        } else if (id == R.id.action_policy) {
            String privacyPolicyUrl = this.getResources().getString(R.string.privacy_policy_url);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(privacyPolicyUrl));
            context.startActivity(intent);
            return true;
        }
        return false;
    }



    /** prefix of NovelAI metadata (lower case). The rest is JSON. */
    public static final String COMMENT = "comment:";
    /** prefix of A1111 metadata (lower case) */
    public static final String PARAM = "parameters:";
    /** prefix of the negative prompt in A1111 metadata (lower case) */
    public static final String NEGATIVE_PARAM = "negative prompt:";

    /**
     * load data to prompt/uc and image view
     * @param context activity
     * @param imageUri image uri, if null then used resource
     * @param mime mime type
     */
    public void load(Context context,Uri imageUri,String mime) {
        if (mime == null) {
            mime = MyApplication.IMAGE_PNG;
        }
        //
        if (!updateImageBuffer(context,imageUri,mime)) {
            // keep the previous image, but do not re-parse its metadata as if it were the new one
            return;
        }
        if ((imageBuffer == null) || (imageBuffer.length == 0)) {
            return;
        }
        updateSetting(context, imageUri, mime);
        //
        if (!(context instanceof ImageActivity)) {
            Intent intent = new Intent(context, ImageActivity.class);
            context.startActivity(intent);
        }
    }
    /**
     * read the image metadata and update the prompts and settings.
     * NovelAI ("Comment" JSON, V3 and V4) and A1111 ("parameters") formats are supported.
     * @param context activity
     * @param imageUri image uri, null for the default image
     * @param mime mime type
     */
    protected void updateSetting(Context context,Uri imageUri,String mime) {
        final SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        final boolean settingExif = getSettingExif(preferences);
        final boolean settingUpdate = getUpdateNAISetting(preferences);
        final boolean settingUpdateSeed = getUpdateNAISeed(preferences);
        if ((!settingExif) && (!settingUpdate) && (!settingUpdateSeed)) {
            viewModel.appendLog("Not update image prompt");
            return;
        }
        final SharedPreferences.Editor editor = preferences.edit();
        final StringBuilder text = new StringBuilder();
        final String file = ((imageUri == null) || mime.contains("png")) ? "x.png" : "x.jpg";
        try (InputStream is = new ByteArrayInputStream(this.getImageBuffer())) {
            ImageMetadata data = Imaging.getMetadata(is,file);
            if (data == null) {
                throw new IOException("ImageMetadata null");
            }
            boolean commentFlag = false;
            for(ImageMetadata.ImageMetadataItem x :data.getItems()) {
                text.append(x.getClass().getName());
                text.append(" : ");
                text.append(x);
                text.append("\n\n");
                if (x.toString().toLowerCase().startsWith(COMMENT)) {
                    commentFlag = true;
                    String comment = x.toString().substring(COMMENT.length());
                    try {
                        JSONObject item = new JSONObject(comment);
                            JSONObject v4Prompt = Data.containJSONObject(item, "v4_prompt");
                            if (v4Prompt == null) { // for v3
                                String string = Data.containString(item, "prompt");
                                if (settingExif) separateV3Prompt(true, string);
                            } else { // for v4
                                String[] strings = this.getCharCaption(v4Prompt);
                                if (settingExif) separateV4Prompt(true, strings);
                                //
                                if (settingUpdate) {
                                    int[] locations = this.getLocation(v4Prompt);
                                    setLocations(preferences, locations);
                                }
                            }
                            v4Prompt = Data.containJSONObject(item, "v4_negative_prompt");
                            if (v4Prompt == null) { // for v3
                                String string = Data.containString(item, "uc");
                                if (settingExif) separateV3Prompt(false, string);
                            } else { // for v4
                                String[] strings = this.getCharCaption(v4Prompt);
                                if (settingExif) separateV4Prompt(false, strings);
                            }
                        if (settingUpdate) {
                            Integer integer = Data.containInt(item, "steps");
                            if (integer != null) {
                                editor.putInt("prompt_int_number_steps", integer);
                            }
                            integer = Data.containInt(item, "scale");
                            if (integer != null) {
                                editor.putInt("prompt_int_number_scale", integer);
                            }
                            Double doubleX = Data.containDouble(item, "cfg_rescale");
                            if ((doubleX != null) && (doubleX != 0)) {
                                editor.putInt("prompt_int_cfg_rescale", (int) (doubleX * 100));
                            }
                            String string;
                            string = Data.containString(item, "sampler");
                            if (string != null) {
                                editor.putString("prompt_sampler", string);
                            }
                            Boolean targetBoolean = Data.containBoolean(item, "sm");
                            if (targetBoolean != null) {
                                editor.putBoolean("prompt_sm", targetBoolean);
                            }
                            targetBoolean = Data.containBoolean(item, "sm_dyn");
                            if (targetBoolean != null) {
                                editor.putBoolean("prompt_sm_dyn", targetBoolean);
                            }
                            targetBoolean = Data.containBoolean(item, "variety");
                            if (targetBoolean != null) {
                                editor.putBoolean("prompt_variety", targetBoolean);
                            }
                            targetBoolean = Data.containBoolean(item, "dynamic_thresholding");
                            if (targetBoolean != null) {
                                editor.putBoolean("dynamic_thresholding", targetBoolean);
                            }
                            string = Data.containString(item, "noise_schedule");
                            if (string != null) {
                                editor.putString("noise_schedule", string);
                            }
                        }
                        editor.apply();
                    } catch (JSONException e) {
                        text.append(e.getMessage());
                    }
                } else if (! commentFlag) {
                    if (settingExif) {
                        final String raw = x.toString();
                        final String lower = raw.toLowerCase();
                        if (lower.startsWith(PARAM)) {
                            // A1111 format:
                            // parameters: <prompt>\nNegative prompt: <uc>\nSteps: ...
                            String[] prompts = separateA1111Parameters(raw.substring(PARAM.length()));
                            this.setPromptValue(PromptType.P_BASE_OK, prompts[0]);
                            if (prompts[1] != null) {
                                this.setPromptValue(PromptType.P_BASE_NG, prompts[1]);
                            }
                        } else if (lower.startsWith(NEGATIVE_PARAM)) {
                            String uc = raw.substring(NEGATIVE_PARAM.length());
                            int index = indexOfSettingLine(uc);
                            if (0 <= index) {
                                uc = uc.substring(0, index);
                            }
                            this.setPromptValue(PromptType.P_BASE_NG, uc.trim());
                        }
                    }
                }
            }
        } catch (IOException e) {
            text.append(e.getClass().getName());
            text.append("\n");
            text.append(e.getMessage());
        }
        viewModel.appendLog(text.toString());
    }
    /**
     * separate A1111 "parameters" text
     * @param body text after "parameters:"
     * @return [0] prompt, [1] negative prompt (null if not found)
     */
    protected String[] separateA1111Parameters(String body) {
        String prompt = body;
        String uc = null;
        int negIndex = body.toLowerCase().indexOf(NEGATIVE_PARAM);
        if (0 <= negIndex) {
            prompt = body.substring(0, negIndex);
            uc = body.substring(negIndex + NEGATIVE_PARAM.length());
            int settingIndex = indexOfSettingLine(uc);
            if (0 <= settingIndex) {
                uc = uc.substring(0, settingIndex);
            }
            uc = uc.trim();
        } else {
            int settingIndex = indexOfSettingLine(prompt);
            if (0 <= settingIndex) {
                prompt = prompt.substring(0, settingIndex);
            }
        }
        return new String[] {prompt.trim(), uc};
    }

    /**
     * find the generation setting line ("Steps: ...") of A1111 format
     * @param text text
     * @return index, or -1
     */
    protected int indexOfSettingLine(String text) {
        return text.toLowerCase().indexOf("\nsteps:");
    }

    /**
     * split a V3 prompt into base / character 1 / character 2, using the words in the tree
     * @param ok true: prompt, false: undesired content
     * @param string prompt, or null to do nothing
     */
    protected void separateV3Prompt(boolean ok, String string) {
        if (string == null) {
            return;
        }
        PromptType base;
        PromptType character1;
        PromptType character2;
        if (ok) {
            base = PromptType.P_BASE_OK;
            character1 = PromptType.P_CH01_OK;
            character2 = PromptType.P_CH02_OK;
        } else {
            base = PromptType.P_BASE_NG;
            character1 = PromptType.P_CH01_NG;
            character2 = PromptType.P_CH02_NG;
        }
        string = changeValuesForV4(string);
        string = separateV3PromptOne(string, character1);
        string = separateV3PromptOne(string, character2);
        setPromptValue(base,string);
    }
    /**
     * move the words of the tree items of a character from the string to the character prompt
     * @param string prompt
     * @param character character prompt type
     * @return the prompt without the moved words
     */
    protected String separateV3PromptOne(String string, PromptType character) {
        Data array = new Data(getTop());
        StringBuilder buffer = null;
        for (JSONObject obj : array) {
            Data data = new Data(obj);
            PromptType targetPrompt = data.getPromptType();
            if (character.equals(targetPrompt)) {
                String[] result = deleteTextFromItem(string,obj);
                string = result[0];
                if (! result[1].isEmpty()) {
                    if (buffer == null) {
                        buffer = new StringBuilder();
                    } else {
                        buffer.append(", ");
                    }
                    buffer.append(result[1]);
                }
            }
        }
        if (buffer == null) {
            buffer = new StringBuilder();
        }
        setPromptValue(character, buffer.toString());
        return string;
    }
    /**
     * set the V4 captions to the base / character 1 / character 2 prompts
     * @param ok true: prompt, false: undesired content
     * @param strings [base, character 1, character 2], or null to do nothing
     */
    protected void separateV4Prompt(boolean ok, String[] strings) {
        if (strings == null) {
            return;
        }
        final PromptType[] pTypeList;
        if (ok) {
            pTypeList = new PromptType[]{
                    PromptType.P_BASE_OK,
                    PromptType.P_CH01_OK,
                    PromptType.P_CH02_OK
            };
        } else {
            pTypeList = new PromptType[]{
                    PromptType.P_BASE_NG,
                    PromptType.P_CH01_NG,
                    PromptType.P_CH02_NG
            };
        }
        for (int i = 0 ; i < pTypeList.length ; i++) {
            String stringV4 = changeValuesForV4(strings[i]);
            this.setPromptValue(pTypeList[i],stringV4);
        }
    }
    /**
     * get the base caption and the captions of character 1 and 2 from the V4 prompt
     * @param v4Prompt "v4_prompt" or "v4_negative_prompt" object
     * @return [base, character 1, character 2], "" if not found
     */
    protected String[] getCharCaption(JSONObject v4Prompt) {
        String[] strings = new String[3];
        JSONObject caption = Data.containJSONObject(v4Prompt, "caption");
        strings[0] = Data.containString(caption,"base_caption");
        strings[0] = (strings[0] == null) ? "" : strings[0];
        //
        JSONArray charCaptionsList = Data.containJSONArray(caption,"char_captions");
        strings[1] = getCharCaptions(charCaptionsList,0);
        strings[2] = getCharCaptions(charCaptionsList,1);
        return strings;
    }
    /**
     * get "char_caption" of a character
     * @param charCaptionsList "char_captions" array, may be null
     * @param index character index
     * @return caption, "" if not found
     */
    protected String getCharCaptions(JSONArray charCaptionsList, int index) {
        if (charCaptionsList == null) {
            return "";
        }
        String target;
        if (index < charCaptionsList.length()) {
            JSONObject charCaptions;
            try {
                charCaptions = charCaptionsList.getJSONObject(index);
                target = Data.containString(charCaptions,"char_caption");
                target = (target == null) ? "" : target;
            } catch (JSONException e) {
                target = "";
            }
        } else {
            target = "";
        }
        return target;
    }
    /**
     * get the centers of character 1 and 2 from the V4 prompt
     * @param v4Prompt "v4_prompt" object
     * @return [x1, y1, x2, y2] in 0..10 (default 5)
     */
    protected int[] getLocation(JSONObject v4Prompt) {
        int[] target = {5, 5, 5, 5};
        JSONObject caption = Data.containJSONObject(v4Prompt, "caption");
        if (caption == null) {
            return target;
        }
        JSONArray charCaptionsList = Data.containJSONArray(caption,"char_captions");
        getLocationCenters(charCaptionsList,0, target);
        getLocationCenters(charCaptionsList,1, target);
        return target;
    }
    /**
     * get the center of a character (first "centers" entry) as 0..10 values
     * @param charCaptionsList "char_captions" array, may be null
     * @param index character index (0 or 1)
     * @param target output: [x1, y1, x2, y2]; unchanged if not found
     */
    protected void getLocationCenters(JSONArray charCaptionsList, int index, int[] target) {
        if (charCaptionsList == null) {
            return;
        }
        try {
            if (index < charCaptionsList.length()) {
                JSONObject obj;
                obj = charCaptionsList.getJSONObject(index);
                JSONArray centersList = Data.containJSONArray(obj,"centers");
                if ((centersList == null) || (centersList.length() < 1)) {
                    return;
                }
                JSONObject xy = centersList.getJSONObject(0);
                Double x = Data.containDouble(xy,"x");
                Double y = Data.containDouble(xy,"y");
                if (x != null) {
                    target[index * 2] = (int)(x * 10);
                }
                if (y != null) {
                    target[index * 2 + 1] = (int)(y * 10);
                }
            }
        } catch (JSONException e) {
            // NONE
        }
    }
    /**
     * update image buffer from uri
     * @param context activity
     * @param imageUri image uri, if null then use resources
     * @param mime mime type
     * @return true if the image buffer was updated
     */
    public boolean updateImageBuffer(Context context,Uri imageUri,String mime) {
        if (mime == null) {
            mime = MyApplication.IMAGE_PNG;
        }
        //
        boolean result = false;
        InputStream is = null;
        try {
            if (imageUri != null) {
                is = this.getContentResolver().openInputStream(imageUri);
            } else {
                if (context == null) {
                    throw new IOException("Null context");
                }
                is = context.getResources().openRawResource(R.raw.solo);
            }
            if (is != null) {
                byte[] bByte = new byte[1024];
                try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
                    while(true) {
                        int len = is.read(bByte);
                        if (len <= 0) {
                            break;
                        }
                        stream.write(bByte,0,len);
                    }
                    this.setImageBuffer(stream.toByteArray());
                    this.setImageMimeType(mime);
                    result = true;
                }
            }
        } catch (IOException e) {
            String text = e.getClass().getName() +
                    "\n" +
                    e.getMessage();
            viewModel.appendLog(text);
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (IOException e) {
                    // NONE
                }
            }
        }
        return result;
    }

    /**
     * write the image buffer to a file
     * @param uri uri of the file to write
     */
    public void savingImageBuffer(Uri uri) {
        String text = "Save\n";
        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                os.write(this.getImageBuffer());
            }
        } catch (IOException e) {
            text = e.getClass().getName() +
                    "\n" +
                    e.getMessage();
        }
        viewModel.appendLog(text);
    }

    /** key for preferences */
    private final String KEY_PROMPT = "prompt";
    /**
     * save from the top
     * @param context activity
     */
    public void saveInternal(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        String topString = this.getTop().toString();
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString(KEY_PROMPT,topString);
        editor.apply();
    }

    /**
     * load to the top
     * @param context context
     */
    public void loadInternal(Context context) {
        try {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
            String topString = preferences.getString(KEY_PROMPT,"");
            JSONArray top = new JSONArray(topString);
            this.setTop(top);
        } catch (JSONException e) {
            viewModel.appendLog("Internal save data not fond");
        }
    }

    /** pattern of the weight syntax "1.05::" (group 1 is the weight) */
    public static final String ENHANCE_POSS_PATTERN = "(\\d+(\\.\\d+)?)\\s*::";
    /** weights for stronger enhance (index 1, 2, ...), same as one more "{ }" each */
    public static final double[] ENHANCE_POSS_PLUS = {
            1.05,
            1.10,
            1.16,
            1.22,
            1.28,
            1.34,
            1.41,
            1.48,
            1.55,
            1.63,
            1.71,
            1.80,
            1.89,
            1.98,
            2.08,
            2.18,
            2.29,
            2.41,
            2.53,
            2.65
    };
    /** weights for weaker enhance (index -1, -2, ...), same as one more "[ ]" each */
    public static final double[] ENHANCE_POSS_MINUS = {
            0.95,
            0.91,
            0.86,
            0.82,
            0.78,
            0.75,
            0.71,
            0.68,
            0.64,
            0.61,
            0.58,
            0.56,
            0.53,
            0.51,
            0.48,
            0.46,
            0.44,
            0.42,
            0.40,
            0.38
    };

    /**
     * get enhance index from word
     * @param string word
     * @return enhance index
     */
    public int getEnhancePos(String string) {
        int count = 0;
        for (int i = 0 ; i < string.length() ; i++) {
            char ch = string.charAt(i);
            if (ch == '{') {
                count++;
            } else if (ch == '[') {
                count--;
            }
        }
        Pattern p = Pattern.compile(ENHANCE_POSS_PATTERN);
        Matcher m = p.matcher(string);
        if (m.find()) {
            String resultString = m.group(1);
            if (resultString != null) {
                count = 0;
                double result;
                try {
                    result = Double.parseDouble(resultString);
                } catch (NumberFormatException e) {
                    result = 1.0;
                }
                if (result <= 1.0) {
                    for (; (- count) < ENHANCE_POSS_MINUS.length; count--) {
                        if (ENHANCE_POSS_MINUS[- count] < result) {
                            break;
                        }
                    }
                } else {
                    for (; count < ENHANCE_POSS_PLUS.length ; count++) {
                        if (result < ENHANCE_POSS_PLUS[count]) {
                            break;
                        }
                    }
                }
            }
        }
        return count;
    }

    /**
     * enhance word
     * @param string word
     * @param index enhance index
     * @return shaped word
     */
    public String getEnhanceText(String string,int index) {
        string = string.replaceAll("\\{", "");
        string = string.replaceAll("\\}", "");
        string = string.replaceAll("\\[", "");
        string = string.replace("]", "");
        string = string.replaceAll(ENHANCE_POSS_PATTERN, "");
        string = string.replace("::", "");
        string = string.trim();
        StringBuilder body = new StringBuilder();
        if (index == 0) {
            body.append(string);
        } else {
            double result = getEnhanceIndex(index);
            body.append(String.format(Locale.ENGLISH,"%.2f", result));
            body.append("::");
            body.append(string);
            body.append(" ::");
        }
        return body.toString();
    }

    /**
     * get the weight of an enhance index
     * @param index enhance index (positive: stronger, negative: weaker)
     * @return weight (0.0 for index 0)
     */
    private static double getEnhanceIndex(int index) {
        double result;
        if (index == 0) {
            result = 0.0;
        } else if (index < 0) {
            if ((-1 - index) < ENHANCE_POSS_MINUS.length) {
                result = ENHANCE_POSS_MINUS[-1 - index];
            } else {
                result = ENHANCE_POSS_MINUS[ENHANCE_POSS_MINUS.length - 1];
            }
        } else {
            if ((index - 1) < ENHANCE_POSS_PLUS.length) {
                result = ENHANCE_POSS_PLUS[index - 1];
            } else {
                result = ENHANCE_POSS_PLUS[ENHANCE_POSS_PLUS.length - 1];
            }
        }
        return result;
    }

    /**
     * change tree to list
     * @param promptType prompt type
     * @param list list
     * @param object tree
     */
    public void dictToList(PromptType promptType, Object object, LinkedList<String> list) {
        if (object == null) {
            return;
        }
        {
            if (object instanceof JSONArray) {
                Data arrayData = new Data(object);
                arrayData.forEach(target -> dictToList(promptType, target, list));
                return;
            } else if (! (object instanceof JSONObject)) {
                return;
            }
            JSONObject jsonObject = (JSONObject) object;
            Data jsonData = new Data(jsonObject);
            if (! promptType.equals(jsonData.getPromptType())) {
                return;
            }
            if (jsonData.getIgnore()) {
                return;
            }
            int max;
            switch (jsonData.getTextType()) {
                case WORD:
                    String values = jsonData.getValue();
                    values = values.replace(",", " ").trim();
                    values = changeValuesForV4(values);
                    if (values.isEmpty()) {
                        break;
                    }
                    list.add(values);
                    break;
                case SEQUENCE:
                    dictToList(promptType, jsonData.getChild(), list);
                    break;
                case SELECT:
                    JSONArray childArray = jsonData.getChild();
                    Data childData = new Data(childArray);
                    List<Data> dataList = childData.getSelectableList();
                    max = dataList.size();
                    if (0 < max) {
                        Random rand = new Random();
                        int index = rand.nextInt(max);
                        dictToList(promptType, dataList.get(index).getObject(), list);
                    }
                    break;
                case WEIGHT:
                    JSONArray weightArray = jsonData.getChild();
                    Data weightData = new Data(weightArray);
                    List<Data> weightList = weightData.getSelectableList();
                    max = weightList.size();
                    if (0 < max) {
                        Random rand = new Random();
                        boolean flag = true;
                        for (int i = 0; i < max; i++) {
                            if (rand.nextInt(100) < 60) {
                                dictToList(promptType, weightList.get(i).getObject(), list);
                                flag = false;
                                break;
                            }
                        }
                        if (flag) {
                            dictToList(promptType, weightList.get(max - 1).getObject(), list);
                        }
                    }
                    break;
            }
        }
    }
    /**
     * set the tree item selected by "change part"
     * @param changePartItem tree item, or null to clear
     */
    public void setChangePartItem(JSONObject changePartItem) {
        this.changePartItem = changePartItem;
    }
    /**
     * get the tree item selected by "change part"
     * @return tree item, or null
     */
    public JSONObject getChangePartItem() {
        return this.changePartItem;
    }
    /** tree item selected by "change part", or null */
    protected JSONObject changePartItem = null;

    /**
     * build the prompts from the tree.
     * If a part is selected ({@link #getChangePartItem()}), only the words of that part are replaced
     * (and removed from the base prompt when the part is for a character);
     * otherwise all prompts are rebuilt from the whole tree.
     */
    public void fromTreeToPrompt() {
        final JSONObject target = getChangePartItem();
        if (target != null) {
            Data data = new Data(target);
            PromptType prompt = data.getPromptType();
            fromTreeToPromptForPrompt(prompt, target, false);
            //
            if (PromptType.P_CH01_OK.equals(prompt)
                    || PromptType.P_CH02_OK.equals(prompt)) {
                String baseString = this.getPromptValue(PromptType.P_BASE_OK);
                baseString = deleteTextFromItem(baseString, target)[0];
                this.setPromptValue(PromptType.P_BASE_OK, baseString);
            } else if (PromptType.P_CH01_NG.equals(prompt)
                    || PromptType.P_CH02_NG.equals(prompt)) {
                String baseString = this.getPromptValue(PromptType.P_BASE_NG);
                baseString = deleteTextFromItem(baseString, target)[0];
                this.setPromptValue(PromptType.P_BASE_NG, baseString);
            }
        } else {
            for (PromptType prompt: PromptType.values()) {
                fromTreeToPromptForPrompt(prompt, getTop(), true);
            }
        }
    }

    /**
     * get prompt/uc from tree
     * @param prompt promptType
     * @param object original data
     * @return prompt/uc
     */
    public String fromTree(PromptType prompt, Object object) {
        LinkedList<String> result = new LinkedList<>();
        dictToList(prompt, object, result);
        String ans = "";
        if (!result.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            final String comma = ", ";
            for (String x : result) {
                builder.append(comma);
                builder.append(x);
            }
            ans = builder.substring(comma.length());
        }
        return ans;
    }
    /**
     * build the prompt of a prompt type from the tree and set it
     * @param prompt prompt type
     * @param item tree (top) or a part of it
     * @param all true: replace the prompt; false: replace only the words of the item in the current prompt
     */
    public void fromTreeToPromptForPrompt(PromptType prompt, Object item,boolean all) {
        String answer = fromTree(prompt, item);
        if (!all) {
            String target;
            target = this.getPromptValue(prompt);
            target = deleteTextFromItem(target, item)[0];
            if (!target.isEmpty() && !answer.isEmpty()) {
                target = target + ", ";
            }
            answer = target + answer;
        }
        answer = answer.replaceAll(",(\\s*,)+\\s*",", ");
        //
        this.setPromptValue(prompt, answer);
    }
    /**
     * delete text from item
     * @param targets original text
     * @param object item
     * @return [0] survived string, [1] delete string
     */
    protected String[] deleteTextFromItem(String targets,Object object) {
        List<String> keys = new java.util.ArrayList<>();
        getBaseKeyListFromPrompt(object, keys);
        keys.sort((a,b)-> a.length() == b.length() ? b.compareTo(a) : b.length() - a.length());
        StringBuilder resultHit = null;
        StringBuilder resultNoHit = null;
        for (String target : targets.split(",")) {
            final String targetBreak = changeBaseKey(target);
            final boolean hit = keys.stream().anyMatch(targetBreak::equals);
            if (hit) {
                if (resultHit == null) {
                    resultHit = new StringBuilder();
                } else {
                    resultHit.append(", ");
                }
                resultHit.append(target.trim());
            } else {
                if (resultNoHit == null) {
                    resultNoHit = new StringBuilder();
                } else {
                    resultNoHit.append(", ");
                }
                resultNoHit.append(target.trim());
            }
        }
        resultHit = (resultHit == null) ? new StringBuilder() : resultHit;
        resultNoHit = (resultNoHit == null) ? new StringBuilder() : resultNoHit;
        return new String[] {resultNoHit.toString(), resultHit.toString()};
    }
    /**
     * collect the normalized words of all WORD items under the object
     * @param object JSONObject or JSONArray
     * @param list output (without duplicates)
     */
    protected void getBaseKeyListFromPrompt(Object object, List<String> list) {
        switch (object) {
            case JSONArray ignored -> {
                Data data = new Data(object);
                data.forEach(target -> getBaseKeyListFromPrompt(target, list));
            }
            case JSONObject ignored -> {
                Data objectData = new Data(object);
                if (TextType.WORD.equals(objectData.getTextType())) {
                    String key = objectData.getValue();
                    if (!key.isEmpty()) {
                        String nextKey = changeBaseKey(key);
                        if (!list.contains(nextKey)) {
                            list.add(nextKey);
                        }
                    }
                }
                getBaseKeyListFromPrompt(objectData.getChild(), list);
            }
            case null, default -> {
            }
        }
    }

    /**
     * patterns removed by {@link #changeBaseKey(String)}:
     * tag prefixes, plural / -ing endings, numbers / "::" and common adjectives (colors, sizes, ...)
     */
    private final static String[] REMOVE_LIST = {
            "^(artist|copyright|character|rating):\\s*",
            "(s|ing)$",
            "\\b("
                    + "\\d+(\\.\\d+)?" + "|"
                    + "::" + "|"
                    + "white|black|red|pink|blue" + "|"
                    + "yellow|green|blown|blonde" + "|"
                    + "orange|purple|rainbow" + "|"
                    + "light|gray|dark" + "|"
                    + "pleated|covering|spread" + "|"
                    + "open|close|small|big|huge" + ")\\s+",
    };
    /**
     * normalize a word for comparison: lower case, "-_{}[]" to space,
     * and remove the patterns of {@link #REMOVE_LIST}
     * @param key word
     * @return normalized word
     */
    private String changeBaseKey(String key) {
        key = key.toLowerCase()
                .replaceAll("[-_{}\\[\\]]"," ")
                .replaceAll("\\s+"," ")
                .trim();
        for (String string : REMOVE_LIST) {
            key = key.replaceAll(string,"");
        }
        return key;
    }
    /**
     * append a JSONObject as indented text (for log). Image data is replaced with "*image*".
     * @param buf output
     * @param index indent
     * @param m JSON object
     */
    protected void appendJSONObject(StringBuilder buf,int index, JSONObject m) {
        try {
            for (Iterator<String> it = m.keys(); it.hasNext(); ) {
                String key = it.next();
                appendIndexToSpace(buf, index);
                buf.append("\"");
                buf.append(key);
                buf.append("\"");
                if (key.equals("image") || key.equals("director_reference_images")) {
                    buf.append("*image*\n");
                    continue;
                }
                Object nextData = m.get(key);
                switch (nextData) {
                    case JSONObject jsonObject -> {
                        buf.append(":{\n");
                        appendJSONObject(buf, index + 2, jsonObject);
                    }
                    case JSONArray jsonArray -> {
                        buf.append(":[\n");
                        appendJSONObject(buf, index + 2, jsonArray);
                    }
                    case String ignored -> {
                        buf.append(":\"");
                        buf.append(nextData);
                        buf.append("\"\n");
                    }
                    default -> {
                        buf.append(":");
                        buf.append(nextData);
                        buf.append("\n");
                    }
                }
            }
        } catch (JSONException e) {
            buf.append("\n");
            buf.append(e.getMessage());
            buf.append("\n");
        }
    }
    /**
     * append a JSONArray as indented text (for log)
     * @param buf output
     * @param index indent
     * @param m JSON array
     */
    protected void appendJSONObject(StringBuilder buf,int index, JSONArray m) {
        try {
            for (int i = 0; i < m.length() ; i++) {
                Object nextData = m.get(i);
                appendIndexToSpace(buf, index);
                switch (nextData) {
                    case JSONObject jsonObject -> {
                        buf.append("{\n");
                        appendJSONObject(buf, index + 2, jsonObject);
                    }
                    case JSONArray jsonArray -> {
                        buf.append("[\n");
                        appendJSONObject(buf, index + 2, jsonArray);
                    }
                    case String ignored -> {
                        buf.append(":\"");
                        buf.append(nextData);
                        buf.append("\"\n");
                    }
                    case null, default -> {
                        buf.append(nextData);
                        buf.append("\n");
                    }
                }
            }
        } catch (JSONException e) {
            buf.append("\n");
            buf.append(e.getMessage());
            buf.append("\n");
        }
    }
    /**
     * append spaces
     * @param buf output
     * @param index number of spaces
     */
    protected void appendIndexToSpace(StringBuilder buf,int index) {
        for (int j = 0 ; j < index ; j++) {
            buf.append(" ");
        }
    }

}
