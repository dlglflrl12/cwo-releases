package dev.cwoclient.module.impl;

import dev.cwoclient.module.Category;
import dev.cwoclient.module.Module;

/** F3+G 청크 경계선을 켜 둡니다 */
public class ChunkBorders extends Module {
    private boolean shown;

    public ChunkBorders() {
        super("chunkborders", "Chunk Borders", "Always show chunk borders (same as F3+G)", Category.VISUAL, false);
    }

    @Override
    public boolean available() {
        //#if MC >= 1.21.9
        return false; // 1.21.9 부터 디버그 화면 설정으로 바뀜 (F3+G)
        //#else
        return true;
        //#endif
    }

    //#if MC < 1.21.9
    @Override
    public void onTick() {
        // 처음 한 번만 켜기 (그 뒤 F3+G로 바꾸는 건 그대로 둠)
        if (!shown && mc.debugRenderer != null) {
            if (!mc.debugRenderer.switchRenderChunkborder()) mc.debugRenderer.switchRenderChunkborder();
            shown = true;
        }
    }

    @Override
    protected void onDisable() {
        if (shown && mc.debugRenderer != null) {
            if (mc.debugRenderer.switchRenderChunkborder()) mc.debugRenderer.switchRenderChunkborder();
        }
        shown = false;
    }
    //#endif
}
