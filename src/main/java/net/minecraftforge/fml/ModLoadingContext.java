package net.minecraftforge.fml;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge loading-context shim (v26.10-Alpha.3), bound per mod construction by
 * the extension bridge. Official Forge 1.21.4 injects
 * {@link FMLJavaModLoadingContext} (a subtype of this class) into mod
 * constructors, so this class is extensible and shares its instance state
 * with that subtype.
 *
 * @author AprismLab@StarsailsClover
 */
public class ModLoadingContext {

    private static final ThreadLocal<ModLoadingContext> CURRENT = new ThreadLocal<>();

    private final ModContainer container;
    private final IEventBus modEventBus;

    protected ModLoadingContext(ModContainer container, IEventBus modEventBus) {
        this.container = container;
        this.modEventBus = modEventBus;
    }

    /** Pushed by the Forge bridge for the duration of a mod constructor. */
    public static void enter(ModContainer container, IEventBus modEventBus) {
        enter(new FMLJavaModLoadingContext(container, modEventBus));
    }

    /** Pushes an already-created context (used for official constructor injection). */
    public static void enter(ModLoadingContext context) {
        CURRENT.set(context);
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

    public ModContainer getContainer() {
        return container;
    }

    public String getActiveNamespace() {
        return container.getModId();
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

    /**
     * Matches the official Forge binary descriptor
     * {@code (ModConfig$Type, IConfigSpec)V}.
     *
     * @param type config type
     * @param spec config spec implementation
     */
    public void registerConfig(ModConfig.Type type, IConfigSpec<?> spec) {
        registerConfig(type, spec, null);
    }

    /**
     * Matches the official Forge binary descriptor
     * {@code (ModConfig$Type, IConfigSpec, String)V}.
     *
     * @param type     config type
     * @param spec     config spec implementation
     * @param fileName optional file name
     */
    public void registerConfig(ModConfig.Type type, IConfigSpec<?> spec,
            String fileName) {
        if (!(spec instanceof ForgeConfigSpec forgeSpec)) {
            throw new IllegalArgumentException(
                    "unsupported Forge config spec implementation: "
                            + (spec == null ? "null" : spec.getClass().getName()));
        }
        container.registerConfig(type, forgeSpec, fileName);
    }
}