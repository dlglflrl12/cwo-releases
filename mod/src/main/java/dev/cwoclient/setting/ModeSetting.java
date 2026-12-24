package dev.cwoclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String id, String name, String defaultValue, String... modes) {
        super(id, name, defaultValue);
        this.modes = List.of(modes);
    }

    public boolean is(String mode) { return value.equals(mode); }
    public List<String> getModes() { return modes; }

    @Override public String display() { return value; }
    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive() && modes.contains(json.getAsString())) value = json.getAsString();
    }
}
