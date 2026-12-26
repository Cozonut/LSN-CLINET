package dev.lsn.client;

import dev.lsn.client.module.AutoCartRefill;
import dev.lsn.client.module.ReaperMacros;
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
    private boolean wasDown;

    @Override
    public void onInitializeClient() {
        // START tick runs before vanilla reads the hotbar keys
        ClientTickEvents.START_CLIENT_TICK.register(this::handleToggle);
        ClientTickEvents.END_CLIENT_TICK.register(reaper::onTick);
        ClientTickEvents.END_CLIENT_TICK.register(cart::onTick);

        // Right Shift opens the menu
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.currentScreen == null
                    && InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT)) {
                mc.setScreen(new ClickGui(reaper, cart));
            }
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            reaper.onAttack(MinecraftClient.getInstance(), player);
            return ActionResult.PASS;
        });

        HudElementRegistry.addLast(Identifier.of("lsnclient", "hud"), (context, counter) -> {
            var font = MinecraftClient.getInstance().textRenderer;
            context.drawTextWithShadow(font, "LSN CLIENT", 4, 4, 0xFFFFFFFF);
            context.drawTextWithShadow(font, "[5] Reaper Macros: " + (reaper.enabled ? "ON" : "OFF"),
                    4, 14, reaper.enabled ? 0xFF55FF55 : 0xFFAAAAAA);
            context.drawTextWithShadow(font, "Auto Cart Refill: " + (cart.enabled ? "ON" : "OFF"),
                    4, 24, cart.enabled ? 0xFF55FF55 : 0xFFAAAAAA);
        });
    }

    private void handleToggle(MinecraftClient mc) {
        boolean down = mc.player != null && mc.currentScreen == null
                && InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_5);
        if (down) {
            // Stop 5 from also selecting hotbar slot 5
            while (mc.options.hotbarKeys[4].wasPressed()) {}
            if (!wasDown) reaper.enabled = !reaper.enabled;
        }
        wasDown = down;
    }
}
