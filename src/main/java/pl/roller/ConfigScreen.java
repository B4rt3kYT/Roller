package pl.roller;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private final String[] labels = {"Od (%)", "Do (%)", "Opóźnienie (ticki)", "Max kliknięć"};
    private final TextFieldWidget[] fields = new TextFieldWidget[4];
    private CheckboxWidget stopAbove;

    public ConfigScreen() {
        super(Text.literal("Rolowanie zmianek"));
    }

    @Override
    protected void init() {
        int[] values = {Config.min, Config.max, Config.delay, Config.maxClicks};
        for (int i = 0; i < 4; i++) {
            fields[i] = new TextFieldWidget(textRenderer, width / 2 + 10, 40 + i * 24, 60, 18, Text.literal(labels[i]));
            fields[i].setText("" + values[i]);
            addDrawableChild(fields[i]);
        }
        stopAbove = CheckboxWidget.builder(Text.literal("Stop też powyżej zakresu"), textRenderer)
                .pos(width / 2 - 90, 140).checked(Config.stopAbove).build();
        addDrawableChild(stopAbove);
        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz"), b -> {
            Config.min = parse(0, Config.min);
            Config.max = Math.max(Config.min, parse(1, Config.max));
            Config.delay = Math.max(4, parse(2, Config.delay));
            Config.maxClicks = Math.max(1, parse(3, Config.maxClicks));
            Config.stopAbove = stopAbove.isChecked();
            Config.save();
            close();
        }).dimensions(width / 2 - 50, 170, 100, 20).build());
    }

    private int parse(int i, int fallback) {
        try {
            return Integer.parseInt(fields[i].getText().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFF);
        for (int i = 0; i < 4; i++) {
            context.drawTextWithShadow(textRenderer, labels[i], width / 2 - 90, 45 + i * 24, 0xFFFFFF);
        }
    }
}
