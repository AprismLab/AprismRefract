package officialforge;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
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
 * Official Forge 1.21.4 binary probe for v26.10-Alpha.6. This source is
 * compiled ONLY against official Forge 54.1.6 jars plus the real Minecraft
 * 1.21.4 srg jar for named-type resolution; the srg jar is NOT on the live
 * runtime classpath. It exercises official FML lifecycle/event-bus surfaces
 * and constructs real named {@code Item}/{@code Block} instances through
 * official {@code DeferredRegister}, {@code ResourceKey}, {@code ResourceLocation}
 * and {@code Registries} bytecode references. The {@code block.properties()}
 * call exercises inherited member resolution (owner {@code Block}, method
 * declared on {@code BlockBehaviour}).
 */
@Mod("officialforge")
public class OfficialForgeMod {
    private static final AtomicInteger setups = new AtomicInteger();
    private static final AtomicBoolean ifPresentSeen = new AtomicBoolean();

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(
            ForgeRegistries.ITEMS, "officialforge");
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(
            ForgeRegistries.BLOCKS, "officialforge");

    private static final RegistryObject<Item> PROBE_ITEM = ITEMS.register("probe_item", () -> {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("officialforge", "probe_item"));
        Item item = new Item(new Item.Properties().stacksTo(16).setId(key));
        System.out.println("[officialforge] named item constructed class="
                + item.getClass().getName()
                + " maxStack=" + item.getDefaultMaxStackSize());
        return item;
    });

    private static final RegistryObject<Block> PROBE_BLOCK = BLOCKS.register("probe_block", () -> {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("officialforge", "probe_block"));
        Block block = new Block(BlockBehaviour.Properties.of()
                .strength(2.25F, 7.5F).setId(key));
        System.out.println("[officialforge] named block constructed class="
                + block.getClass().getName()
                + " inheritedProperties=" + block.properties()
                + " explosionResistance=" + block.getExplosionResistance());
        return block;
    });

    // Alpha.8 MC-typed descriptor probe: DeferredRegister.create(ResourceKey,
    // String), RegistryObject.getId()/getKey() and direct RegisterEvent calls.
    private static final DeferredRegister<Item> KEY_ITEMS = DeferredRegister.create(
            Registries.ITEM, "officialforge");
    private static final RegistryObject<Item> KEY_ITEM = KEY_ITEMS.register("key_item", () -> {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("officialforge", "key_item"));
        return new Item(new Item.Properties().stacksTo(8).setId(key));
    });

    private final IEventBus modBus;

    public static final class ProbeEvent extends Event {
        public String note = "unset";
    }

    public OfficialForgeMod(FMLJavaModLoadingContext context) {
        this.modBus = context.getModEventBus();
        System.out.println("[officialforge] ctor param=FMLJavaModLoadingContext bus=" + modBus);
        System.out.println("[officialforge] content queued entries=" + ITEMS.getEntries().size()
                + " itemPresent=" + PROBE_ITEM.isPresent()
                + " itemOrElseNull=" + (PROBE_ITEM.orElse(null) == null)
                + " itemOrElseGetNull=" + (PROBE_ITEM.orElseGet(() -> null) == null)
                + " getThrewBeforeRegister=" + getterThrew());
        this.modBus.addListener(this::onRegister);
        ITEMS.register(this.modBus);
        BLOCKS.register(this.modBus);
        KEY_ITEMS.register(this.modBus);
        this.modBus.addListener(this::onSetupDefault);
        this.modBus.addListener(EventPriority.HIGH, this::onSetupHigh);
        this.modBus.addListener(EventPriority.LOW, true, this::onSetupLow);
        this.modBus.register(this);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, ProbeEvent.class, e -> {
            e.note = "global-consumer";
            System.out.println("[officialforge] global ProbeEvent listener note=" + e.note);
        });
        MinecraftForge.EVENT_BUS.post(new ProbeEvent());
        System.out.println("[officialforge] post-custom-event done");
    }

    private static boolean getterThrew() {
        try {
            PROBE_ITEM.get();
            return false;
        } catch (NullPointerException expected) {
            return true;
        }
    }

    private void onRegister(RegisterEvent event) {
        Object forge = event.getForgeRegistry();
        var vanilla = event.getVanillaRegistry();
        System.out.println("[officialforge] registerEvent key="
                + event.getRegistryKey().location()
                + " forgePresent=" + (forge != null)
                + " forgeIsItems=" + (forge == ForgeRegistries.ITEMS)
                + " forgeIsBlocks=" + (forge == ForgeRegistries.BLOCKS)
                + " forgeIsEntities=" + (forge == ForgeRegistries.ENTITY_TYPES)
                + " vanillaPresent=" + (vanilla != null)
                + " vanillaClass=" + (vanilla == null ? "null"
                        : vanilla.getClass().getName()));
        System.out.println("[officialforge] content RegisterEvent preFlush itemPresent="
                + PROBE_ITEM.isPresent()
                + " itemAbsent=" + (PROBE_ITEM.orElse(null) == null)
                + " entries=" + ITEMS.getEntries().size());
        event.register(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("officialforge", "direct_item"),
                () -> new Item(new Item.Properties().stacksTo(4).setId(
                        ResourceKey.create(Registries.ITEM, ResourceLocation
                                .fromNamespaceAndPath("officialforge", "direct_item")))));
        event.register(Registries.ITEM, helper -> helper.register("helper_item",
                new Item(new Item.Properties().stacksTo(2).setId(
                        ResourceKey.create(Registries.ITEM, ResourceLocation
                                .fromNamespaceAndPath("officialforge", "helper_item"))))));
    }

    @SubscribeEvent
    public void onSubscribe(FMLCommonSetupEvent event) {
        setups.incrementAndGet();
        System.out.println("[officialforge] @SubscribeEvent FMLCommonSetupEvent count=" + setups.get()
                + " phase=" + event.getPhase());
    }

    private void onSetupDefault(FMLCommonSetupEvent event) {
        PROBE_ITEM.ifPresent(value -> ifPresentSeen.set(value instanceof Item));
        Item item = PROBE_ITEM.get();
        Block block = PROBE_BLOCK.get();
        System.out.println("[officialforge] addListener(Consumer) setup phase=" + event.getPhase());
        System.out.println("[officialforge] content postFlush itemPresent=" + PROBE_ITEM.isPresent()
                + " itemClass=" + item.getClass().getName()
                + " itemMaxStack=" + item.getDefaultMaxStackSize()
                + " blockPresent=" + PROBE_BLOCK.isPresent()
                + " blockClass=" + block.getClass().getName()
                + " inheritedProperties=" + block.properties()
                + " blockExplosionResistance=" + block.getExplosionResistance()
                + " keyItemPresent=" + KEY_ITEM.isPresent()
                + " keyItemId=" + KEY_ITEM.getId()
                + " keyItemKey=" + KEY_ITEM.getKey()
                + " keyItemMaxStack=" + KEY_ITEM.get().getDefaultMaxStackSize()
                + " keyEquals=" + KEY_ITEM.getKey().equals(ResourceKey.create(
                        Registries.ITEM, KEY_ITEM.getId()))
                + " entries=" + ITEMS.getEntries().size()
                + " streamCount=" + PROBE_ITEM.stream().count()
                + " ifPresent=" + ifPresentSeen.get()
                + " filterMatch=" + PROBE_ITEM.filter(value -> value == item).isPresent()
                + " filterMiss=" + PROBE_ITEM.filter(value -> false).isPresent()
                + " mappedMaxStack=" + PROBE_ITEM.map(value -> value.getDefaultMaxStackSize()).orElse(-1)
                + " flatMapped=" + PROBE_ITEM.flatMap(
                        value -> java.util.Optional.of(value.getDefaultMaxStackSize() * 4)).orElse(-1)
                + " lazyMapped=" + PROBE_ITEM.lazyMap(
                        value -> value.getDefaultMaxStackSize() + 1).get()
                + " equalsEntry=" + PROBE_ITEM.equals(ITEMS.getEntries().iterator().next()));
        CompletableFuture<Void> cf = event.enqueueWork(() -> System.out.println(
                "[officialforge] enqueueWork ran on " + Thread.currentThread().getName()));
        System.out.println("[officialforge] enqueueWork futureDone=" + cf.isDone());
    }

    private void onSetupHigh(FMLCommonSetupEvent event) {
        System.out.println("[officialforge] HIGH listener setup phase=" + event.getPhase());
    }

    private void onSetupLow(FMLCommonSetupEvent event) {
        System.out.println("[officialforge] LOW receiveCanceled listener setup phase=" + event.getPhase());
    }

    @Mod.EventBusSubscriber(modid = "officialforge", bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusSubscribers {
        @SubscribeEvent
        public static void onSetup(FMLCommonSetupEvent event) {
            System.out.println("[officialforge] subscriber MOD setup phase=" + event.getPhase());
        }
    }

    @Mod.EventBusSubscriber(modid = "officialforge", bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeBusSubscribers {
        @SubscribeEvent
        public static void onCommands(RegisterCommandsEvent event) {
            System.out.println("[officialforge] subscriber FORGE commands");
        }
    }
}