package dev.cwoclient.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.realmsclient.gui.RealmsDataFetcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 게임이 켜질 때 계정에 맞춰 한 번만 만드는 것들. 계정을 바꾸면 이것들도 새로 만들어 넣음 (SessionSwitch) */
@Mixin(Minecraft.class)
public interface MinecraftSessionAccessor {
    @Mutable @Accessor("userApiService") void cwoclient$setUserApiService(UserApiService service);
    @Mutable @Accessor("playerSocialManager") void cwoclient$setPlayerSocialManager(PlayerSocialManager manager);
    @Accessor("telemetryManager") ClientTelemetryManager cwoclient$telemetryManager();
    @Mutable @Accessor("telemetryManager") void cwoclient$setTelemetryManager(ClientTelemetryManager manager);
    @Mutable @Accessor("profileKeyPairManager") void cwoclient$setProfileKeyPairManager(ProfileKeyPairManager manager);
    @Accessor("reportingContext") void cwoclient$setReportingContext(ReportingContext context);
    @Mutable @Accessor("realmsDataFetcher") void cwoclient$setRealmsDataFetcher(RealmsDataFetcher fetcher);

    //#if MC >= 26.3
    @Mutable @Accessor("profileFuture") void cwoclient$setProfileFuture(java.util.concurrent.CompletableFuture<com.mojang.authlib.services.ProfileResult> future);
    //#elif MC >= 1.20.2
    @Mutable @Accessor("profileFuture") void cwoclient$setProfileFuture(java.util.concurrent.CompletableFuture<com.mojang.authlib.yggdrasil.ProfileResult> future);
    //#else
    @Accessor("profileProperties") com.mojang.authlib.properties.PropertyMap cwoclient$profileProperties();
    //#endif

    //#if MC >= 1.20.3
    @Mutable @Accessor("userPropertiesFuture") void cwoclient$setUserPropertiesFuture(java.util.concurrent.CompletableFuture<UserApiService.UserProperties> future);
    //#endif

    //#if MC >= 26.2
    @Accessor("remoteFriendListUpdateHandler") net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler cwoclient$friendUpdates();
    @Mutable @Accessor("remoteFriendListUpdateHandler") void cwoclient$setFriendUpdates(net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler handler);
    //#endif

    //#if MC >= 26.4
    @Accessor("signalingClient") com.mojang.authlib.services.signaling.MinecraftServicesSignalingService cwoclient$signaling();
    @Mutable @Accessor("signalingClient") void cwoclient$setSignaling(com.mojang.authlib.services.signaling.MinecraftServicesSignalingService signaling);
    //#endif
}
