package dev.cwoclient.util;

//#if MC < 26.3
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
//#endif
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/**
 * 게임 창 아이콘을 Cwo 아이콘으로 바꿉니다 (작업 표시줄·창 왼쪽 위).
 * 크기마다 따로 그린 그림(16·32·48·128·256)을 넘겨서 운영체제가 알맞은 크기를 고르게 합니다.
 * macOS는 창 아이콘이 없어서(GLFW가 무시) 건너뜁니다.
 */
public final class WindowIcon {
    private static final int[] SIZES = {16, 32, 48, 128, 256};

    private WindowIcon() {}

    public static void apply(Minecraft mc) {
        //#if MC < 26.3
        if (System.getProperty("os.name", "").toLowerCase().contains("mac")) return;
        List<ByteBuffer> pixels = new ArrayList<>();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            GLFWImage.Buffer images = GLFWImage.malloc(SIZES.length, stack);
            for (int i = 0; i < SIZES.length; i++) {
                byte[] bytes;
                try (InputStream in = WindowIcon.class.getResourceAsStream("/assets/cwoclient/window/icon_" + SIZES[i] + ".png")) {
                    if (in == null) return;
                    bytes = in.readAllBytes();
                }
                ByteBuffer file = MemoryUtil.memAlloc(bytes.length);
                file.put(bytes).flip();
                IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), ch = stack.mallocInt(1);
                ByteBuffer img = STBImage.stbi_load_from_memory(file, w, h, ch, 4);
                MemoryUtil.memFree(file);
                if (img == null) return;
                pixels.add(img);
                images.position(i).width(w.get(0)).height(h.get(0)).pixels(img);
            }
            images.position(0);
            //#if MC >= 1.21.9
            GLFW.glfwSetWindowIcon(mc.getWindow().handle(), images);
            //#else
            GLFW.glfwSetWindowIcon(mc.getWindow().getWindow(), images);
            //#endif
        } catch (Throwable e) {
            System.err.println("[Cwo] Could not set window icon: " + e);
        } finally {
            for (ByteBuffer b : pixels) STBImage.stbi_image_free(b);
        }
        //#endif
        // 26.3 부터는 창 라이브러리가 GLFW → SDL 로 바뀌어서 기본 아이콘 그대로 둠
    }
}
