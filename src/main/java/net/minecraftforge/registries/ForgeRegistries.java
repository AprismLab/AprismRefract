package net.minecraftforge.registries;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge registry constants shim (v26.10-Alpha.2). Raw-typed so Source
 * compatibility works without depending on Minecraft's {@code Item}/{@code Block}
 * classes, which are absent from the pre-26.1 obfuscated runtime under their
 * official names.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeRegistries {

    public static final IForgeRegistry ITEMS = new RegistryHandle("item");
    public static final IForgeRegistry BLOCKS = new RegistryHandle("block");
    public static final IForgeRegistry ENTITY_TYPES = new RegistryHandle("entity");

    private ForgeRegistries() {
    }

    static IForgeRegistry<?> forKind(String kind) {
        return switch (kind == null ? "" : kind) {
            case "item" -> ITEMS;
            case "block" -> BLOCKS;
            case "entity" -> ENTITY_TYPES;
            default -> null;
        };
    }

    private static final class RegistryHandle implements IForgeRegistry<Object> {
        private final String kind;

        RegistryHandle(String kind) {
            this.kind = kind;
        }

        @Override
        public String getRegistryKind() {
            return kind;
        }

        @Override
        public String getRegistryName() {
            return "forge:" + kind;
        }
    }
}