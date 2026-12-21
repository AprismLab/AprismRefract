package com.aprism.refract.forge;

import com.aprism.api.ExtensionContext;
import com.aprism.api.IAprismExtension;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.loading.FMLEnvironment;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge-Support Aprism Extension entrypoint (loader-support, loader key
 * {@code Fo}). Registers the {@code forge-mods/} folder so that Aprism scans
 * it for Forge-convention mods, and registers the Forge entrypoint handler
 * that owns Forge-convention dispatch.
 *
 * <p>v26.10-Alpha.2: initializes the side-aware Forge environment shims,
 * installs {@link ForgeCoverageBridge} with the live host parity services
 * (commands, typed item/block/entity registries, payload networking,
 * resource reload) and wires the enhanced {@link ForgeEventBus} (priority,
 * cancellation, unregister).
 *
 * <p>Per FACT.md 9.14 the loader key {@code Fo} is reserved for Forge.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeSupportExtension implements IAprismExtension {

    /** The Forge loader key (reserved per Aprism FACT.md 9.14). */
    public static final String FORGE_KEY = "Fo";

    /** The mod folder handled by Forge loader support. */
    public static final String FORGE_MODS_FOLDER = "forge-mods";

    @Override
    public void onInitialize(ExtensionContext context) {
        String side = System.getProperty("aprism.side", "client");
        boolean server = "server".equalsIgnoreCase(side);
        FMLEnvironment.init(server ? Dist.DEDICATED_SERVER : Dist.CLIENT,
                server ? LogicalSide.SERVER : LogicalSide.CLIENT);

        // MinecraftForge.EVENT_BUS is the global game-level event bus.
        MinecraftForge.setEventBus(new ForgeEventBus());

        // Capture live parity services before any mod constructor runs.
        ForgeCoverageBridge.install(context);

        //GitHub@AprismLab | AprismLab@StarsailsClover
        context.registerLoaderSupport(FORGE_KEY, FORGE_MODS_FOLDER);
        // Own the Forge entrypoint dispatch: the core delegates to this
        // handler for every mod discovered under loader key "Fo".
        context.registerEntrypointHandler(FORGE_KEY, new ForgeEntrypointHandler());
        context.getLogger().info("Forge-Support registered: scanning "
                + FORGE_MODS_FOLDER + "/ for Forge mods (loader key "
                + FORGE_KEY + "), side=" + side
                + ", live coverage services captured");
    }

    @Override
    public void onShutdown(ExtensionContext context) {
        ForgeCoverageBridge.reset();
    }
}