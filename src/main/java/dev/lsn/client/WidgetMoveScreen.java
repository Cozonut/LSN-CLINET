package dev.lsn.client;

import dev.lsn.client.module.Widgets;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Drag the FPS, Spotify and direction boxes. */
public class WidgetMoveScreen extends Screen {
    private final Screen parent;
    private int held = -1, grabX, grabY;

    public WidgetMoveScreen(Screen parent) {
        super(Text.literal("Move boxes"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Draw.text(context, "Drag to the grid. Hold Shift for free placing. Esc when done.", 10, 10, Theme.get(Theme.TEXT));
        Snap.lines(context, width, height);
        for (int i = 0; i < 3; i++) Widgets.draw(context, i);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int i = 0; i < 3; i++) {
            int x = Math.max(0, Math.min(Widgets.pos[i][0], width - Widgets.width[i]));
            int y = Math.max(0, Math.min(Widgets.pos[i][1], height - 18));
            if (click.x() >= x && click.x() < x + Widgets.width[i] && click.y() >= y && click.y() < y + 18) {
                held = i;
                grabX = (int) click.x() - x;
                grabY = (int) click.y() - y;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (held >= 0) {
            int w = Widgets.width[held];
            Widgets.pos[held][0] = Snap.grid((int) click.x() - grabX, (width - w) / 2);
            Widgets.pos[held][1] = Snap.grid((int) click.y() - grabY, (height - 18) / 2);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        held = -1;
        return true;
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
