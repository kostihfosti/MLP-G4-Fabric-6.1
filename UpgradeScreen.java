package com.ponymod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

public class UpgradeScreen extends Screen {
    private final Button[] buttons = new Button[4];

    public UpgradeScreen() {
        super(Component.literal("Прокачка пони"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < 4; i++) {
            int id = i;
            buttons[i] = addRenderableWidget(Button.builder(Component.literal("+"),
                            b -> Net.CHANNEL.sendToServer(new Net.Action(id)))
                    .bounds(width / 2 + 90, 50 + i * 28, 40, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        CompoundTag t = PonyData.CLIENT.get(minecraft.player.getUUID());
        if (t == null) return;
        int type = t.getInt("type");
        String[] names = {
                "Запас стамины",
                "Восстановление стамины",
                type == PonyData.PEGASUS ? "Скорость полёта и бега" : "Скорость бега",
                type == PonyData.PEGASUS ? "Выносливость крыльев и рывок"
                        : type == PonyData.UNICORN ? "Дальность телепорта и лечение" : "Сила удара и топота"};
        g.drawCenteredString(font, title, width / 2, 15, 0xFFFFFF);
        g.drawCenteredString(font, "Ваш уровень опыта: " + minecraft.player.experienceLevel, width / 2, 30, 0x80FF20);
        for (int i = 0; i < 4; i++) {
            int level = PonyData.level(t, i);
            boolean max = level >= PonyData.MAX_LEVEL;
            buttons[i].active = !max && (minecraft.player.isCreative()
                    || minecraft.player.experienceLevel >= PonyData.cost(t, i));
            int y = 50 + i * 28;
            g.drawString(font, names[i], width / 2 - 135, y + 2, 0xFFFFFF);
            g.drawString(font, level + "/" + PonyData.MAX_LEVEL
                    + (max ? "  максимум" : "  цена: " + PonyData.cost(t, i) + " ур."), width / 2 - 135, y + 12, 0xAAAAAA);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
