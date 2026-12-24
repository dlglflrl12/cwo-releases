package dev.cwoclient.gui;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * 클릭 영역 기록장. 화면을 그리면서 "여기를 누르면 이것"을 등록하고,
 * 마우스 입력은 직전 프레임에 등록된 영역으로 처리합니다. (잘라내기 영역도 반영)
 */
public final class Hits {
    public interface Click { void on(int button); }
    public interface Drag { void on(double mx, double my); }

    public record Hit(int x1, int y1, int x2, int y2, @Nullable Click click, @Nullable Drag drag, @Nullable Object tag) {
        public boolean contains(double mx, double my) {
            return mx >= x1 && mx < x2 && my >= y1 && my < y2;
        }
    }

    private final List<Hit> list = new ArrayList<>();
    private final ArrayDeque<int[]> clips = new ArrayDeque<>();

    public void clear() {
        list.clear();
        clips.clear();
    }

    public void pushClip(int x1, int y1, int x2, int y2) {
        int[] top = clips.peek();
        if (top != null) {
            x1 = Math.max(x1, top[0]);
            y1 = Math.max(y1, top[1]);
            x2 = Math.min(x2, top[2]);
            y2 = Math.min(y2, top[3]);
        }
        clips.push(new int[]{x1, y1, Math.max(x1, x2), Math.max(y1, y2)});
    }

    public void popClip() {
        clips.poll();
    }

    /** 지금 잘라내기 영역 안에서 마우스가 보이는지 */
    public boolean visible(double mx, double my) {
        int[] c = clips.peek();
        return c == null || (mx >= c[0] && mx < c[2] && my >= c[1] && my < c[3]);
    }

    public void add(int x1, int y1, int x2, int y2, Click click) {
        add(x1, y1, x2, y2, click, null, null);
    }

    public void drag(int x1, int y1, int x2, int y2, Drag drag) {
        add(x1, y1, x2, y2, null, drag, null);
    }

    public void tag(int x1, int y1, int x2, int y2, Object tag) {
        add(x1, y1, x2, y2, null, null, tag);
    }

    public void add(int x1, int y1, int x2, int y2, @Nullable Click click, @Nullable Drag drag, @Nullable Object tag) {
        int[] c = clips.peek();
        if (c != null) {
            x1 = Math.max(x1, c[0]);
            y1 = Math.max(y1, c[1]);
            x2 = Math.min(x2, c[2]);
            y2 = Math.min(y2, c[3]);
        }
        if (x2 > x1 && y2 > y1) list.add(new Hit(x1, y1, x2, y2, click, drag, tag));
    }

    /** 이번 프레임에 등록된 영역 전부 (자동 검사용) */
    public List<Hit> all() { return list; }

    /** 가장 나중에(=위에) 등록된 영역부터 찾기 */
    @Nullable
    public Hit find(double mx, double my) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Hit h = list.get(i);
            if (h.contains(mx, my)) return h;
        }
        return null;
    }
}
