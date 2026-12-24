package dev.cwoclient.module;

import dev.cwoclient.setting.BoolSetting;
import dev.cwoclient.setting.ModeSetting;
import dev.cwoclient.util.FontUtil;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 글자 줄 몇 개를 상자에 담아 보여주는 HUD (FPS, 좌표, 핑 등).
 * 줄 안에서 L("FPS")로 감싼 부분은 "라벨 색"으로, 나머지는 "글자 색"으로 그려 두 가지 색이 됩니다.
 */
public abstract class TextHudModule extends HudModule {
    private static final int PAD_X = 5, PAD_Y = 4, LINE = 10;
    /** 라벨 구간 표시 문자 (화면에는 안 보임) */
    protected static final char MARK = '\u0002';

    protected final BoolSetting brackets = add(new BoolSetting("brackets", "Brackets [ ]", false)).style();
    protected final ModeSetting align = add(new ModeSetting("align", "Alignment", "Center", "Center", "Left", "Right")).style();
    protected final BoolSetting twoTone = add(new BoolSetting("twoTone", "Two-tone Text", true)).style()
            .desc("Draw labels like \"FPS\" in the label color and values in the text color");

    /** prepare()에서 한 번 계산해 두고 draw()에서 그대로 씀 */
    private String[][] parts = new String[0][];
    private int[][] partW = new int[0][];
    private int[] lineW = new int[0];
    private List<String> lines = List.of();
    private int width = 0;
    private boolean lastBrackets, lastSmooth;
    private int lastVariant = -1;

    protected TextHudModule(String id, String name, String description, boolean enabledByDefault, float x, float y) {
        super(id, name, description, enabledByDefault, x, y);
    }

    protected TextHudModule(String id, String name, String description, Category category, boolean enabledByDefault, float x, float y) {
        super(id, name, description, category, enabledByDefault, x, y);
    }

    /** 라벨 구간 만들기: "144 " + L("FPS") */
    protected static String L(String label) {
        return MARK + label + MARK;
    }

    /** 표시할 줄들. null 또는 빈 리스트면 숨김 */
    protected abstract List<String> lines(boolean editor);

    /** 줄마다 값 색을 바꾸고 싶을 때 덮어쓰기 (예: FPS가 낮으면 빨강) */
    protected int lineColor(int index, String line) {
        return textColor.color();
    }

    @Override
    protected void prepare(boolean editor) {
        List<String> l = lines(editor);
        if (l == null) l = List.of();
        // 글자가 지난번과 같으면 다시 잴 필요 없음 (값은 초당 20번 바뀌지만 그리기는 초당 수백 번)
        boolean br = brackets.isOn(), smooth = FontUtil.smooth();
        int variant = FontUtil.variant(1f);
        if (l.equals(lines) && br == lastBrackets && smooth == lastSmooth && variant == lastVariant) return;
        lastVariant = variant;
        lastBrackets = br;
        lastSmooth = smooth;
        int n = l.size();
        parts = new String[n][];
        partW = new int[n][];
        lineW = new int[n];
        int max = 0;
        for (int i = 0; i < n; i++) {
            String s = br ? "[" + l.get(i) + "]" : l.get(i);
            String[] p = s.split(String.valueOf(MARK), -1);
            int[] pw = new int[p.length];
            int total = 0;
            for (int j = 0; j < p.length; j++) total += pw[j] = p[j].isEmpty() ? 0 : FontUtil.width(p[j]);
            parts[i] = p;
            partW[i] = pw;
            lineW[i] = total;
            max = Math.max(max, total);
        }
        lines = l;
        width = n == 0 ? 0 : max + PAD_X * 2;
    }

    @Override public int getWidth() { return width; }
    @Override public int getHeight() { return lines.isEmpty() ? 0 : PAD_Y * 2 + lines.size() * LINE - 2; }

    @Override
    protected void draw(GuiGraphics ctx, boolean editor) {
        if (lines.isEmpty()) return;
        box(ctx, 0, 0, getWidth(), getHeight());
        String alignMode = align.get();
        int label = labelColor.color();
        boolean two = twoTone.isOn(), sh = shadow.isOn();
        for (int i = 0; i < parts.length; i++) {
            int tw = lineW[i];
            int x = switch (alignMode) {
                case "Left" -> PAD_X;
                case "Right" -> width - PAD_X - tw;
                default -> (width - tw) / 2;
            };
            int y = PAD_Y + i * LINE;
            int valueColor = lineColor(i, lines.get(i));
            int labelC = two ? label : valueColor;
            // 구간마다 색 바꿔 그리기 (홀수 구간 = 라벨)
            String[] p = parts[i];
            for (int j = 0, cx = x; j < p.length; j++) {
                if (p[j].isEmpty()) continue;
                FontUtil.draw(ctx, p[j], cx, y, j % 2 == 1 ? labelC : valueColor, sh);
                cx += partW[i][j];
            }
        }
    }
}
