package net.minecraftforge.fml;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.ModConfig;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge loading-context shim (v26.10-Alpha.2), bound per mod construction by
 * the extension bridge.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ModLoadingContext {

    private static final ThreadLocal<ModLoadingContext> CURRENT = new ThreadLocal<>();

    private final ModContainer container;
    private final IEventBus modEventBus;

    private ModLoadingContext(ModContainer container, IEventBus modEventBus) {
        this.container = container;
        this.modEventBus = modEventBus;
    }

    /** Pushed by the Forge bridge for the duration of a mod constructor. */
    public static void enter(ModContainer container, IEventBus modEventBus) {
        CURRENT.set(new ModLoadingContext(container, modEventBus));
    }

    /** Popped by the Forge bridge after a mod constructor returns. */
    public static void exit() {
        CURRENT.remove();
    }

    public static ModLoadingContext get() {
        ModLoadingContext context = CURRENT.get();
        if (context == null) {
            throw new IllegalStateException(
                    "ModLoadingContext.get() called outside Forge mod construction");
        }
        return context;
    }

    public ModContainer getActiveContainer() {
        return container;
    }

    public IEventBus getModEventBus() {
        return modEventBus;
    }

    public void registerConfig(ModConfig.Type type, ForgeConfigSpec spec) {
        container.registerConfig(type, spec);
    }

    public void registerConfig(ModConfig.Type type, ForgeConfigSpec spec, String fileName) {
        container.registerConfig(type, spec, fileName);
    }
}