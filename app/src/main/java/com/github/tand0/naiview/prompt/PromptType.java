package com.github.tand0.naiview.prompt;


import androidx.annotation.NonNull;

import org.json.JSONObject;

import com.github.tand0.naiview.R;
import com.github.tand0.naiview.data.Data;

/**
 * Kind of prompt: base / character 1 / character 2, each for prompt (OK) and undesired content (NG).
 * @author T.Ando
 */
public enum PromptType {
    /** base prompt */
    P_BASE_OK("prompt_type_base_ok"),
    /** base undesired content */
    P_BASE_NG("prompt_type_base_ng"),
    /** character 1 prompt */
    P_CH01_OK("prompt_type_ch1_ok"),
    /** character 1 undesired content */
    P_CH01_NG("prompt_type_ch1_ng"),
    /** character 2 prompt */
    P_CH02_OK("prompt_type_ch2_ok"),
    /** character 2 undesired content */
    P_CH02_NG("prompt_type_ch2_ng");


    /** name */
    private final String name;

    /**
     * constructor
     * @param name name
     */
    PromptType(String name) {
        this.name = name;
    }

    /**
     * get name
     * @return name
     */
    @Override
    @NonNull
    public String toString() {
        return name;
    }

    /**
     * get the value saved in the tree JSON ("c0", "u0", "c1", ...)
     * @return value for JSON
     */
    public String toStringJson() {
        return switch (this) {
            case P_BASE_NG -> "u0";
            case P_CH01_OK -> "c1";
            case P_CH01_NG -> "u1";
            case P_CH02_OK -> "c2";
            case P_CH02_NG -> "u2";
            default -> "c0";
        };
    }

    /**
     * get the string resource id of the short label
     * @return string resource id
     */
    public int getIdShort() {
        return switch (this) {
            case P_BASE_NG -> R.string.prompt_type_base_ng;
            case P_CH01_OK -> R.string.prompt_type_ch1_ok;
            case P_CH01_NG -> R.string.prompt_type_ch1_ng;
            case P_CH02_OK -> R.string.prompt_type_ch2_ok;
            case P_CH02_NG -> R.string.prompt_type_ch2_ng;
            default -> R.string.prompt_type_base_ok;
        };
    }

    /**
     * get the string resource id of the long label
     * @return string resource id
     */
    public int getIdLong() {
        return switch (this) {
            case P_BASE_NG -> R.string.prompt_type_base_ng_long;
            case P_CH01_OK -> R.string.prompt_type_ch1_ok_long;
            case P_CH01_NG -> R.string.prompt_type_ch1_ng_long;
            case P_CH02_OK -> R.string.prompt_type_ch2_ok_long;
            case P_CH02_NG -> R.string.prompt_type_ch2_ng_long;
            default -> R.string.prompt_type_base_ok_long;
        };
    }

    /**
     * check the name
     * @param key name
     * @return true if the key is the name of this type
     */
    public boolean contains(String key) {
        if (key == null) {
            return false;
        }
        return key.equals(name);
    }

    /**
     * get the prompt type of a tree item.
     * For old data without the "prompt" key, the "text" key is used.
     * @param item tree item, may be null
     * @return prompt type
     */
    public static PromptType getType(JSONObject item) {
        String pType = Data.containString(item, Data.P_TYPE);
        String tType = Data.containString(item, Data.T_TYPE);
        if (pType == null) {
            if ((tType == null) || tType.contains("uc-")) {
                return P_BASE_NG;
            }
            return P_BASE_OK;
        }
        return switch (pType) {
            case "u0" -> P_BASE_NG;
            case "c1" -> P_CH01_OK;
            case "u1" -> P_CH01_NG;
            case "c2" -> P_CH02_OK;
            case "u2" -> P_CH02_NG;
            default -> P_BASE_OK;
        };
    }
}
