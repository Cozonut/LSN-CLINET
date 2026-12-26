package dev.lsn.client;

import dev.lsn.client.module.AutoCartRefill;
import dev.lsn.client.module.ReaperMacros;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.function.Supplier;

public class ClickGui extends Screen {
    private final ReaperMacros reaper;
    private final AutoCartRefill cart;

    public ClickGui(ReaperMacros reaper, AutoCartRefill cart) {
        super(Text.literal("LSN CLIENT"));
        this.reaper = reaper;
        this.cart = cart;
    }

    @Override
    protected void init() {
        add(0, () -> "Reaper Macros: " + onOff(reaper.enabled), () -> reaper.enabled = !reaper.enabled);
        add(1, () -> "  Swap back: " + reaper.swapBackTicks + " ticks",
                () -> reaper.swapBackTicks = reaper.swapBackTicks % 10 + 1);
        add(2, () -> "Auto Cart Refill: " + onOff(cart.enabled), () -> cart.enabled = !cart.enabled);
        add(3, () -> "  Refill delay: " + cart.delayTicks + " ticks",
                () -> cart.delayTicks = (cart.delayTicks + 1) % 11);
    }

    private void add(int row, Supplier<String> label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label.get()), button -> {
            action.run();
            button.setMessage(Text.literal(label.get()));
        }).dimensions(width / 2 - 100, 60 + row * 24, 200, 20).build());
    }

    private static String onOff(boolean on) {
        return on ? "ON" : "OFF";
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 40, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
