package net.minecraftforge.fml.javafmlmod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Legacy Java FML context shim (v26.10-Alpha.2). Mods that still call
 * {@code FMLJavaModLoadingContext.get().getModEventBus()} in their
 * constructor receive the mod-scoped bus injected by the bridge.
 *
 * @author AprismLab@StarsailsClover
 */
public final class FMLJavaModLoadingContext {

    private FMLJavaModLoadingContext() {
    }

    public static FMLJavaModLoadingContext get() {
        // Ensures a mod construction context is active.
        ModLoadingContext.get();
        return new FMLJavaModLoadingContext();
    }

    public IEventBus getModEventBus() {
        return ModLoadingContext.get().getModEventBus();
    }
}