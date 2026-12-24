package dev.cwoclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    private final double min, max, step;
    private String unit = "";

    public NumberSetting(String id, String name, double defaultValue, double min, double max, double step) {
        super(id, name, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    /** 값 뒤에 붙일 단위 (예: "%", "s", "px") */
    public NumberSetting unit(String unit) {
        this.unit = unit;
        return this;
    }

    public double getMin() { return min; }
    public double getMax() { return max; }
    public int intValue() { return (int) Math.round(value); }
    public float floatValue() { return value.floatValue(); }

    /** 0~1 사이 위치 (슬라이더용) */
    public float progress() {
        return (float) ((value - min) / (max - min));
    }

    @Override
    public void set(Double v) {
        double clamped = Math.max(min, Math.min(max, v));
        // step 단위로 반올림 (부동소수 오차 정리)
        double snapped = Math.round(clamped / step) * step;
        this.value = Math.round(snapped * 1000.0) / 1000.0;
    }

    @Override
    public boolean isDefault() {
        return Math.abs(value - getDefault()) < step / 2;
    }

    @Override
    public String display() {
        String n;
        if (step >= 1) n = String.valueOf((long) Math.round(value));
        else if (step >= 0.1) n = String.format("%.1f", value);
        else n = String.format("%.2f", value);
        return n + unit;
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override public void fromJson(JsonElement json) {
        if (json != null && json.isJsonPrimitive()) set(json.getAsDouble());
    }
}
