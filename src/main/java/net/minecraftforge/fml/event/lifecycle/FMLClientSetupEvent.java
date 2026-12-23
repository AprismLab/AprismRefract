package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: fired during the client setup phase.
 *
 * @author AprismLab@StarsailsClover
 */
public class FMLClientSetupEvent extends FMLLifecycleEvent {

    public FMLClientSetupEvent() {
        super(null, ModLoadingStage.SIDED_SETUP);
    }

    public FMLClientSetupEvent(ModContainer container, ModLoadingStage stage) {
        super(container, stage);
    }
}