package dev.cwoclient.module;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 아직 직접 옮기지 않은 HUD의 자동 배치.
 * 화면 모서리마다 정해진 순서로 차곡차곡 쌓아서, 무엇을 켜고 꺼도 서로 겹치지 않습니다.
 * 직접 옮긴 HUD는 그 자리에 두고, 자동 HUD가 그 자리를 비켜 갑니다.
 */
public final class HudLayout {
    private enum Slot { TOP_LEFT, TOP_CENTER, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }
    private static final int GAP = 2;

    /** 모서리마다 쌓는 순서 (위쪽은 위에서부터, 아래쪽은 아래에서부터) */
    private static final Map<Slot, String[]> ORDER = Map.of(
            Slot.TOP_LEFT, new String[]{"fps", "cps", "ping", "session", "coordinates", "speed", "memory"},
            Slot.TOP_CENTER, new String[]{"compass", "blockinfo", "server", "stopwatch"},
            Slot.TOP_RIGHT, new String[]{"clock", "day", "potions", "waypoints"},
            Slot.BOTTOM_LEFT, new String[]{"armor", "packdisplay"},
            Slot.BOTTOM_RIGHT, new String[]{"inventory", "keystrokes", "combo", "reach"});

    private static final Map<HudModule, int[]> placed = new HashMap<>();
    private static List<HudModule> huds = List.of();
    private static final Map<String, HudModule> byId = new HashMap<>();
    private static int lastW, lastH;
    private static boolean dirty = true, frozen, editor;

    private HudLayout() {}

    static void init(List<HudModule> all) {
        huds = all;
        for (HudModule h : all) byId.put(h.getId(), h);
    }

    /** 매 프레임 그리기 전에: 이번 프레임에 한 번만 다시 계산 */
    public static void beginFrame(boolean inEditor) {
        editor = inEditor;
        dirty = true;
    }

    /** 끌어서 옮기는 동안에는 나머지가 따라 움직이지 않게 멈춰 둠 */
    public static void freeze(boolean on) {
        frozen = on;
        if (!on) dirty = true;
    }

    /** 이 HUD의 자동 위치. 자동 배치 대상이 아니면 null */
    static int[] place(HudModule h, int sw, int sh) {
        if (!frozen && (dirty || sw != lastW || sh != lastH)) compute(sw, sh);
        return placed.get(h);
    }

    private static boolean shown(HudModule h) {
        return h.isEnabled() && (editor || h.shouldRender());
    }

    private static void compute(int sw, int sh) {
        lastW = sw;
        lastH = sh;
        dirty = false;
        placed.clear();
        List<int[]> fixed = new java.util.ArrayList<>();
        for (HudModule h : huds) {
            if (!h.isAuto() && shown(h) && h.scaledHeight() > 0) {
                fixed.add(new int[]{h.manualX(sw), h.manualY(sh), h.scaledWidth(), h.scaledHeight()});
            }
        }
        fixed.add(new int[]{sw / 2 - 93, sh - 52, 186, 52}); // 핫바·체력·배고픔 자리
        int m = HudModule.margin();
        for (Map.Entry<Slot, String[]> e : ORDER.entrySet()) {
            Slot slot = e.getKey();
            boolean bottom = slot == Slot.BOTTOM_LEFT || slot == Slot.BOTTOM_RIGHT;
            int cursor = m;
            for (String id : e.getValue()) {
                HudModule h = byId.get(id);
                if (h == null || !h.isAuto()) continue;
                int w = h.scaledWidth(), hh = h.scaledHeight();
                int x = switch (slot) {
                    case TOP_LEFT, BOTTOM_LEFT -> m;
                    case TOP_CENTER -> (sw - w) / 2;
                    default -> sw - m - w;
                };
                boolean counts = shown(h) && hh > 0;
                for (int guard = 0; counts && guard < 12; guard++) { // 직접 옮긴 HUD가 있으면 지나쳐서
                    int y = bottom ? sh - cursor - hh : cursor;
                    int[] hit = null;
                    for (int[] r : fixed) {
                        if (x < r[0] + r[2] && x + w > r[0] && y < r[1] + r[3] && y + hh > r[1]) { hit = r; break; }
                    }
                    if (hit == null) break;
                    cursor = bottom ? sh - hit[1] + GAP : hit[1] + hit[3] + GAP;
                }
                int y = bottom ? sh - cursor - hh : cursor;
                placed.put(h, new int[]{Math.max(0, x), Math.max(0, Math.min(y, Math.max(0, sh - hh)))});
                if (counts) cursor += hh + GAP;
            }
        }
    }
}
