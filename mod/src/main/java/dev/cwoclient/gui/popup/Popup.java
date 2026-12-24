package dev.cwoclient.gui.popup;

import net.minecraft.client.gui.GuiGraphics;

/** 메뉴 위에 뜨는 작은 창 (드롭다운, 색 선택기). 바깥을 누르거나 ESC로 닫힘 */
public interface Popup {
    void render(GuiGraphics ctx, int mx, int my);

    boolean contains(double mx, double my);

    /** 안쪽 클릭 처리 */
    void mouseClicked(double mx, double my, int button);

    default void mouseDragged(double mx, double my) {}

    default void mouseReleased() {}

    /** true면 이 팝업을 닫음 */
    boolean isDone();
}
