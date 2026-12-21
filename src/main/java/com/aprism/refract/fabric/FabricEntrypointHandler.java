package com.aprism.refract.fabric;

import java.util.List;
import java.util.logging.Logger;

import com.aprism.api.AprismContext;
import com.aprism.api.AprismEventBus;
import com.aprism.api.AprismPhase;
import com.aprism.api.AprismRegistry;
import com.aprism.api.IAprismMod;
import com.aprism.api.imc.InterModComms;
import com.aprism.loader.AprismContextImpl;
import com.aprism.loader.LoadedModContainer;
import com.aprism.loader.loaderext.LoaderEntrypointHandler;
import net.fabricmc.api.EnvType;

/**
 * The Fabric entrypoint-dispatch handler. Registered against loader key
 * {@code Fa} via {@code ExtensionContext.registerEntrypointHandler}, it fully
 * owns Fabric (and Quilt's Fabric-compatibility) entrypoint dispatch — the
 * Aprism core no longer needs any Fabric-specific translation code.
 *
 * <p>Extracted from the Aprism core in v26.0-Alpha.2 per the loader-support
 * extraction architecture: the core ships only the
 * {@link LoaderEntrypointHandler} seam and the Aprism-native fallback; this
 * handler supplies the Fabric-specific behaviour, and the Fabric API shims
 * ({@code net.fabricmc.api.*}) are bundled in the same extension jar.
 *
 * <p>Behaviour contract (mirrors the former core built-in dispatch):
 * <ol>
 *   <li>Read the {@code entrypoints} list for the phase's key from the mod
 *       manifest (Fabric's {@code fabric.mod.json} is projected to an Aprism
 *       manifest; the Quilt-native {@code init} key is projected to
 *       {@code main}).</li>
 *   <li>Instantiate each entrypoint class through this handler's classloader —
 *       the shared {@code AprismClassLoader} that also contains the mod jars,
 *       so mod classes resolve.</li>
 *   <li>If the instance implements {@link IAprismMod}, dispatch the
 *       Aprism-native lifecycle method for the phase.</li>
 *   <li>Otherwise invoke the Fabric-convention entrypoint
 *       ({@code onInitialize} / {@code onInitializeClient} /
 *       {@code onInitializeServer}) reflectively.</li>
 *   <li>Retain the first instantiated instance on the container (FACT.md 9.2
 *       reference-identity invariant).</li>
 * </ol>
 *
 * <p>A mod throwing during its own entrypoint is isolated: its remaining
 * entrypoints are skipped and the lifecycle of the other mods continues.
 *
 * @author BlockConnect@StarsailsClover
 */
public final class FabricEntrypointHandler implements LoaderEntrypointHandler {

    /** The Fabric loader key reserved in Aprism FACT.md 9.14. */
    public static final String FABRIC_KEY = "Fa";

    /** The Quilt loader key; Quilt mods are dispatched through the Fabric
     *  compatibility convention, so this handler serves both keys. */
    public static final String QUILT_KEY = "Q";

    private static final Logger LOG = Logger.getLogger(FabricEntrypointHandler.class.getName());

    /** Shared event bus handed in at registration (may be {@code null}). */
    private final AprismEventBus eventBus;
    /** Shared registry handed in at registration (may be {@code null}). */
    private final AprismRegistry registry;
    /** Shared inter-mod comms surface (may be {@code null}). */
    private final InterModComms interModComms;

    /**
     * @param eventBus     the shared Aprism event bus (or {@code null})
     * @param registry     the shared Aprism registry (or {@code null})
     * @param interModComms the shared inter-mod comms surface (or {@code null})
     */
    public FabricEntrypointHandler(AprismEventBus eventBus, AprismRegistry registry,
                                   InterModComms interModComms) {
        this.eventBus = eventBus;
        this.registry = registry;
        this.interModComms = interModComms;
    }

    //GitHub@NDBlockConnect | BlockConnect@StarsailsClover

    @Override
    public String loaderKey() {
        return FABRIC_KEY;
    }

    /**
     * Fully owns Fabric/Quilt dispatch: the Aprism-native
     * {@code IAprismMod} fallback must NOT run afterwards, exactly like the
     * former core built-in path (which returned after dispatching).
     */
    @Override
    public boolean isExclusive() {
        return true;
    }

    //GitHub@NDBlockConnect | BlockConnect@StarsailsClover

