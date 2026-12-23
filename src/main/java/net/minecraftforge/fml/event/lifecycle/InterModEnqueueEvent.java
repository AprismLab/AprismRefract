package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingStage;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: fired when mods enqueue inter-mod communication.
 *
 * @author AprismLab@StarsailsClover
 */
public class InterModEnqueueEvent extends FMLLifecycleEvent {

    public InterModEnqueueEvent() {
        super(null, ModLoadingStage.ENQUEUE_IMC);
    }

    public InterModEnqueueEvent(ModContainer container, ModLoadingStage stage) {
        super(container, stage);
    }
}