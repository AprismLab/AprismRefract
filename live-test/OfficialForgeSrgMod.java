package officialforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Official Forge 1.20.1 (Forge 47.4.32) named-class + SRG-member probe for
 * v26.10-Alpha.6. Compiled against the official Forge jars plus the real
 * Minecraft 1.20.1 srg jar; source calls SRG method names (for example
 * {@code m_41487_}), matching the distributed Forge 1.20.1 binary surface.
 * The inherited {@code Block.m_60589_()} call (declared on BlockBehaviour)
 * exercises SRG inheritance resolution through a subclass owner.
 */
@Mod("officialforge")
public class OfficialForgeSrgMod {

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(
            ForgeRegistries.ITEMS, "officialforge");
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(
            ForgeRegistries.BLOCKS, "officialforge");

    private static final RegistryObject<Item> PROBE_ITEM = ITEMS.register("probe_item", () -> {
        Item item = new Item(new Item.Properties().m_41487_(16));
        System.out.println("[officialforge-srg] item constructed class="
                + item.getClass().getName() + " maxStack=" + item.m_41459_());
        return item;
    });

    private static final RegistryObject<Block> PROBE_BLOCK = BLOCKS.register("probe_block", () -> {
        Block block = new Block(BlockBehaviour.Properties.m_284310_()
                .m_60913_(2.25F, 7.5F));
        System.out.println("[officialforge-srg] block constructed class="
                + block.getClass().getName()
                + " descriptionId=" + block.m_7705_()
                + " lootTable=" + block.m_60589_()
                + " explosionResistance=" + block.m_7325_());
        return block;
    });

    // Alpha.8 MC-typed descriptor probe compiled against the real 1.20.1 srg jar.
    private static final DeferredRegister<Item> KEY_ITEMS = DeferredRegister.create(
            Registries.f_256913_, "officialforge");
    private static final RegistryObject<Item> KEY_ITEM = KEY_ITEMS.register("key_item",
            () -> new Item(new Item.Properties().m_41487_(8)));

    public OfficialForgeSrgMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        System.out.println("[officialforge-srg] ctor bus=" + bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        KEY_ITEMS.register(bus);
        bus.addListener(this::onRegister);
        bus.addListener(this::onSetup);
    }

    private void onRegister(RegisterEvent event) {
        Object forge = event.getForgeRegistry();
        var vanilla = event.getVanillaRegistry();
        System.out.println("[officialforge-srg] registerEvent key="
                + event.getRegistryKey().m_135782_()
                + " forgePresent=" + (forge != null)
                + " forgeIsItems=" + (forge == ForgeRegistries.ITEMS)
                + " forgeIsBlocks=" + (forge == ForgeRegistries.BLOCKS)
                + " forgeIsEntities=" + (forge == ForgeRegistries.ENTITY_TYPES)
                + " vanillaPresent=" + (vanilla != null)
                + " vanillaClass=" + (vanilla == null ? "null"
                        : vanilla.getClass().getName()));
        event.register(Registries.f_256913_,
                new ResourceLocation("officialforge", "direct_srg_item"),
                () -> new Item(new Item.Properties()));
        event.register(Registries.f_256913_, helper -> helper.register("helper_srg_item",
                new Item(new Item.Properties())));
    }

    private void onSetup(FMLCommonSetupEvent event) {
        Item item = PROBE_ITEM.get();
        Block block = PROBE_BLOCK.get();
        System.out.println("[officialforge-srg] postFlush itemPresent="
                + PROBE_ITEM.isPresent()
                + " itemClass=" + item.getClass().getName()
                + " itemMaxStack=" + item.m_41459_()
                + " blockPresent=" + PROBE_BLOCK.isPresent()
                + " blockClass=" + block.getClass().getName()
                + " blockDescriptionId=" + block.m_7705_()
                + " inheritedLootTable=" + block.m_60589_()
                + " blockExplosionResistance=" + block.m_7325_()
                + " keyItemPresent=" + KEY_ITEM.isPresent()
                + " keyItemId=" + KEY_ITEM.getId()
                + " keyItemKey=" + KEY_ITEM.getKey()
                + " keyItemMaxStack=" + KEY_ITEM.get().m_41459_());
    }

    @Mod.EventBusSubscriber(modid = "officialforge", bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusSubscribers {
        @SubscribeEvent
        public static void onSetup(FMLCommonSetupEvent event) {
            System.out.println("[officialforge-srg] subscriber MOD setup phase=" + event.getPhase());
        }
    }

    @Mod.EventBusSubscriber(modid = "officialforge", bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeBusSubscribers {
        @SubscribeEvent
        public static void onCommands(RegisterCommandsEvent event) {
            System.out.println("[officialforge-srg] subscriber FORGE commands");
        }
    }
}