package dev.cwoclient.module.hud;

import dev.cwoclient.module.TextHudModule;
import dev.cwoclient.setting.NumberSetting;

import java.util.ArrayList;
import java.util.List;

/** 지금 쓰는 리소스팩 이름 */
public class PackDisplayHud extends TextHudModule {
    private final NumberSetting max = add(new NumberSetting("max", "Max Packs Shown", 3, 1, 8, 1));
    private List<String> packs = List.of();
    private int timer;

    public PackDisplayHud() {
        super("packdisplay", "Pack Display", "Shows the resource packs you're using", false, 0f, 0.9f);
    }

    @Override
    public void onTick() {
        if (timer-- > 0) return;
        timer = 20; // 1초마다 확인이면 충분
        List<String> out = new ArrayList<>();
        for (var p : mc.getResourcePackRepository().getSelectedPacks()) {
            String id = p.getId();
            if (!(id.startsWith("file/") || id.equals("server") || id.startsWith("world"))) continue;
            String name = p.getTitle().getString();
            if (name.toLowerCase().endsWith(".zip")) name = name.substring(0, name.length() - 4);
            out.add(0, name); // 위에 있는 팩(우선순위 높은 것)이 먼저 오게
        }
        packs = out;
    }

    @Override
    protected List<String> lines(boolean editor) {
        List<String> src = packs.isEmpty() ? List.of(editor ? "Faithful 32x" : "Default") : packs;
        List<String> out = new ArrayList<>();
        out.add(L("Packs"));
        int n = Math.min(src.size(), max.intValue());
        for (int i = 0; i < n; i++) out.add(src.get(i));
        if (src.size() > n) out.add("+" + (src.size() - n) + " more");
        return out;
    }
}
