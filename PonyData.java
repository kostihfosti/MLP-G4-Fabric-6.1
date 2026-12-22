package com.ponymod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Все данные пони лежат в NBT игрока и сохраняются после смерти. */
public class PonyData {
    public static final int NONE = 0, EARTH = 1, PEGASUS = 2, UNICORN = 3;
    public static final int UP_STAMINA = 0, UP_REGEN = 1, UP_SPEED = 2, UP_POWER = 3;
    public static final int MAX_LEVEL = 5;

    /** Копия данных на клиенте. */
    public static final Map<UUID, CompoundTag> CLIENT = new ConcurrentHashMap<>();

    public static CompoundTag get(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag pony = persisted.getCompound(PonyMod.ID);
        persisted.put(PonyMod.ID, pony);
        return pony;
    }

    public static int level(CompoundTag tag, int upgrade) {
        return tag.getInt("up" + upgrade);
    }

    public static float maxStamina(CompoundTag tag) {
        return 100 + 30 * level(tag, UP_STAMINA);
    }

    public static int cost(CompoundTag tag, int upgrade) {
        return 2 + 2 * level(tag, upgrade);
    }
}
