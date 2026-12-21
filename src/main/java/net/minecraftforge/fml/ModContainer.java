package net.minecraftforge.fml;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge mod container shim (v26.10-Alpha.2). Exposes the mod id and the
 * modern Forge config-registration methods so constructors injected with
 * {@code (IEventBus, ModContainer)} work with the extension.
 *
 * @author AprismLab@StarsailsClover
 */
public class ModContainer {

    private final String modId;

    public ModContainer(String modId) {
        this.modId = modId == null ? "unknown" : modId;
    }

    public String getModId() {
        return modId;
    }

    public void registerConfig(ModConfig.Type type, ForgeConfigSpec spec) {
        registerConfig(type, spec, null);
    }

    public void registerConfig(ModConfig.Type type, ForgeConfigSpec spec, String fileName) {
        com.aprism.refract.forge.ForgeCoverageBridge.registerConfig(
                new ModConfig(modId, type, fileName, spec));
    }
}