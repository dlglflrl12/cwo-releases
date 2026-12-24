package dev.cwoclient.setting;

import com.google.gson.JsonElement;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** 모듈 하나의 설정 값 하나. 설정 화면과 config 저장에 함께 쓰입니다. */
public abstract class Setting<T> {
    private final String id;
    private final String name;
    private final T defaultValue;
    protected T value;

    private boolean style = false;
    private String description = null;
    private BooleanSupplier visible = () -> true;

    protected Setting(String id, String name, T defaultValue) {
        this.id = id;
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public T get() { return value; }
    public void set(T value) { this.value = value; }
    public void reset() { this.value = defaultValue; }
    public T getDefault() { return defaultValue; }

    /** 기본값에서 바뀌었는지 (설정 화면에 작은 점으로 표시) */
    public boolean isDefault() { return Objects.equals(value, defaultValue); }

    /** HUD 공통 "스타일" 묶음에 속하는 설정 (설정 목록 아래쪽에 따로 표시) */
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S style() {
        this.style = true;
        return (S) this;
    }

    public boolean isStyle() { return style; }

    /** 마우스를 올렸을 때 보여줄 설명 */
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S desc(String text) {
        this.description = text;
        return (S) this;
    }

    public String getDescription() { return description; }

    private String section;

    /** 이 설정 위에 작은 제목을 붙여 묶음을 나눔 */
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S section(String title) {
        this.section = title;
        return (S) this;
    }

    public String getSection() { return section; }

    /** 조건이 참일 때만 설정 화면에 보이게 (예: 테두리를 켰을 때만 테두리 색) */
    @SuppressWarnings("unchecked")
    public <S extends Setting<T>> S showIf(BooleanSupplier condition) {
        this.visible = condition;
        return (S) this;
    }

    public boolean isVisible() { return visible.getAsBoolean(); }

    /** 설정 화면에서 보여줄 현재 값 텍스트 */
    public abstract String display();

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement json);
}
