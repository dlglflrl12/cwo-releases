package dev.cwoclient.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
//#if MC >= 26.4
import net.minecraft.client.gui.GuiPipeline;
//#elif MC >= 1.21.6
import net.minecraft.client.renderer.RenderPipelines;
//#elif MC >= 1.21.2
import net.minecraft.client.renderer.RenderType;
//#else
import com.mojang.blaze3d.systems.RenderSystem;
//#endif

/**
 * 마인크래프트 버전마다 달라지는 화면 그리기 방법을 한곳에 모은 도구.
 * (1.21.6 부터 GUI 행렬이 2D로 바뀌고, 텍스처 그리는 방식도 버전마다 다름)
 * 나머지 코드는 이 메서드들만 쓰면 버전을 신경 쓰지 않아도 됩니다.
 */
public final class Draw {
    private Draw() {}

    // ---------- 이동 / 크기 ----------
    public static void push(GuiGraphics g) {
        //#if MC >= 1.21.6
        g.pose().pushMatrix();
        //#else
        g.pose().pushPose();
        //#endif
    }

    public static void pop(GuiGraphics g) {
        //#if MC >= 1.21.6
        g.pose().popMatrix();
        //#else
        g.pose().popPose();
        //#endif
    }

    public static void translate(GuiGraphics g, float x, float y) {
        //#if MC >= 1.21.6
        g.pose().translate(x, y);
        //#else
        g.pose().translate(x, y, 0f);
        //#endif
    }

    public static void scale(GuiGraphics g, float sx, float sy) {
        //#if MC >= 1.21.6
        g.pose().scale(sx, sy);
        //#else
        g.pose().scale(sx, sy, 1f);
        //#endif
    }

    /**
     * 이 뒤에 그리는 것을 지금까지 그린 것(HUD의 아이템 그림 포함) 위로 올림. 끝나면 lower().
     * 1.21.6+ 는 새 층을 만들고, 그 전 버전은 아이템이 앞쪽(z 150)에 그려져서 그보다 앞으로 당김
     */
    public static void raise(GuiGraphics g) {
        push(g);
        //#if MC >= 1.21.6
        g.nextStratum();
        //#else
        g.pose().translate(0f, 0f, 300f);
        //#endif
    }

    public static void lower(GuiGraphics g) {
        pop(g);
    }

    // ---------- 잘라내기 (이 안쪽만 그리기) ----------
    /** 지금 이동/크기를 반영해서 잘라내기 (1.21.3 이하는 마인크래프트가 반영을 안 해 줘서 직접 계산) */
    public static void clip(GuiGraphics g, int x1, int y1, int x2, int y2) {
        //#if MC >= 1.21.4
        g.enableScissor(x1, y1, x2, y2);
        //#else
        org.joml.Matrix4f m = g.pose().last().pose();
        org.joml.Vector3f a = m.transformPosition(new org.joml.Vector3f(x1, y1, 0));
        org.joml.Vector3f b = m.transformPosition(new org.joml.Vector3f(x2, y2, 0));
        g.enableScissor((int) Math.floor(Math.min(a.x, b.x)), (int) Math.floor(Math.min(a.y, b.y)),
                (int) Math.ceil(Math.max(a.x, b.x)), (int) Math.ceil(Math.max(a.y, b.y)));
        //#endif
    }

    public static void unclip(GuiGraphics g) {
        g.disableScissor();
    }

    // ---------- 화면 픽셀에 맞추기 ----------
    /** (x, y)에 그릴 것이 화면 픽셀 경계에서 시작하게 지금 위치를 아주 조금 옮김 (반 픽셀 이하) */
    public static void snap(GuiGraphics g, float x, float y) {
        double gs = Minecraft.getInstance().getWindow().getGuiScale();
        //#if MC >= 1.21.6
        var m = g.pose();
        double px = (m.m00 * x + m.m20) * gs, py = (m.m11 * y + m.m21) * gs;
        m.m20 += (float) ((Math.round(px) - px) / gs);
        m.m21 += (float) ((Math.round(py) - py) / gs);
        //#else
        org.joml.Matrix4f m = g.pose().last().pose();
        double px = (m.m00() * x + m.m30()) * gs, py = (m.m11() * y + m.m31()) * gs;
        m.m30(m.m30() + (float) ((Math.round(px) - px) / gs));
        m.m31(m.m31() + (float) ((Math.round(py) - py) / gs));
        //#endif
    }

    /** 글자용: 글자가 서 있는 줄(위에서 7.5칸)이 픽셀 경계에 오게 → 글자 아래위가 흐려지지 않음 */
    public static void snapText(GuiGraphics g, float x, float y) {
        snap(g, x, y + 7.5f);
    }

    // ---------- 텍스처 ----------
    public static ResourceLocation id(String namespace, String path) {
        //#if MC >= 1.21
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //#else
        return new ResourceLocation(namespace, path);
        //#endif
    }

    /** 흰색 텍스처를 color(ARGB)로 물들여 그리기. (x, y)에 w×h 크기, 텍스처의 (u, v)부터 rw×rh 영역, 텍스처 전체 크기 tw×th */
    public static void tex(GuiGraphics g, ResourceLocation id, int x, int y, float u, float v, int w, int h,
                           int rw, int rh, int tw, int th, int color) {
        //#if MC >= 26.4
        g.blit(GuiPipeline.TEXTURED, id, x, y, u, v, w, h, rw, rh, tw, th, color);
        //#elif MC >= 1.21.6
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, rw, rh, tw, th, color);
        //#elif MC >= 1.21.2
        g.blit(RenderType::guiTextured, id, x, y, u, v, w, h, rw, rh, tw, th, color);
        //#else
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, (color >>> 24) / 255f);
        g.blit(id, x, y, w, h, u, v, rw, rh, tw, th);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        //#endif
    }

    // ---------- 글자 / 아이템 ----------
    public static void text(GuiGraphics g, Component text, int x, int y, int color, boolean shadow) {
        Font f = Minecraft.getInstance().font;
        //#if MC >= 26.1
        g.text(f, text, x, y, color, shadow);
        //#else
        g.drawString(f, text, x, y, color, shadow);
        //#endif
    }

    public static void text(GuiGraphics g, String text, int x, int y, int color, boolean shadow) {
        Font f = Minecraft.getInstance().font;
        //#if MC >= 26.1
        g.text(f, text, x, y, color, shadow);
        //#else
        g.drawString(f, text, x, y, color, shadow);
        //#endif
    }

    /** 아이템 위의 개수와 내구도 막대 */
    public static void itemDecorations(GuiGraphics g, ItemStack stack, int x, int y) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        //#if MC >= 26.1
        g.itemDecorations(font, stack, x, y);
        //#else
        g.renderItemDecorations(font, stack, x, y);
        //#endif
    }

    public static void item(GuiGraphics g, ItemStack stack, int x, int y) {
        //#if MC >= 26.1
        g.item(stack, x, y);
        //#else
        g.renderItem(stack, x, y);
        //#endif
    }
}
