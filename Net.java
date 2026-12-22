package com.ponymod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.UUID;

public class Net {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(PonyMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Sync(UUID id, CompoundTag tag) {}
    public record Choose(int type, int body, int mane, int tail, int eyes) {}
    /** action: 0..3 прокачка, 10 способность G, 11 лечение H */
    public record Action(int action) {}

    public static void register() {
        CHANNEL.registerMessage(0, Sync.class,
                (m, b) -> { b.writeUUID(m.id); b.writeNbt(m.tag); },
                b -> new Sync(b.readUUID(), b.readNbt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> PonyData.CLIENT.put(m.id, m.tag));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(1, Choose.class,
                (m, b) -> { b.writeInt(m.type); b.writeInt(m.body); b.writeInt(m.mane); b.writeInt(m.tail); b.writeInt(m.eyes); },
                b -> new Choose(b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> ServerEvents.choose(ctx.get().getSender(), m));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(2, Action.class,
                (Action m, FriendlyByteBuf b) -> b.writeInt(m.action),
                b -> new Action(b.readInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> ServerEvents.action(ctx.get().getSender(), m.action));
                    ctx.get().setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sync(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p),
                new Sync(p.getUUID(), PonyData.get(p).copy()));
    }
}
