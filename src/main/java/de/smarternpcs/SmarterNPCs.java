package de.smarternpcs;

import de.smarternpcs.minecraft.LumberjackController;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(SmarterNPCs.MODID)
public final class SmarterNPCs {
    public static final String MODID = "smarternpcs";

    public SmarterNPCs() {
        LumberjackController controller = new LumberjackController();
        NeoForge.EVENT_BUS.addListener(controller::onInteract);
        NeoForge.EVENT_BUS.addListener(controller::onTick);
        NeoForge.EVENT_BUS.addListener(controller::onLeave);
        NeoForge.EVENT_BUS.addListener(controller::onDeath);
        NeoForge.EVENT_BUS.addListener(controller::onServerStopped);
    }
}
