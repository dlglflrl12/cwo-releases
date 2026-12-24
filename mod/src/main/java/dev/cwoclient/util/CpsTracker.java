package dev.cwoclient.util;

import java.util.ArrayDeque;
import java.util.Deque;

/** 최근 1초 동안의 마우스 클릭 수 (MouseMixin에서 기록) */
public final class CpsTracker {
    private static final Deque<Long> left = new ArrayDeque<>();
    private static final Deque<Long> right = new ArrayDeque<>();

    private CpsTracker() {}

    public static synchronized void click(int button) {
        long now = System.currentTimeMillis();
        if (button == 0) left.addLast(now);
        else if (button == 1) right.addLast(now);
    }

    public static synchronized int left() { return count(left); }
    public static synchronized int right() { return count(right); }

    private static int count(Deque<Long> q) {
        long limit = System.currentTimeMillis() - 1000L;
        while (!q.isEmpty() && q.peekFirst() < limit) q.pollFirst();
        return q.size();
    }
}
