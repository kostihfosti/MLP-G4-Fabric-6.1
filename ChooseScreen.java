package com.ponymod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

public class ChooseScreen extends Screen {
    public static CompoundTag preview;

    private static final int[] COLORS = {
            0xFFFFFF, 0xC8C8C8, 0x555555, 0x202020, 0xFF5555, 0xFF9A3C, 0xFFE14D, 0xF5E6A8,
            0x7ED957, 0x2E8B57, 0x5CE1E6, 0x5CA8FF, 0x2B4CBF, 0xC56BFF, 0x6A2C91, 0xFF8FCB,
            0xE0338A, 0x8B5A2B};
    private static final String[] KEYS = {"body", "mane", "tail", "eyes"};
    private static final String[] LABELS = {"Тело", "Грива", "Хвост", "Глаза"};

    private final CompoundTag choice = new CompoundTag();
    private int part = 0;

    public ChooseScreen() {
        super(Component.literal("Кем вы хотите стать?"));
        choice.putInt("type", PonyData.EARTH);
        choice.putInt("body", 0xFF8FCB);
        choice.putInt("mane", 0x6A2C91);
        choice.putInt("tail", 0x6A2C91);
        choice.putInt("eyes", 0x5CA8FF);
    }

    @Override
    protected void init() {
        preview = choice;
        String[] types = {"Земная", "Пегас", "Единорог"};
        for (int i = 0; i < 3; i++) {
            int type = i + 1;
            addRenderableWidget(Button.builder(Component.literal(types[i]), b -> choice.putInt("type", type))
                    .bounds(width / 2 - 125 + i * 85, 22, 80, 20).build());
        }
        for (int i = 0; i < 4; i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.literal(LABELS[i]), b -> part = index)
                    .bounds(width / 2 - 122 + i * 62, height - 72, 58, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> {
            Net.CHANNEL.sendToServer(new Net.Choose(choice.getInt("type"), choice.getInt("body"),
                    choice.getInt("mane"), choice.getInt("tail"), choice.getInt("eyes")));
            // чтобы экран не открылся снова, пока идёт ответ сервера
            PonyData.CLIENT.put(minecraft.player.getUUID(), choice.copy());
            onClose();
        }).bounds(width / 2 - 50, height - 24, 100, 20).build());
    }

    private int swatchX(int i) {
        return width / 2 - 125 + i % 18 * 14;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        int feet = height - 92;
        if (minecraft.player != null) {
            int scale = Math.max(20, Math.min(50, (height - 150) / 2));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, width / 2, feet, scale,
                    width / 2f + 60, feet - 40, minecraft.player);
        }
        g.drawCenteredString(font, "Цвет: " + LABELS[part], width / 2, height - 50, 0xFFFFFF);
        for (int i = 0; i < COLORS.length; i++) {
            int x = swatchX(i), y = height - 40;
            int border = choice.getInt(KEYS[part]) == COLORS[i] ? 0xFFFFFF00 : 0xFF000000;
            g.fill(x, y, x + 13, y + 13, border);
            g.fill(x + 1, y + 1, x + 12, y + 12, 0xFF000000 | COLORS[i]);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (int i = 0; i < COLORS.length; i++) {
            if (x >= swatchX(i) && x < swatchX(i) + 13 && y >= height - 40 && y < height - 27) {
                choice.putInt(KEYS[part], COLORS[i]);
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public void removed() {
        preview = null;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
