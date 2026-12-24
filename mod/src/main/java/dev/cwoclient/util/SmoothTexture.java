package dev.cwoclient.util;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Cwo 글꼴의 글자 그림판을 "부드럽게 줄이기(선형 보간)"로 그리게 하는 표시.
 * 마인크래프트는 글자를 점 단위로 건너뛰며 줄여서(최근접) 매끈한 글꼴이 깨져 보입니다. 바닐라 픽셀 글꼴은 그대로 둡니다.
 */
public interface SmoothTexture {
    boolean cwoclient$isSmooth();

    /** Cwo 글꼴 그림판들의 뷰 (1.21.11+ 에서 그릴 때 알아보는 데 씀). 그림판이 버려지면 저절로 빠짐 */
    Set<Object> VIEWS = Collections.newSetFromMap(new WeakHashMap<>());

    /** 바로 다음에 만들어질 글자 그림판이 Cwo 글꼴 것인지 (GlyphRenderTypes를 만든 직후 FontTexture가 만들어짐) */
    final class Next {
        public static boolean smooth;
        private Next() {}
    }
}
