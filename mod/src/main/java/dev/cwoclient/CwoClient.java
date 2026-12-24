package dev.cwoclient;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.cwoclient.account.Accounts;
import dev.cwoclient.config.ConfigManager;
import dev.cwoclient.gui.HudEditorScreen;
import dev.cwoclient.gui.AccountsScreen;
import dev.cwoclient.gui.ClickGuiScreen;
import dev.cwoclient.module.HudLayout;
import dev.cwoclient.module.HudModule;
import dev.cwoclient.module.ModuleManager;
import dev.cwoclient.module.impl.AutoGG;
import dev.cwoclient.module.impl.Freelook;
import dev.cwoclient.module.impl.Fullbright;
import dev.cwoclient.module.pvp.Particles;
import dev.cwoclient.module.impl.Reconnect;
import dev.cwoclient.module.impl.ShulkerTooltip;
import dev.cwoclient.module.impl.Zoom;
import dev.cwoclient.util.CombatTracker;
import dev.cwoclient.util.WaypointManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
//#if MC >= 26.1
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//#else
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//#endif
import dev.cwoclient.gui.Draw;
import dev.cwoclient.util.Hotkey;
import dev.cwoclient.util.Mc;
import dev.cwoclient.util.SafeServers;
import net.minecraft.client.gui.GuiGraphics;
import dev.cwoclient.gui.Ui;
import dev.cwoclient.module.Module;
import dev.cwoclient.module.impl.ClientSettings;
import dev.cwoclient.util.Toasts;
import dev.cwoclient.util.WindowIcon;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class CwoClient implements ClientModInitializer {
    private static ModuleManager modules;

    private static KeyMapping menuKey, zoomKey, freelookKey, waypointKey;
    private static Hotkey menuHot, zoomHot, freelookHot, waypointHot;
    private static int testTicks;

    public static ModuleManager modules() { return modules; }

    public static KeyMapping menuKey() { return menuKey; }

    /** 켜져 있으면 그 모듈, 아니면 null (믹스인에서 매 프레임 쓰는 짧은 확인용) */
    public static <T extends Module> T active(Class<T> type) {
        if (modules == null) return null;
        T m = modules.get(type);
        return m != null && m.isEnabled() ? m : null;
    }

    public static void saveConfig() {
        if (modules != null) ConfigManager.save(modules);
    }

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        ConfigManager.load(modules);
        WaypointManager.load();

        menuKey = KeyBindingHelper.registerKeyBinding(Mc.keyMapping("key.cwoclient.menu", InputConstants.KEY_RSHIFT));
        zoomKey = KeyBindingHelper.registerKeyBinding(Mc.keyMapping("key.cwoclient.zoom", InputConstants.KEY_C));
        freelookKey = KeyBindingHelper.registerKeyBinding(Mc.keyMapping("key.cwoclient.freelook", InputConstants.KEY_LALT));
        waypointKey = KeyBindingHelper.registerKeyBinding(Mc.keyMapping("key.cwoclient.waypoint", InputConstants.KEY_B));
        menuHot = new Hotkey(menuKey);
        zoomHot = new Hotkey(zoomKey);
        freelookHot = new Hotkey(freelookKey);
        waypointHot = new Hotkey(waypointKey);

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        //#if MC >= 26.4
        HudElementRegistry.addLast(Draw.id("cwoclient", "hud"), ctx -> renderHud(ctx));
        //#elif MC >= 26.1
        HudElementRegistry.addLast(Draw.id("cwoclient", "hud"), (ctx, tickCounter) -> renderHud(ctx));
        //#else
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> renderHud(ctx));
        //#endif

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()) {
                CombatTracker.onAttack(player, entity);
                Particles p = active(Particles.class);
                if (p != null) p.onAttack(entity);
            }
            return InteractionResult.PASS;
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) modules.get(AutoGG.class).onMessage(message.getString());
        });

        // 일시정지 메뉴 왼쪽 위에 "Cwo" 버튼
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof PauseScreen) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("Cwo"),
                        b -> Mc.setScreen(new ClickGuiScreen(screen))).bounds(4, 4, 50, 20).build());
            }
            if (screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen && active(Reconnect.class) != null) {
                active(Reconnect.class).addButton(Screens.getButtons(screen), w, h);
            }
            // 바닐라 메인 화면 · 서버 목록 오른쪽 위에 계정 바꾸기 버튼
            if (Accounts.available() && (screen instanceof net.minecraft.client.gui.screens.TitleScreen
                    || screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen)) {
                Component label = Component.literal(client.getUser().getName());
                int bw = Math.min(130, Math.max(60, client.font.width(label) + 16));
                Screens.getButtons(screen).add(Button.builder(label, b -> Mc.setScreen(new AccountsScreen(screen)))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Switch account")))
                        .bounds(w - bw - 4, 4, bw, 20).build());
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                literal("wp")
                        .then(literal("add")
                                .then(argument("name", StringArgumentType.word())
                                        .executes(c -> {
                                            var p = c.getSource().getPlayer();
                                            String name = StringArgumentType.getString(c, "name");
                                            WaypointManager.add(name, p.getBlockX(), p.getBlockY(), p.getBlockZ());
                                            c.getSource().sendFeedback(Component.literal("Waypoint added: " + name).withStyle(ChatFormatting.GREEN));
                                            return 1;
                                        })
                                        .then(argument("x", IntegerArgumentType.integer())
                                                .then(argument("y", IntegerArgumentType.integer())
                                                        .then(argument("z", IntegerArgumentType.integer())
                                                                .executes(c -> {
                                                                    String name = StringArgumentType.getString(c, "name");
                                                                    WaypointManager.add(name,
                                                                            IntegerArgumentType.getInteger(c, "x"),
                                                                            IntegerArgumentType.getInteger(c, "y"),
                                                                            IntegerArgumentType.getInteger(c, "z"));
                                                                    c.getSource().sendFeedback(Component.literal("Waypoint added: " + name).withStyle(ChatFormatting.GREEN));
                                                                    return 1;
                                                                }))))))
                        .then(literal("remove")
                                .then(argument("name", StringArgumentType.word())
                                        .executes(c -> {
                                            String name = StringArgumentType.getString(c, "name");
                                            boolean ok = WaypointManager.remove(name);
                                            c.getSource().sendFeedback(Component.literal(ok ? "Removed: " + name : "No waypoint named: " + name)
                                                    .withStyle(ok ? ChatFormatting.YELLOW : ChatFormatting.RED));
                                            return ok ? 1 : 0;
                                        })))
                        .then(literal("list").executes(c -> {
                            var list = WaypointManager.inWorld();
                            if (list.isEmpty()) {
                                c.getSource().sendFeedback(Component.literal("No waypoints saved in this world.").withStyle(ChatFormatting.GRAY));
                            }
                            for (var w : list) {
                                c.getSource().sendFeedback(Component.literal("• " + w.name + "  " + w.x + ", " + w.y + ", " + w.z + "  (" + w.dimension + ")"));
                            }
                            return list.size();
                        }))
                        .then(literal("clear").executes(c -> {
                            WaypointManager.clearWorld();
                            c.getSource().sendFeedback(Component.literal("Cleared all waypoints in this world.").withStyle(ChatFormatting.YELLOW));
                            return 1;
                        }))));

        Accounts.init();
        ClientLifecycleEvents.CLIENT_STARTED.register(WindowIcon::apply);
        if (Boolean.getBoolean("cwo.mixinAudit")) { // 자동 검사용: 아직 안 불린 클래스까지 믹스인을 전부 적용해 봄
            ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
                org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
                System.out.println("[Cwo] Mixin audit OK");
            });
        }
        if (Boolean.getBoolean("cwo.exitAfterAudit")) { // 자동 검사용: 메인 메뉴 → Cwo 메뉴를 차례로 띄우고 종료 (그 사이 화면 사진)
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (Mc.screen() == null && testTicks == 0) return; // 아직 로딩 중
                testTicks++;
                // 실제 마우스 클릭(xdotool)으로 메인 메뉴 버튼이 눌리는지 확인
                if (testTicks == 250 || testTicks == 330) Mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                if (testTicks == 280) testClick("sp");
                if (testTicks == 360) testClick("opt");
                if (testTicks == 320 || testTicks == 400) {
                    Object sc = Mc.screen();
                    System.out.println("[Cwo] Test click result: " + (sc == null ? "null" : sc.getClass().getName()));
                }
                if (testTicks == 400) Mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                if (testTicks == 430) {
                    Mc.screenshot();
                    System.out.println("[Cwo] Test: title");
                }
                if (testTicks == 450) Mc.setScreen(new ClickGuiScreen(Mc.screen()));
                if (testTicks == 600) {
                    Mc.screenshot();
                    System.out.println("[Cwo] Test: menu");
                }
                if (testTicks == 640) Mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                testAccounts(testTicks - 670);
                testReconnect(testTicks - 1130);
                if (testTicks == 1230) Mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                if (testTicks == 1260) testClick("sp");
                if (testTicks == 1350) testClickWidget("Create New World");
                if (testTicks > 1350 && client.player != null && client.level != null) testWorld(++testWorldTicks);
                if (testTicks == 1350 + 20 * 240 && testWorldTicks < 60) { // 4분 안에 월드에 못 들어감
                    System.out.println("[Cwo] World test skipped, screen=" + Mc.screen());
                    testDone();
                }
            });
        }
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            modules.get(Zoom.class).restore();
            modules.get(Fullbright.class).restore();
            saveConfig();
        });
    }

    private static int testBoomAt, testWorldTicks;

    private static void testDone() {
        System.out.println("[Cwo] Test run finished");
        Runtime.getRuntime().halt(0);
    }

    /** 자동 테스트용: 월드 안에서 HUD·편집기·메뉴를 차례로 띄우고 사진 */
    private static void testWorld(int t) {
        var p = Mc.mc().player;
        if (t == 1) Mc.mc().options.pauseOnLostFocus = false;
        if (t == 60) {
            Mc.setScreen(null);
            var inv = p.getInventory();
            var pick = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
            pick.setDamageValue(1490);
            inv.setItem(0, pick);
            inv.setItem(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 12));
            inv.setItem(12, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH, 64));
            var slots = new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
            var items = new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_HELMET, net.minecraft.world.item.Items.DIAMOND_CHESTPLATE, net.minecraft.world.item.Items.IRON_LEGGINGS, net.minecraft.world.item.Items.DIAMOND_BOOTS};
            for (int i = 0; i < 4; i++) p.setItemSlot(slots[i], new net.minecraft.world.item.ItemStack(items[i]));
            dev.cwoclient.module.Presets.apply(dev.cwoclient.module.Presets.ALL.get(0));
            p.setXRot(35f); // 땅 보기
        }
        if (t == 110) testShot("hud-pvp");
        if (t == 115) {
            dev.cwoclient.module.Presets.apply(dev.cwoclient.module.Presets.ALL.get(1));
            for (HudModule h : modules.huds()) if (java.util.Set.of("compass", "inventory", "session").contains(h.getId())) h.setEnabled(true);
            WaypointManager.add("Home", p.getBlockX() + 120, 70, p.getBlockZ() - 40);
        }
        if (t == 150) testShot("hud-survival");
        if (t == 155) Mc.setScreen(new HudEditorScreen(null));
        if (t == 185) testShot("hud-editor");
        if (t == 190) {
            ClickGuiScreen g = new ClickGuiScreen(null);
            for (String id : new String[]{"cps", "zoom", "handview", "durability"}) g.testOpen(id);
            Mc.setScreen(g);
        }
        if (t == 230) testShot("menu-open");
        if (t == 235 && Mc.screen() instanceof ClickGuiScreen g) g.testOpen("presets");
        if (t == 260) testShot("menu-presets");
        if (t == 262) Mc.setScreen(null);
        if (t == 265) testKey("keydown", "c"); // 진짜 키보드 입력
        if (t == 300) {
            System.out.println("[Cwo] Zoom key: vanilla=" + zoomHot.vanillaDown() + " ours=" + zoomHot.down());
            testCheck("zoom key", modules.get(Zoom.class).current() > 3);
            testShot("zoom");
        }
        if (t == 301) testKey("keyup", "c");
        if (t == 330) {
            testCheck("zoom released", modules.get(Zoom.class).current() < 1.05);
            testShot("zoom-off");
        }
        // 프리룩: 진짜 Alt 키를 누르고 한 바퀴 넘게(450도) 돌리면 카메라만 따라오고 몸은 그대로인지
        if (t > 330 && t < 420) {
            Freelook fl = modules.get(Freelook.class);
            if (t == 331) { fl.setEnabled(true); testYaw = p.getYRot(); testKey("keydown", "Alt_L"); }
            if (t >= 346 && t < 356) p.turn(300, 0); // 45도씩 열 번
            if (t == 380) { // 화면이 느려도 새로 그려질 시간을 두고
                System.out.println("[Cwo] Freelook: body " + testYaw + " look " + fl.getYaw() + " camera " + Freelook.cameraYaw);
                testCheck("freelook turns", fl.isActive() && fl.getYaw() - testYaw > 440 && testAngle(Freelook.cameraYaw, fl.getYaw()) < 1);
                testCheck("freelook keeps body", testAngle(p.getYRot(), testYaw) < 1);
                testShot("freelook");
            }
            if (t == 382) testKey("keyup", "Alt_L");
            if (t == 419) testCheck("freelook ends", !fl.isActive() && testAngle(Freelook.cameraYaw, p.getYRot()) < 1);
            return;
        }
        if (t >= 420) t -= 89;
        // 하이픽셀에 접속한 것처럼 해 보고, 꺼졌다가 돌아오는지
        if (t == 335) {
            modules.get(Freelook.class).setEnabled(true);
            modules.get(dev.cwoclient.module.impl.ToggleSprint.class).setEnabled(true);
            SafeServers.testHost = "MC.Hypixel.net:25565";
        }
        if (t == 350) {
            testCheck("safe mode off", !modules.get(Freelook.class).isEnabled() && modules.get(dev.cwoclient.module.impl.ToggleSprint.class).isEnabled()
                    && modules.get(Zoom.class).isEnabled() && !Mc.mc().options.keySprint.isDown());
            testCheck("safe mode keeps choice", modules.get(Freelook.class).save().get("enabled").getAsBoolean());
            testShot("safe-toast");
        }
        if (t == 355) Mc.setScreen(new ClickGuiScreen(null));
        if (t == 385) testShot("safe-menu");
        if (t == 390) { Mc.setScreen(null); SafeServers.testHost = "nothypixel.net"; }
        if (t == 400) {
            testCheck("safe mode back on", modules.get(Freelook.class).isEnabled() && modules.get(dev.cwoclient.module.impl.ToggleSprint.class).isEnabled());
            modules.get(dev.cwoclient.module.impl.ToggleSprint.class).setEnabled(false);
        }
        // 셜커 미리보기: 인벤토리를 열고 셜커 상자 위에 마우스를 올려 봄
        if (t == 405) {
            for (Module m : modules.all()) if (m instanceof HudModule) m.setEnabled(false);
            p.getInventory().setItem(11, ShulkerTooltip.testStack());
            p.getInventory().setItem(12, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 8));
            Mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(p));
        }
        if (t == 410) testMouseSlot(11);
        if (t == 450) {
            testCheck("shulker contents", ShulkerTooltip.contents(p.getInventory().getItem(11)) != null);
            testShot("shulker");
        }
        if (t == 455) testMouseSlot(12);
        if (t == 490) testShot("food");
        if (t == 495) {
            Mc.setScreen(null);
            p.setYRot(0f);
            p.setXRot(0f);
            testWall();
        }
        if (t == 530) testShot("nametag-off");
        if (t == 531) modules.get(dev.cwoclient.module.impl.ClearNametags.class).setEnabled(true);
        if (t == 545) testShot("nametag-on");
        if (t == 546) {
            modules.get(dev.cwoclient.module.pvp.HealthIndicator.class).setEnabled(true);
            dev.cwoclient.module.pvp.HealthIndicator.SHOWN.clear();
            var server = Mc.mc().getSingleplayerServer();
            server.execute(() -> {
                for (String s : new String[]{"^2.6 ^ ^3 {NoAI:1b,Health:4f}", "^3.4 ^ ^5 {NoAI:1b,Health:7f,CustomName:'\"Bessie\"',CustomNameVisible:1b}", "^ ^ ^6 {NoAI:1b,Health:2f}"})
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute as @p at @s run summon minecraft:cow " + s);
            });
        }
        if (t == 596) {
            var shown = dev.cwoclient.module.pvp.HealthIndicator.SHOWN.values();
            testCheck("health indicator", shown.contains("4❤") && shown.contains("7❤") && !shown.contains("2❤"));
            testShot("health");
        }
        if (t == 597) {
            modules.get(dev.cwoclient.module.pvp.HealthIndicator.class).setEnabled(false);
            var server = Mc.mc().getSingleplayerServer(); // 소가 폭발에 죽으면서 내는 연기가 섞이지 않게 먼저 치움
            server.execute(() -> {
                var cows = new java.util.ArrayList<net.minecraft.world.entity.Entity>();
                for (var e : server.overworld().getAllEntities()) if (e.getType().toString().contains("cow")) cows.add(e);
                cows.forEach(net.minecraft.world.entity.Entity::discard);
            });
        }
        if (t >= 546 && t < 600) return;
        if (t >= 600) t -= 50;
        // 첫 폭발의 연기(최대 4초쯤 남음)가 다 사라진 뒤 두 번째 폭발
        if (t >= 590 && t < 690) return;
        if (t >= 690) t -= 100;
        // 같은 자리에서 폭발을 두 번: 그대로 / 숨김
        // (서버가 느리면 늦게 터지므로, 터진 걸 본 뒤에 사진을 찍고 확인)
        if (t == 550 || t == 590) {
            modules.get(dev.cwoclient.module.impl.HideExplosions.class).setEnabled(t == 590);
            dev.cwoclient.module.impl.HideExplosions.seen = dev.cwoclient.module.impl.HideExplosions.hidden = dev.cwoclient.module.impl.HideExplosions.passed = testBoomAt = 0;
            testExplode();
        }
        if (t > 550 && t < 630) {
            if (testBoomAt == 0 && dev.cwoclient.module.impl.HideExplosions.seen > 0) testBoomAt = t;
            if (testBoomAt > 0 && t == testBoomAt + 3) testShot(t < 590 ? "explosion-on" : "explosion-hidden");
        }
        if (t == 589) testCheck("explosions shown when off", testBoomAt > 0 && dev.cwoclient.module.impl.HideExplosions.hidden == 0);
        if (t == 629) System.out.println("[Cwo] Explosion: hidden " + dev.cwoclient.module.impl.HideExplosions.hidden + " passed " + dev.cwoclient.module.impl.HideExplosions.passed);
        if (t == 629) testCheck("explosions hidden", testBoomAt > 0 && dev.cwoclient.module.impl.HideExplosions.passed == 0 && dev.cwoclient.module.impl.HideExplosions.hidden > 0 && !dev.cwoclient.module.impl.HideExplosions.exploding);
        if (t == 635) {
            modules.get(dev.cwoclient.module.hud.LightLevelHud.class).setEnabled(true);
            Mc.mc().getSingleplayerServer().execute(() -> Mc.mc().getSingleplayerServer().getPlayerList().getPlayers().get(0).setHealth(0f));
        }
        if (t == 725) { // (느린 컴퓨터에서도 죽을 시간을 넉넉히)
            testCheck("death point", WaypointManager.inWorld().stream().anyMatch(w -> w.name.equals("Last Death")));
            testShot("death");
        }
        if (t == 730) testDone();
    }

    private static void testExplode() {
        var server = Mc.mc().getSingleplayerServer();
        server.execute(() -> {
            var at = server.getPlayerList().getPlayers().get(0).blockPosition();
            for (int x = 2; x <= 4; x++) server.overworld().setBlockAndUpdate(at.offset(x, 0, 8), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
            server.overworld().explode(null, at.getX() + 3.5, at.getY() + 1.5, at.getZ() + 8.5, 3f, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
        });
    }

    /** 자동 테스트용: 끊김 화면의 다시 접속 버튼 */
    private static void testReconnect(int t) {
        if (t == 0) {
            //#if MC >= 1.20.2
            Reconnect.last = new net.minecraft.client.multiplayer.ServerData("Test", "localhost", net.minecraft.client.multiplayer.ServerData.Type.OTHER);
            //#else
            Reconnect.last = new net.minecraft.client.multiplayer.ServerData("Test", "localhost", false);
            //#endif
            Mc.setScreen(new net.minecraft.client.gui.screens.DisconnectedScreen(new net.minecraft.client.gui.screens.TitleScreen(),
                    Component.literal("Connection Lost"), Component.literal("Timed out")));
        }
        if (t == 20) testShot("reconnect");
        if (t == 25) testClickWidget("Reconnect");
        if (t == 80) testCheck("reconnect button", !(Mc.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen d) || !d.getTitle().getString().equals("Connection Lost"));
    }

    /** 자동 테스트용: 눈앞에 벽을 세우고 그 뒤에 이름표 달린 갑옷 거치대 */
    private static void testWall() {
        var server = Mc.mc().getSingleplayerServer();
        server.execute(() -> {
            var level = server.overworld();
            var at = server.getPlayerList().getPlayers().get(0).blockPosition();
            for (int x = -4; x <= 4; x++) for (int y = -1; y <= 4; y++) for (int z = 0; z <= 8; z++) {
                boolean solid = y == -1 || z == 4 && x < 2;
                level.setBlockAndUpdate(at.offset(x, y, z), (solid ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState());
            }
            for (int i = 0; i < 2; i++) {
                var a = new net.minecraft.world.entity.decoration.ArmorStand(level, at.getX() + (i == 0 ? 0.5 : 3.5), at.getY(), at.getZ() + 6.5);
                a.setCustomName(Component.literal(i == 0 ? "BehindWall" : "InTheOpen"));
                a.setCustomNameVisible(true);
                level.addFreshEntity(a);
            }
        });
    }

    /** 자동 테스트용: 인벤토리 화면에서 i번 칸 위로 마우스만 옮기기 */
    private static void testMouseSlot(int i) {
        var w = Mc.mc().getWindow();
        int x = (w.getGuiScaledWidth() - 176) / 2 + 8 + (i % 9) * 18 + 8, y = (w.getGuiScaledHeight() - 166) / 2 + 84 + (i / 9 - 1) * 18 + 8;
        testMouse("slot " + i, x, y, false);
    }

    private static float testYaw;

    /** 두 방향의 차이 (0~180) */
    private static float testAngle(float a, float b) {
        float d = Math.abs(a - b) % 360;
        return Math.min(d, 360 - d);
    }

    private static void testKey(String action, String key) {
        new Thread(() -> {
            try {
                String ids = new String(new ProcessBuilder("xdotool", "search", "--pid", "" + ProcessHandle.current().pid())
                        .start().getInputStream().readAllBytes()).trim();
                for (String id : ids.split("\\s+")) if (!id.isEmpty()) new ProcessBuilder("xdotool", "windowfocus", id).inheritIO().start().waitFor();
                new ProcessBuilder("xdotool", action, key).inheritIO().start().waitFor();
            } catch (Exception e) {
                System.out.println("[Cwo] Test key failed: " + e);
            }
        }).start();
    }

    private static void testCheck(String what, boolean ok) {
        System.out.println("[Cwo] Check " + (ok ? "OK" : "FAILED") + ": " + what);
    }

    /** 자동 테스트용: 계정 화면을 열고 → 두 번째 계정으로 바꾸고 → 계정 추가 (tools/fake-bridge.py 와 함께) */
    private static void testAccounts(int t) {
        if (t == 0) testClick("account");
        if (t == 80) testCheck("accounts screen opens", Mc.screen() instanceof AccountsScreen);
        if (!(Mc.screen() instanceof AccountsScreen s)) return;
        if (t == 90) testShot("accounts");
        if (t == 95 && s.testRow(0) != null) testClickAt("account row", s.testRow(0)[0], s.testRow(0)[1]);
        if (t == 240) {
            testCheck("switched account", Accounts.current().name().equals("MHF_Steve") && Mc.mc().getUser().getAccessToken().equals("not-a-real-token"));
            testShot("accounts-switched");
        }
        if (t == 245) testClickAt("add account", s.testAdd()[0], s.testAdd()[1]);
        if (t == 300) testShot("accounts-adding");
        if (t == 450) {
            testCheck("added account", Accounts.current().name().equals("MHF_Creeper") && Accounts.list().size() == 3);
            testShot("accounts-added");
        }
    }

    private static void testShot(String name) {
        Mc.screenshot();
        System.out.println("[Cwo] World test: " + name);
    }

    /** 자동 테스트용: 글자가 text인 바닐라 버튼을 진짜 마우스로 클릭 */
    private static void testClickWidget(String text) {
        if (Mc.screen() == null) return;
        for (var c : Mc.screen().children()) {
            if (c instanceof net.minecraft.client.gui.components.AbstractWidget w && w.getMessage().getString().equals(text)) {
                testClickAt(text, w.getX() + w.getWidth() / 2, w.getY() + w.getHeight() / 2);
                return;
            }
        }
        System.out.println("[Cwo] Test: no button \"" + text + "\" on " + Mc.screen());
    }

    /** 자동 테스트용: 메인 메뉴 버튼 위치를 진짜 마우스로 클릭 (리눅스 테스트 컴퓨터의 xdotool) */
    private static void testClick(String id) {
        if (!(Mc.screen() instanceof dev.cwoclient.gui.CwoTitleScreen t)) {
            System.out.println("[Cwo] Test click: title screen is " + Mc.screen());
            return;
        }
        int[] c = t.testCenter(id);
        testClickAt(id, c[0], c[1]);
    }

    private static void testClickAt(String id, int gx, int gy) { testMouse(id, gx, gy, true); }

    private static void testMouse(String id, int gx, int gy, boolean click) {
        int[] c = {gx, gy};
        var w = Mc.mc().getWindow();
        double sx = (double) w.getScreenWidth() / w.getGuiScaledWidth(), sy = (double) w.getScreenHeight() / w.getGuiScaledHeight();
        int px = (int) Math.round(c[0] * sx), py = (int) Math.round(c[1] * sy);
        System.out.println("[Cwo] Test click " + id + " at gui " + c[0] + "," + c[1] + " -> window " + px + "," + py
                + " (fb " + w.getWidth() + "x" + w.getHeight() + ", screen " + w.getScreenWidth() + "x" + w.getScreenHeight()
                + ", gui " + w.getGuiScaledWidth() + "x" + w.getGuiScaledHeight() + ")");
        new Thread(() -> {
            try {
                // 게임 창(들)을 화면 왼쪽 위로 옮기고 절대 좌표로 이동 (SDL 은 창이 여러 개 잡힐 수 있음)
                String ids = new String(new ProcessBuilder("xdotool", "search", "--pid", "" + ProcessHandle.current().pid())
                        .start().getInputStream().readAllBytes()).trim();
                for (String id2 : ids.split("\\s+")) {
                    if (!id2.isEmpty()) new ProcessBuilder("xdotool", "windowmove", id2, "0", "0").inheritIO().start().waitFor();
                }
                Thread.sleep(300);
                for (int i = 0; i < 3; i++) {
                    new ProcessBuilder("xdotool", "mousemove", "" + (px + i), "" + py).inheritIO().start().waitFor();
                    Thread.sleep(150);
                }
                new ProcessBuilder("xdotool", "mousemove", "" + px, "" + py).inheritIO().start().waitFor();
                Thread.sleep(300);
                System.out.println("[Cwo] Test click windows=" + ids.replace('\n', ' ') + " pointer=" + new String(new ProcessBuilder("xdotool", "getmouselocation")
                        .start().getInputStream().readAllBytes()).trim());
                if (click) new ProcessBuilder("xdotool", "click", "1").inheritIO().start().waitFor();
            } catch (Exception e) {
                System.out.println("[Cwo] Test click failed: " + e);
            }
        }).start();
    }

    private static void renderHud(GuiGraphics ctx) {
        if (Mc.hudHidden() || Mc.debugShown() && !modules.get(ClientSettings.class).hudInDebug.isOn()) return;
        if (Mc.screen() instanceof HudEditorScreen) return; // 편집기가 직접 그림
        HudLayout.beginFrame(false);
        for (HudModule h : modules.huds()) {
            if (!h.isEnabled() || !h.shouldRender()) continue;
            try {
                h.render(ctx, false);
            } catch (Exception e) {
                System.err.println("[Cwo] HUD error (" + h.getId() + "): " + e);
            }
        }
        Draw.raise(ctx);
        Toasts.render(ctx, ctx.guiWidth());
        Draw.lower(ctx);
    }

    private void onTick(Minecraft mc) {
        SafeServers.tick();
        Reconnect.remember();
        for (Hotkey k : new Hotkey[]{menuHot, freelookHot, zoomHot, waypointHot}) k.tick();
        modules.get(Freelook.class).update(freelookHot.down(), freelookHot.pressed());
        modules.get(Zoom.class).update(zoomHot.down(), zoomHot.pressed());
        if (menuHot.pressed() && Mc.screen() == null && mc.player != null) Mc.setScreen(new ClickGuiScreen(null));

        if (waypointHot.pressed()) {
            if (mc.player != null) {
                int n = WaypointManager.inWorld().size() + 1;
                String name = "WP" + n;
                WaypointManager.add(name, mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
                Toasts.show("flag", "Waypoint " + name + " added", mc.player.getBlockX() + ", " + mc.player.getBlockY() + ", " + mc.player.getBlockZ(), 0);
            }
        }

        handleToggleKeys(mc);
        CombatTracker.tick();
        dev.cwoclient.module.hud.SessionHud.track(mc.level != null);
        modules.tick();
    }

    /** 모드마다 정한 단축키 (설정의 Toggle Key). 화면이 열려 있지 않을 때만 */
    private final java.util.Map<Module, Boolean> keyDown = new java.util.HashMap<>();

    private void handleToggleKeys(Minecraft mc) {
        for (Module m : modules.all()) {
            if (!m.isToggleable() || !m.toggleKey.isBound()) continue;
            boolean down = Mc.screen() == null && Mc.keyDown(m.toggleKey.get());
            boolean was = keyDown.getOrDefault(m, false);
            keyDown.put(m, down);
            if (down && !was && m.isBlocked()) {
                Toasts.show(m.getIcon(), m.getName(), "Not available on Hypixel", 0xFFFBBF24);
            } else if (down && !was) {
                m.toggle();
                if (modules.get(ClientSettings.class).toasts.isOn()) {
                    Toasts.show(m.getIcon(), m.getName(), m.isEnabled() ? "Enabled" : "Disabled",
                            m.isEnabled() ? Ui.SUCCESS : 0xFF6B6B78);
                }
                saveConfig();
            }
        }
    }
}
