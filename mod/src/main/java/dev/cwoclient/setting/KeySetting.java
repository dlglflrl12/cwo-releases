package dev.cwoclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.cwoclient.util.KeyNames;

/** 키보드 키 하나 (GLFW 키 코드, -1 = 없음). 모듈 켜기/끄기 단축키에 씁니다. */
public class KeySetting extends Setting<Integer> {
    public static final int NONE = -1;

    public KeySetting(String id, String name, int defaultKey) {
        super(id, name, defaultKey);
    }

    public int key() { return value; }
    public boolean isBound() { return value != NONE; }

    @Override
    public String display() {
        return value == NONE ? "None" : KeyNames.name(value);
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive()) value = json.getAsInt();
    }
}
