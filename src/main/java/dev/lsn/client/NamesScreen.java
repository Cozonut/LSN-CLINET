package dev.lsn.client;

import dev.lsn.client.module.NameProtect;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

public class NamesScreen extends Screen {
    private final Screen parent;

    public NamesScreen(Screen parent) {
        super(Text.literal("Names"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        NameProtect.editing = true;   // show real names while typing
        field(width / 2 + 5, 40, NameProtect.ownName, v -> NameProtect.ownName = v);
        for (int i = 0; i < 6; i++) {
            int id = i;
            field(width / 2 - 125, 86 + i * 22, NameProtect.real[i], v -> NameProtect.real[id] = v);
            field(width / 2 + 5, 86 + i * 22, NameProtect.fake[i], v -> NameProtect.fake[id] = v);
        }
    }

    private void field(int x, int y, String value, Consumer<String> changed) {
        var box = new TextFieldWidget(textRenderer, x, y, 120, 18, Text.empty());
        box.setMaxLength(16);
        box.setText(value);
        box.setChangedListener(v -> changed.accept(v.replace("=", "")));
        addDrawableChild(box);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Draw.text(context, "Call me:", width / 2 - 60, 45, 0xFFFFFFFF);
        Draw.text(context, "Friend's real name", width / 2 - 125, 70, 0xFFFFFFFF);
        Draw.text(context, "Show as", width / 2 + 5, 70, 0xFFFFFFFF);
        Draw.text(context, "Esc to save", width / 2 - 25, 228, 0xFFAAAAAA);
    }

    @Override
    public void close() {
        NameProtect.editing = false;
        Theme.save();
        client.setScreen(parent);
    }

    @Override
    public void removed() {
        NameProtect.editing = false;
    }
}
