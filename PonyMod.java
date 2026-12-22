package com.ponymod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(PonyMod.ID)
public class PonyMod {
    public static final String ID = "ponymod";

    public PonyMod() {
        Net.register();
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }
}
