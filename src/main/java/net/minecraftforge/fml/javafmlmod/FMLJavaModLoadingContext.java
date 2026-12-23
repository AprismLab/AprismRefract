package net.minecraftforge.fml.javafmlmod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Java FML loading-context shim (v26.10-Alpha.3). Forge 1.21.4 injects this
 * exact type into mod constructors, and legacy no-arg mods call
 * {@code FMLJavaModLoadingContext.get().getModEventBus()}. The bridge pushes
 * an instance bound to the mod-scoped bus for the constructor duration and
 * passes it to official {@code (FMLJavaModLoadingContext)} constructors.
 *
 * @author AprismLab@StarsailsClover
 */
public class FMLJavaModLoadingContext extends ModLoadingContext {

    public FMLJavaModLoadingContext(ModContainer container, IEventBus modEventBus) {
        super(container, modEventBus);
    }

    public static FMLJavaModLoadingContext get() {
        ModLoadingContext context = ModLoadingContext.get();
        if (context instanceof FMLJavaModLoadingContext javaContext) {
            return javaContext;
        }
        return new FMLJavaModLoadingContext(context.getActiveContainer(),
                context.getModEventBus());
    }

    @Override
    public IEventBus getModEventBus() {
        return super.getModEventBus();
    }
}