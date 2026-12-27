package dev.lsn.client;

import dev.lsn.client.module.Friends;
import dev.lsn.client.module.Team;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/** Text boxes for the friends list or the team server settings. */
public class FieldsScreen extends Screen {
    private final Screen parent;
    private final boolean friends;

    public FieldsScreen(Screen parent, boolean friends) {
        super(Text.literal(friends ? "Friends" : "Team"));
        this.parent = parent;
        this.friends = friends;
    }

    @Override
    protected void init() {
        if (friends) {
            for (int i = 0; i < Friends.names.length; i++) {
                int id = i;
                field(width / 2 - 75, 34 + i * 22, 150, 16, Friends.names[i], v -> Friends.names[id] = v.trim());
            }
        } else {
            field(width / 2 - 140, 60, 280, 200, Team.url, v -> Team.url = v.trim());
            field(width / 2 - 140, 110, 280, 40, Team.code, v -> Team.code = v.trim());
        }
    }

    private void field(int x, int y, int w, int max, String value, Consumer<String> changed) {
        var box = new TextFieldWidget(textRenderer, x, y, w, 18, Text.empty());
        box.setMaxLength(max);
        box.setText(value);
        box.setChangedListener(changed);
        addDrawableChild(box);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (friends) {
            Draw.text(context, "Friends (exact usernames). Esc to save.", width / 2 - 75, 18, 0xFFFFFFFF);
        } else {
            Draw.text(context, "Relay server address, starting wss://", width / 2 - 140, 48, 0xFFFFFFFF);
            Draw.text(context, "Team code: 8 or more characters, same for everyone", width / 2 - 140, 98, 0xFFFFFFFF);
            Draw.text(context, "Anyone with the code can see your position. Esc to save.", width / 2 - 140, 140, 0xFFAAAAAA);
        }
    }

    @Override
    public void close() {
        Theme.save();
        client.setScreen(parent);
    }
}
