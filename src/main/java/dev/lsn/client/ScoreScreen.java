package dev.lsn.client;

import dev.lsn.client.module.Scoreboard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class ScoreScreen extends Screen {
    private final Screen parent;

    public ScoreScreen(Screen parent) {
        super(Text.literal("Scoreboard text"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        for (int i = 0; i < Scoreboard.values.length; i++) {
            int id = i;
            var box = new TextFieldWidget(textRenderer, width / 2 - 40, 40 + i * 24, 140, 18, Text.empty());
            box.setMaxLength(24);
            box.setText(Scoreboard.values[i]);
            box.setChangedListener(v -> Scoreboard.values[id] = v);
            addDrawableChild(box);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        for (int i = 0; i < Scoreboard.LABELS.length; i++) {
            Draw.text(context, Scoreboard.LABELS[i], width / 2 - 100, 45 + i * 24, 0xFFFFFFFF);
        }
        Draw.text(context, "Leave Name empty to use your own. Esc to save.", width / 2 - 100, 190, 0xFFAAAAAA);
    }

    @Override
    public void close() {
        Theme.save();
        client.setScreen(parent);
    }
}
