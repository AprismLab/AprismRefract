package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: fired during the common setup phase. Mods use this event
 * to register common (side-agnostic) game content and defer work through
 * {@link ParallelDispatchEvent#enqueueWork(Runnable)}.
 *
 * @author AprismLab@StarsailsClover
 */
public class FMLCommonSetupEvent extends FMLLifecycleEvent {

    public FMLCommonSetupEvent() {
        super(null, ModLoadingStage.COMMON_SETUP);
    }

    public FMLCommonSetupEvent(ModContainer container, ModLoadingStage stage) {
        super(container, stage);
    }
}