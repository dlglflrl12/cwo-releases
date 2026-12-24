package dev.cwoclient.util;

import dev.cwoclient.CwoClient;
import dev.cwoclient.module.Module;
import dev.cwoclient.module.impl.ClientSettings;
import java.util.Locale;
import java.util.Set;

/**
 * 하이픽셀에 있는 동안 규칙에 걸릴 수 있는 모드를 잠깐 꺼 둡니다. 나가면 원래대로 돌아옵니다.
 * 켜짐/꺼짐 설정 자체는 건드리지 않아서 (Module.setBlocked), 게임이 갑자기 꺼져도 설정이 남습니다.
 *
 * 기준: Hypixel "Allowed Modifications" — 자동 달리기 같은 자동화, 시점 바꾸기, 거리 표시, 다른 플레이어 체력 표시,
 * 미니맵류는 금지이고, 허용 목록(성능·꾸미기·일반 HUD·밝기)에 분명히 들어가지 않는 것도 금지로 보라고 안내함.
 */
public final class SafeServers {
    /** 규칙에 이름이 나오거나 그 설명에 그대로 해당하는 것 */
    private static final Set<String> RISKY = Set.of("freelook", "waypoints", "autogg", "blockinfo", "reach", "nametags", "deathpoint", "health");
    /** 규칙에 분명히 적혀 있지 않은 것 (Strict 에서만 끔) */
    private static final Set<String> UNCLEAR = Set.of("togglesprint", "combo", "hitboxes", "fog", "time", "weather", "overlays", "chunkborders", "zoom", "light", "explosions", "shulkertooltip", "iteminfo");

    private static boolean active;
    private static int announce; // 접속 화면이 끝난 뒤 알림을 띄우려고 기다리는 중 (끈 개수)
    /** 자동 검사용: 이 주소에 접속한 것처럼 */
    public static String testHost;

    /* 토글 스프린트는 계속 쓸 수 있지만, 저절로 달리는 것(auto-sprint)은 금지라서 달리기 키로 켜야 함 — ToggleSprint 참고 */
    private SafeServers() {}

    /** 지금 하이픽셀이라 막는 중인지 */
    public static boolean active() { return active; }

    /** 매 틱 맨 처음에 (다른 모드가 움직이기 전에) */
    public static void tick() {
        String mode = CwoClient.modules().get(ClientSettings.class).safeMode.get();
        boolean on = !mode.equals("Off") && onHypixel();
        int stopped = 0;
        for (Module m : CwoClient.modules().all()) {
            boolean block = on && (RISKY.contains(m.getId()) || mode.equals("Strict") && UNCLEAR.contains(m.getId()));
            if (block == m.isBlocked()) continue;
            if (block && m.isEnabled()) stopped++;
            m.setBlocked(block);
        }
        active = on;
        if (!on) announce = 0;
        announce += stopped;
        if (announce > 0 && Mc.screen() == null && Mc.mc().player != null) {
            Toasts.show("alert", "Hypixel Safe Mode", announce + (announce == 1 ? " mod" : " mods") + " off until you leave", 0xFFFBBF24, 5000);
            announce = 0;
        }
    }

    private static boolean onHypixel() {
        if (testHost != null) return isHypixel(testHost);
        var connection = Mc.mc().getConnection();
        if (connection == null) return false;
        var server = Mc.mc().getCurrentServer();
        if (server != null && isHypixel(server.ip)) return true;
        // 다른 주소로 연결해 들어온 경우: 서버가 알려 주는 이름으로 확인
        //#if MC >= 1.20.2
        String brand = connection.serverBrand();
        //#else
        String brand = Mc.mc().player == null ? null : Mc.mc().player.getServerBrand();
        //#endif
        return brand != null && brand.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    public static boolean isHypixel(String address) {
        String host = address.trim().toLowerCase(Locale.ROOT).replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }
}