    // GitHub@NDBlockConnect | BlockConnect@StarsailsClover
    @Override
    public void invoke(LoadedModContainer container, AprismPhase phase) {
        // Register the mod with the FabricLoader shim (v26.7-Alpha.3) so
        // FabricLoader.getInstance().isModLoaded(id) answers for genuine mods.
        FabricBridge.registerMod(container.getId());
        // Fabric environment filtering: client-only entrypoints never run on
        // a dedicated server (and vice versa), and a mod declaring a single
        // side environment is skipped on the other side.
        EnvType env = FabricBridge.environment();
        if (phase == AprismPhase.CLIENT && env != EnvType.CLIENT) {
            return;
        }
        if (phase == AprismPhase.SERVER && env != EnvType.SERVER) {
            return;
        }
        String declaredEnv = container.getManifest().environment();
        if ("client".equalsIgnoreCase(declaredEnv) && env == EnvType.SERVER) {
            return;
        }
        if ("server".equalsIgnoreCase(declaredEnv) && env == EnvType.CLIENT) {
            return;
        }
        List<String> entrypoints = entrypointsFor(container, phase);
        if (entrypoints.isEmpty()) {
            return;
        }
        // The handler is loaded by the AprismClassLoader from the .aep's embedded
        // jar, so its classloader IS the shared class space that also contains
        // the mod jars — mod entrypoint classes resolve here.
        ClassLoader loader = getClass().getClassLoader();
        // TCCL discipline (v26.8-Alpha.3, ported from the neoforge branch):
        // mod code must see the shared AprismClassLoader as the thread context
        // classloader while it runs — ServiceLoader.load() resolves against
        // the TCCL, so without this every mod-side META-INF/services lookup
        // (common in Fabric libraries) resolves against the wrong space.
        Thread current = Thread.currentThread();
        ClassLoader previousTccl = current.getContextClassLoader();
        current.setContextClassLoader(loader);
        try {
            dispatchEntrypoints(container, phase, entrypoints, loader);
        } finally {
            current.setContextClassLoader(previousTccl);
        }
    }

    /**
     * Phase dispatch proper. Runs under the mod-space TCCL.
     */
    private void dispatchEntrypoints(LoadedModContainer container, AprismPhase phase,
            List<String> entrypoints, ClassLoader loader) {
        for (String className : entrypoints) {
            try {
                Class<?> clazz = Class.forName(className, true, loader);
                Object instance = clazz.getDeclaredConstructor().newInstance();
                if (instance instanceof IAprismMod mod) {
                    // Aprism-native mod living under fabric-mods/: full lifecycle
                    invokePhaseMethod(mod, container, phase);
                } else {
                    // Fabric-convention entrypoint
                    FabricEntrypointBridge.invoke(instance, phase);
                }
                if (container.getInstance() == null) {
                    container.setInstance(instance);
                }
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException("Failed to invoke entrypoint " + className
                        + " for mod " + container.getId() + " in phase " + phase, e);
            } catch (RuntimeException e) {
                // A mod throwing during its own entrypoint is isolated so it
                // cannot abort the lifecycle of the remaining mods.
                LOG.warning("Mod " + container.getId() + " threw in phase " + phase
                        + "; skipping its remaining entrypoints: " + e);
                break;
            }
        }
    }

    //GitHub@NDBlockConnect | BlockConnect@StarsailsClover

    /**
     * Resolves the entrypoint class names declared for the phase's key.
     *
     * @param container the mod container
     * @param phase     the lifecycle phase
     * @return the declared entrypoint class names (may be empty)
     */
    private static List<String> entrypointsFor(LoadedModContainer container, AprismPhase phase) {
        String key = entrypointKeyFor(phase);
        if (key == null) {
            return List.of();
        }
        var entrypoints = container.getManifest().entrypoints();
        if (entrypoints == null) {
            return List.of();
        }
        return entrypoints.getOrDefault(key, List.of());
    }

    /**
     * Maps a lifecycle phase to the Fabric entrypoint key. Fabric only has
     * one initialization point per side: INIT owns {@code main}, CLIENT owns
     * {@code client}, SERVER owns {@code server}. Aprism's extra phases
     * (PREINIT/SETUP/COMPLETE) have no Fabric counterpart and must not even
     * instantiate entrypoint classes (a live 26.2 run caught spurious
     * constructor calls).
     *
     * @param phase the lifecycle phase
     * @return the entrypoint key, or {@code null} when Fabric has no dispatch
     */
    private static String entrypointKeyFor(AprismPhase phase) {
        return switch (phase) {
            case INIT -> "main";
            case CLIENT -> "client";
            case SERVER -> "server";
            case PREINIT, SETUP, COMPLETE -> null;
        };
    }

    //GitHub@NDBlockConnect | BlockConnect@StarsailsClover

    /**
     * Dispatches the Aprism-native lifecycle method for a mod that implements
     * {@link IAprismMod}.
     *
     * @param mod       the mod instance
     * @param container the mod container
     * @param phase     the lifecycle phase
     */
    private void invokePhaseMethod(IAprismMod mod, LoadedModContainer container, AprismPhase phase) {
        AprismContext context = new AprismContextImpl(container, eventBus, registry, interModComms);
        switch (phase) {
            case PREINIT -> mod.onPreInitialize(context);
            case INIT -> mod.onInitialize(context);
            case SETUP -> mod.onSetup(context);
            case COMPLETE -> mod.onComplete(context);
            case CLIENT, SERVER -> mod.onInitialize(context);
        }
    }
}
