package com.github.tand0.naiview.data;

import androidx.annotation.NonNull;

import org.json.JSONObject;

/**
 * Kind of tree item.
 * @author T.Ando
 */
public enum TextType {
    /** word (leaf) */
    WORD("word"),
    /** folder: all children are used */
    SEQUENCE("Sequence"),
    /** folder: one child is selected at random */
    SELECT("Select"),
    /** folder: children are tried in order, each with 60% probability */
    WEIGHT("Weight"),
    /** unknown */
    OTHER("Other");


    /** name */
    private final String name;

    /**
     * constructor
     * @param name name
     */
    TextType(String name) {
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
     * get the value saved in the tree JSON
     * @return value for JSON
     */
    public String toStringJson() {
        return toString();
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
     * get the text type of a tree item
     * @param item tree item, may be null
     * @return text type
     */
    @NonNull
    static TextType getType(JSONObject item) {
        String key = Data.containString(item, Data.T_TYPE);
        return getTypeString(key);
    }

    /**
     * get the text type from a string which contains its name
     * @param key string, may be null
     * @return text type, {@link #OTHER} if not found
     */
    public static TextType getTypeString(String key) {
        if (key == null) {
            return OTHER;
        }
        for (TextType s : TextType.values()) {
            if (key.contains(s.toString())) {
                return s;
            }
        }
        return OTHER;
    }

    /**
     * get the index in {@link #values()} (used for the spinner)
     * @return index
     */
    public int getIndex() {
        int i = 0;
        for (TextType s : TextType.values()) {
            if (s.toString().equals(name)) {
                return i;
            }
            i++;
        }
        return 0;
    }
}
