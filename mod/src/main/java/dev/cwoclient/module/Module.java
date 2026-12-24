package dev.cwoclient.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.cwoclient.setting.KeySetting;
import dev.cwoclient.setting.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;

/** 모든 기능(모듈)의 기본 클래스. 켜고 끌 수 있고, 아이콘·설정·단축키를 가집니다. */
public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final boolean enabledByDefault;
    private boolean enabled;
    private boolean blocked; // 서버 규칙 때문에 잠깐 꺼 둔 상태 (SafeServers)
    private String icon = "grid";

    /** 이 모듈을 켜고 끄는 단축키 (기본 없음) */
    public final KeySetting toggleKey = add(new KeySetting("toggleKey", "Toggle Key", KeySetting.NONE)
            .desc("Press this key in game to turn the mod on or off"));

    protected Module(String id, String name, String description, Category category, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabledByDefault = enabledByDefault;
        this.enabled = enabledByDefault;
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    /** 메뉴에 보일 아이콘 이름 (textures/gui/icon/<이름>.png) */
    protected void icon(String name) { this.icon = name; }
    public String getIcon() { return icon; }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }

    private List<Setting<?>> ordered;

    /** 전체 설정: 모듈 고유 설정 → 단축키 → 공통 스타일 설정 순서 (처음 한 번만 만들어 둠) */
    public List<Setting<?>> getSettings() {
        if (ordered == null) {
            List<Setting<?>> out = new ArrayList<>();
            for (Setting<?> s : settings) if (!s.isStyle() && s != toggleKey) out.add(s);
            if (isToggleable()) out.add(toggleKey);
            for (Setting<?> s : settings) if (s.isStyle()) out.add(s);
            ordered = Collections.unmodifiableList(out);
        }
        return ordered;
    }

    /** 지금 실제로 작동하는지 */
    public boolean isEnabled() { return enabled && !blocked; }

    /** 사용자가 켜 두었는지 (잠깐 막혀 있어도 true) */
    public boolean isChosen() { return enabled; }

    public boolean isBlocked() { return blocked; }

    /** 사용자의 켜짐/꺼짐 선택은 그대로 두고 작동만 멈추거나 다시 시작 */
    public void setBlocked(boolean value) {
        boolean was = isEnabled();
        blocked = value;
        changed(was);
    }

    public boolean isEnabledByDefault() { return enabledByDefault; }

    /** 켜고 끌 수 있는 모듈인지 (클라이언트 설정처럼 항상 켜진 것은 false) */
    public boolean isToggleable() { return true; }

    /** 이 마인크래프트 버전에서 쓸 수 있는 모드인지 (못 쓰면 목록에 안 나옴) */
    public boolean available() { return true; }

    public void toggle() { if (isToggleable() && !blocked) setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        boolean was = isEnabled();
        enabled = value;
        changed(was);
    }

    private void changed(boolean was) {
        if (isEnabled() == was) return;
        if (was) onDisable(); else onEnable();
    }

    protected void onEnable() {}
    protected void onDisable() {}

    /** 매 클라이언트 틱(초당 20번), 켜져 있을 때만 호출 */
    public void onTick() {}

    /** 모든 설정을 기본값으로 */
    public void resetSettings() {
        for (Setting<?> s : settings) s.reset();
    }

    // ---------- 저장 ----------
    public JsonObject save() {
        JsonObject obj = new JsonObject();
        obj.addProperty("enabled", enabled);
        JsonObject s = new JsonObject();
        for (Setting<?> setting : settings) s.add(setting.getId(), setting.toJson());
        obj.add("settings", s);
        return obj;
    }

    public void load(JsonObject obj) {
        if (obj.has("settings") && obj.get("settings").isJsonObject()) {
            JsonObject s = obj.getAsJsonObject("settings");
            for (Setting<?> setting : settings) {
                JsonElement e = s.get(setting.getId());
                if (e != null) setting.fromJson(e);
            }
        }
        if (obj.has("enabled")) setEnabled(obj.get("enabled").getAsBoolean());
    }
}
