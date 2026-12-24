package dev.cwoclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.cwoclient.util.RenderUtil;

/**
 * ARGB 색 + "Chroma"(시간에 따라 무지개로 변함). 색 선택기 팝업에서 고릅니다.
 * 저장 형식: {"color": ARGB, "chroma": bool} (예전 숫자 형식도 읽음)
 */
public class ColorSetting extends Setting<Integer> {
    /** 예전 config의 무지개 값 (호환용) */
    public static final int LEGACY_RAINBOW = 0x00000001;

    /** 색 선택기 아래에 바로 고를 수 있는 색 */
    public static final int[] PRESETS = {
            0xFFFFFFFF, 0xFF8B5CF6, 0xFFEC4899, 0xFF3B82F6, 0xFF22C55E, 0xFFF59E0B, 0xFFEF4444, 0xFF000000
    };

    private boolean chroma = false;
    private final boolean allowAlpha;

    public ColorSetting(String id, String name, int defaultValue) {
        this(id, name, defaultValue, true);
    }

    public ColorSetting(String id, String name, int defaultValue, boolean allowAlpha) {
        super(id, name, defaultValue);
        this.allowAlpha = allowAlpha;
    }

    public boolean allowsAlpha() { return allowAlpha; }
    public boolean isChroma() { return chroma; }
    public void setChroma(boolean chroma) { this.chroma = chroma; }

    /** 실제로 그릴 때 쓸 색 (Chroma면 현재 시간 기준 무지개, 투명도는 유지) */
    public int color() {
        if (chroma) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            return RenderUtil.withAlpha(RenderUtil.hsv(hue, 0.75f, 1f), value >>> 24);
        }
        return value;
    }

    @Override
    public void reset() {
        super.reset();
        chroma = false;
    }

    @Override
    public boolean isDefault() {
        return !chroma && get().intValue() == getDefault().intValue();
    }

    @Override
    public String display() {
        if (chroma) return "Chroma";
        return allowAlpha && (value >>> 24) != 0xFF
                ? String.format("#%08X", value)
                : String.format("#%06X", value & 0xFFFFFF);
    }

    @Override
    public JsonElement toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("color", value);
        o.addProperty("chroma", chroma);
        return o;
    }

    @Override
    public void fromJson(JsonElement json) {
        if (json == null) return;
        if (json.isJsonPrimitive()) {
            int v = json.getAsInt();
            if (v == LEGACY_RAINBOW) {
                chroma = true;
                value = getDefault();
            } else {
                value = v;
            }
        } else if (json.isJsonObject()) {
            JsonObject o = json.getAsJsonObject();
            if (o.has("color")) value = o.get("color").getAsInt();
            if (o.has("chroma")) chroma = o.get("chroma").getAsBoolean();
        }
    }
}
