package dev.cwoclient.account;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.gui.RealmsDataFetcher;
import dev.cwoclient.mixin.MinecraftSessionAccessor;
import dev.cwoclient.mixin.UserAccessor;
import dev.cwoclient.util.Mc;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;

/**
 * 게임을 끄지 않고 로그인 계정을 바꿉니다.
 * 마인크래프트는 켜질 때 계정에 묶인 것들(채팅 서명 키, 차단·친구 목록, 스킨, Realms …)을 한 번만 만들기 때문에,
 * 이름과 토큰만 바꾸면 반쪽만 바뀝니다. 그래서 바닐라가 켜질 때 하는 순서 그대로 전부 새로 만듭니다.
 */
public final class SessionSwitch {
    /** 런처가 알려 준 로그인 정보. 화면이나 기록에 남지 않게 toString 에 토큰을 넣지 않음 */
    public record Login(String name, String uuid, String token, String xuid) {
        @Override public String toString() { return "Login[" + name + "]"; }
    }

    private SessionSwitch() {}

    /** "-"가 있든 없든 읽음 */
    public static UUID parseUuid(String s) {
        String h = s.replace("-", "");
        if (h.length() != 32) throw new IllegalArgumentException("Bad account id");
        return new UUID(Long.parseUnsignedLong(h.substring(0, 16), 16), Long.parseUnsignedLong(h.substring(16), 16));
    }

    /** 지금은 바꿀 수 있는 때인지 (월드·서버 안이나 접속 중에는 안 됨) */
    public static boolean allowed() {
        Minecraft mc = Mc.mc();
        return mc.level == null && mc.getSingleplayerServer() == null && mc.getConnection() == null
                && !(Mc.screen() instanceof net.minecraft.client.gui.screens.ConnectScreen);
    }

    /** 인터넷이 필요한 준비 (게임이 멈추지 않게 뒤에서 실행). 돌려준 Runnable 은 게임 스레드에서 실행해야 함 */
    public static Runnable prepare(Login login) {
        Minecraft mc = Mc.mc();
        UUID id = parseUuid(login.uuid());
        //#if MC >= 26.4
        var service = com.mojang.authlib.services.MinecraftServicesDiscoveryService.create(mc.getProxy(), true, net.minecraft.SharedConstants.getCurrentVersion().id());
        //#elif MC >= 26.3
        var service = com.mojang.authlib.services.MinecraftServicesDiscoveryService.create(mc.getProxy(), true);
        //#else
        var service = new com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService(mc.getProxy());
        //#endif
        UserApiService made;
        try {
            made = service.createUserApiService(login.token());
        } catch (Exception e) { // 바닐라와 같이: 실패해도 게임은 계속 (멀티플레이 정보만 빠짐)
            System.err.println("[Cwo] Could not load account info: " + e);
            made = UserApiService.OFFLINE;
        }
        final UserApiService api = made;

        //#if MC >= 1.20.3
        UserApiService.UserProperties found;
        try {
            found = api.fetchProperties();
        } catch (Exception e) {
            System.err.println("[Cwo] Could not load account settings: " + e);
            found = UserApiService.OFFLINE_PROPERTIES;
        }
        final var properties = found;
        //#endif

        // 스킨이 들어 있는 프로필
        //#if MC >= 26.3
        com.mojang.authlib.services.ProfileResult result = null;
        //#elif MC >= 1.20.2
        com.mojang.authlib.yggdrasil.ProfileResult result = null;
        //#else
        com.mojang.authlib.GameProfile result = null;
        //#endif
        try {
            //#if MC >= 1.21.9
            result = mc.services().sessionService().fetchProfile(id, true);
            //#elif MC >= 1.20.2
            result = mc.getMinecraftSessionService().fetchProfile(id, true);
            //#else
            result = mc.getMinecraftSessionService().fillProfileProperties(new com.mojang.authlib.GameProfile(id, login.name()), false);
            //#endif
        } catch (Exception e) {
            System.err.println("[Cwo] Could not load the skin: " + e);
        }
        final var profile = result;

        //#if MC >= 26.2
        final var friends = service.createFriendsService(login.token());
        //#endif
        //#if MC >= 26.4
        final var signaling = service.createSignalingService(login.token());
        //#endif

        return () -> {
            UserAccessor user = (UserAccessor) (Object) mc.getUser();
            user.cwoclient$setName(login.name());
            //#if MC >= 1.20.2
            user.cwoclient$setUuid(id);
            //#else
            user.cwoclient$setUuid(id.toString().replace("-", ""));
            //#endif
            user.cwoclient$setAccessToken(login.token());
            user.cwoclient$setXuid(login.xuid().isEmpty() ? Optional.empty() : Optional.of(login.xuid()));
            //#if MC < 1.21.9
            user.cwoclient$setType(net.minecraft.client.User.Type.MSA);
            //#endif

            MinecraftSessionAccessor game = (MinecraftSessionAccessor) mc;
            game.cwoclient$setUserApiService(api);
            //#if MC >= 1.20.3
            game.cwoclient$setUserPropertiesFuture(java.util.concurrent.CompletableFuture.completedFuture(properties));
            //#endif
            //#if MC >= 1.20.2
            game.cwoclient$setProfileFuture(java.util.concurrent.CompletableFuture.completedFuture(profile));
            //#else
            game.cwoclient$profileProperties().clear();
            if (profile != null) game.cwoclient$profileProperties().putAll(profile.getProperties());
            //#endif

            // 친구 · 차단 목록
            //#if MC >= 26.4
            if (game.cwoclient$signaling() != null) game.cwoclient$signaling().close();
            //#endif
            //#if MC >= 26.2
            game.cwoclient$friendUpdates().close();
            var updates = new net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler(friends, mc);
            game.cwoclient$setFriendUpdates(updates);
            PlayerSocialManager social = new PlayerSocialManager(mc, api, friends, updates);
            game.cwoclient$setPlayerSocialManager(social);
            if (social.isFriendListEnabled()) updates.start();
            //#else
            game.cwoclient$setPlayerSocialManager(new PlayerSocialManager(mc, api));
            //#endif
            //#if MC >= 26.4
            game.cwoclient$setSignaling(signaling);
            signaling.addPresenceListener(social.getPresenceHandler()::updatePresenceWith);
            signaling.addFriendsListener(u -> updates.applyFriendUpdate(u.updateType(), u.friendDto()));
            signaling.start();
            //#endif

            // 채팅 서명 키 · 신고 · 사용 통계
            game.cwoclient$telemetryManager().close();
            game.cwoclient$setTelemetryManager(new ClientTelemetryManager(mc, api, mc.getUser()));
            game.cwoclient$setProfileKeyPairManager(ProfileKeyPairManager.create(api, mc.getUser(), mc.gameDirectory.toPath()));
            game.cwoclient$setReportingContext(ReportingContext.create(ReportEnvironment.local(), api));

            // Realms
            //#if MC >= 1.21.5
            dev.cwoclient.mixin.RealmsClientAccessor.cwoclient$setInstance(null);
            game.cwoclient$setRealmsDataFetcher(new RealmsDataFetcher(RealmsClient.getOrCreate(mc)));
            //#else
            game.cwoclient$setRealmsDataFetcher(new RealmsDataFetcher(RealmsClient.create(mc)));
            //#endif
        };
    }
}
