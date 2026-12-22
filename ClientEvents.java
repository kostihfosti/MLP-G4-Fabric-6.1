package com.ponymod;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_R);
    static final KeyMapping ABILITY = key("ability", GLFW.GLFW_KEY_G);
    static final KeyMapping HEAL = key("heal", GLFW.GLFW_KEY_H);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.ponymod." + name, InputConstants.Type.KEYSYM, code, "key.categories.ponymod");
    }

    @Mod.EventBusSubscriber(modid = PonyMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(MENU);
            e.register(ABILITY);
            e.register(HEAL);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("stamina", (gui, g, partial, w, h) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.options.hideGui) return;
                CompoundTag t = PonyData.CLIENT.get(mc.player.getUUID());
                if (t == null || t.getInt("type") == PonyData.NONE) return;
                int type = t.getInt("type");
                float part = t.getFloat("stamina") / PonyData.maxStamina(t);
                String name = type == PonyData.PEGASUS ? "Полёт" : type == PonyData.UNICORN ? "Магия" : "Силы";
                int color = type == PonyData.PEGASUS ? 0xFF5CC8FF : type == PonyData.UNICORN ? 0xFFC56BFF : 0xFF7ED957;
                int x = 10, y = h - 20;
                g.drawString(mc.font, name, x, y - 11, 0xFFFFFF);
                g.fill(x - 1, y - 1, x + 81, y + 6, 0xC0000000);
                g.fill(x, y, x + (int) (80 * part), y + 5, color);
            });
        }
    }

    @Mod.EventBusSubscriber(modid = PonyMod.ID, value = Dist.CLIENT)
    public static class GameBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            CompoundTag t = PonyData.CLIENT.get(mc.player.getUUID());
            if (t == null) return;
            boolean chosen = t.getInt("type") != PonyData.NONE;
            if (!chosen && mc.screen == null) mc.setScreen(new ChooseScreen());
            while (MENU.consumeClick()) if (chosen) mc.setScreen(new UpgradeScreen());
            while (ABILITY.consumeClick()) if (chosen) Net.CHANNEL.sendToServer(new Net.Action(10));
            while (HEAL.consumeClick()) if (chosen) Net.CHANNEL.sendToServer(new Net.Action(11));
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
            PonyData.CLIENT.clear();
        }

        @SubscribeEvent
        public static void render(RenderPlayerEvent.Pre e) {
            CompoundTag t = ChooseScreen.preview != null && e.getEntity() == Minecraft.getInstance().player
                    ? ChooseScreen.preview : PonyData.CLIENT.get(e.getEntity().getUUID());
            if (t == null || t.getInt("type") == PonyData.NONE) return;
            e.setCanceled(true);
            if (!e.getEntity().isInvisible()) PonyRenderer.render(e, t);
        }

        /** Убираем человеческую руку от первого лица. */
        @SubscribeEvent
        public static void arm(RenderArmEvent e) {
            CompoundTag t = PonyData.CLIENT.get(e.getPlayer().getUUID());
            if (t != null && t.getInt("type") != PonyData.NONE) e.setCanceled(true);
        }
    }
}
