package pl.autorepair;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class AutoRepairScreen extends Screen {
    public AutoRepairScreen() {
        super(Text.literal("Auto Repair"));
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(napis(), przycisk -> {
            AutoRepair.przelacz();
            przycisk.setMessage(napis());
        }).dimensions(width / 2 - 100, height / 2 - 10, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Zamknij"), przycisk -> close())
                .dimensions(width / 2 - 100, height / 2 + 16, 200, 20).build());
    }

    private static Text napis() {
        return Text.literal("Auto naprawa: " + (AutoRepair.wlaczony ? "WŁĄCZONA" : "WYŁĄCZONA"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 35, 0xFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
