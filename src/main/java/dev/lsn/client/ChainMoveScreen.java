package dev.lsn.client;

import dev.lsn.client.module.ChainCounter;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Click or drag anywhere to place the chain counter. */
public class ChainMoveScreen extends Screen {
    private final Screen parent;

    public ChainMoveScreen(Screen parent) {
        super(Text.literal("Move chain counter"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Draw.text(context, "Click or drag to place the counter. Esc when done.", 10, 10, Theme.get(Theme.TEXT));
        if (ChainCounter.x == 0) context.fill(width / 2, 0, width / 2 + 1, height, 0x60FFFFFF);
        if (ChainCounter.y == 0) context.fill(0, height / 2, width, height / 2 + 1, 0x60FFFFFF);
        ChainCounter.draw(context, 12);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}   // no blur

    private boolean place(Click click) {
        ChainCounter.x = Snap.to((int) click.x() - width / 2, 0);
        ChainCounter.y = Snap.to((int) click.y() - height / 2, 0, -16, 16);
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        return place(click);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        return place(click);
    }

    @Override
    public void close() {
        Theme.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
