package dev.lsn.client;

import dev.lsn.client.module.AutoCartRefill;
import dev.lsn.client.module.PearlEsp;
import dev.lsn.client.module.ReaperMacros;
import dev.lsn.client.module.SpearSwap;
import dev.lsn.client.module.TurtleEsp;
import dev.lsn.client.module.TrapEsp;
import dev.lsn.client.module.*;
import dev.lsn.client.module.Nametags;
import dev.lsn.client.module.ChainCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.ItemTags;
import dev.lsn.client.module.LeverBind;
import dev.lsn.client.module.AutoInvTotem;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class LsnClient implements ClientModInitializer {
    private final ReaperMacros reaper = new ReaperMacros();
    private final AutoCartRefill cart = new AutoCartRefill();
    private final LeverBind lever = new LeverBind();
    private final AutoInvTotem totem = new AutoInvTotem();
    private final SpearSwap spear = new SpearSwap();
    private final boolean[] wasDown = new boolean[19];

    @Override
    public void onInitializeClient() {
        Theme.load();
        // START tick runs before vanilla reads the hotbar keys
        ClientTickEvents.START_CLIENT_TICK.register(this::handleToggle);
        ClientTickEvents.END_CLIENT_TICK.register(reaper::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(cart::onTick);

        // Right Shift opens the menu
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.currentScreen == null
                    && InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT)) {
                mc.setScreen(new ClickGui(reaper, spear, cart, lever, totem));
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player == MinecraftClient.getInstance().player && entity instanceof LivingEntity
                    && player.getMainHandStack().isIn(ItemTags.SWORDS)) {
                ChainCounter.hit();   // checked before Reaper Macros swaps your slot
            }
            reaper.onAttack(MinecraftClient.getInstance(), player);
            return ActionResult.PASS;
        });

        Hud hud = new Hud(List.of(
                new Hud.Line(() -> "Reaper Macros [" + Theme.keyName(Theme.REAPER) + "]", () -> reaper.enabled),
                new Hud.Line(() -> "Spear Swap [" + Theme.keyName(Theme.SPEAR) + "]", () -> spear.enabled),
                new Hud.Line(() -> "Auto Cart Refill [" + Theme.keyName(Theme.CART) + "]", () -> cart.enabled),
                new Hud.Line(() -> "Pearl ESP [" + Theme.keyName(Theme.PEARL) + "]", () -> PearlEsp.enabled),
                new Hud.Line(() -> "Turtle ESP [" + Theme.keyName(Theme.TURTLE_ESP) + "]", () -> TurtleEsp.enabled),
                new Hud.Line(() -> "LeverBind [" + Theme.keyName(Theme.LEVER) + "]", () -> lever.enabled),
                new Hud.Line(() -> "Auto Inv Totem [" + Theme.keyName(Theme.TOTEM) + "]", () -> totem.enabled),
                new Hud.Line(() -> "Trap ESP [" + Theme.keyName(Theme.TRAP_ESP) + "]", () -> TrapEsp.enabled),
                new Hud.Line(() -> "Nametags [" + Theme.keyName(Theme.NAMETAGS) + "]", () -> Nametags.enabled),
                new Hud.Line(() -> "Chain Counter [" + Theme.keyName(Theme.CHAIN_HUD) + "]", () -> ChainCounter.enabled),
                new Hud.Line(() -> "Name Protect [" + Theme.keyName(Theme.NAME_PROTECT) + "]", () -> NameProtect.enabled),
                new Hud.Line(() -> "Cape [" + Theme.keyName(Theme.CAPE) + "]", () -> Cape.enabled),
                new Hud.Line(() -> "Cannon Breaker [" + Theme.keyName(Theme.CANNON) + "]", () -> CannonBreaker.enabled),
                new Hud.Line(() -> "Shard Info [" + Theme.keyName(Theme.SHARD_INFO) + "]", () -> ShardInfo.enabled),
                new Hud.Line(() -> "Scoreboard [" + Theme.keyName(Theme.SCORE) + "]", () -> Scoreboard.enabled),
                new Hud.Line(() -> "Freecam [" + Theme.keyName(Theme.FREECAM) + "]", () -> Freecam.enabled),
                new Hud.Line(() -> "Anti Drop [" + Theme.keyName(Theme.ANTIDROP) + "]", () -> AntiDrop.enabled),
                new Hud.Line(() -> "Aim Optimiser [" + Theme.keyName(Theme.AIM) + "]", () -> AimOptimiser.enabled)));
        HudElementRegistry.addLast(Identifier.of("lsnclient", "scoreboard"), (context, counter) -> Scoreboard.render(context));
        ClientTickEvents.START_CLIENT_TICK.register(CannonBreaker::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(ShardInfo::onTick);
        HudElementRegistry.addLast(Identifier.of("lsnclient", "shard"), (context, counter) -> ShardInfo.render(context));
        HudElementRegistry.addLast(Identifier.of("lsnclient", "nametags"),
                (context, counter) -> Nametags.render(context, counter.getTickProgress(true)));
        HudElementRegistry.addLast(Identifier.of("lsnclient", "chain"), (context, counter) -> ChainCounter.render(context));
        // Start fresh after dying or changing world
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !mc.player.isAlive()) ChainCounter.count = 0;
            if (mc.world == null) Nametags.pops.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(TrapEsp::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(lever::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(totem::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(TurtleEsp::onTick);
        HudElementRegistry.addLast(Identifier.of("lsnclient", "hud"), (context, counter) -> hud.render(context));

        ClientTickEvents.START_CLIENT_TICK.register(spear::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(spear::onEndTick);
    }

    private void handleToggle(MinecraftClient mc) {
        Runnable[] toggles = {
                () -> reaper.enabled = !reaper.enabled,
                null,   // Spear Swap's key performs the lunge instead
                () -> cart.enabled = !cart.enabled,
                () -> PearlEsp.enabled = !PearlEsp.enabled,
                () -> Theme.hud = !Theme.hud,
                () -> TurtleEsp.enabled = !TurtleEsp.enabled,
                null,   // LeverBind's key moves the levers
                () -> totem.enabled = !totem.enabled,
                () -> TrapEsp.enabled = !TrapEsp.enabled,
                () -> Nametags.enabled = !Nametags.enabled,
                () -> ChainCounter.enabled = !ChainCounter.enabled,
                () -> NameProtect.enabled = !NameProtect.enabled,
                () -> Cape.enabled = !Cape.enabled,
                () -> CannonBreaker.enabled = !CannonBreaker.enabled,
                () -> ShardInfo.enabled = !ShardInfo.enabled,
                () -> Scoreboard.enabled = !Scoreboard.enabled,
                () -> Freecam.enabled = !Freecam.enabled,
                () -> AntiDrop.enabled = !AntiDrop.enabled,
                () -> AimOptimiser.enabled = !AimOptimiser.enabled};

        for (int i = 0; i < toggles.length; i++) {
            int key = Theme.BINDS[i];
            boolean down = toggles[i] != null && key > 0 && mc.player != null && mc.currentScreen == null
                    && InputUtil.isKeyPressed(mc.getWindow(), key);
            if (down) {
                // Stop a number bind from also selecting that hotbar slot
                String name = InputUtil.Type.KEYSYM.createFromCode(key).getTranslationKey();
                for (var slot : mc.options.hotbarKeys) {
                    if (slot.getBoundKeyTranslationKey().equals(name)) while (slot.wasPressed()) {}
                }
                if (!wasDown[i]) toggles[i].run();
            }
            wasDown[i] = down;
        }
    }
}
