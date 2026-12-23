package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: fired when all mods have completed their setup phases.
 *
 * @author AprismLab@StarsailsClover
 */
public class FMLLoadCompleteEvent extends FMLLifecycleEvent {

    public FMLLoadCompleteEvent() {
        super(null, ModLoadingStage.COMPLETE);
    }

    public FMLLoadCompleteEvent(ModContainer container, ModLoadingStage stage) {
        super(container, stage);
    }
}