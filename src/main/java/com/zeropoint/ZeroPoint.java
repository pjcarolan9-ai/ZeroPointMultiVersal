package com.zeropoint;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(ZeroPoint.ID)
public class ZeroPoint {
    public static final String ID = "zeropoint";
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final RegistryObject<Block> RUNE = block("rune_stone", 9);
    public static final RegistryObject<Block> VOID_CRYSTAL = custom("void_crystal", () -> new Block(cluster()));
    public static final RegistryObject<Block> ARCANE_FORGE = custom("arcane_forge",
            () -> new ArcaneForgeBlock(stone().lightLevel(s -> 9).noOcclusion()));
    public static final RegistryObject<Block> EMBER_ALTAR = custom("ember_altar", () -> new AltarBlock(altar(), 0));
    public static final RegistryObject<Block> RIFT_ALTAR = custom("rift_altar", () -> new AltarBlock(altar(), 1));
    public static final RegistryObject<Block> GENESIS_ALTAR = custom("genesis_altar", () -> new AltarBlock(altar(), 2));
    public static final RegistryObject<Block> EMBER_CRYSTAL = custom("ember_crystal", () -> new Block(cluster()));
    public static final RegistryObject<Block> RIFT_CRYSTAL = custom("rift_crystal", () -> new Block(cluster()));
    public static final RegistryObject<Block> GENESIS_CRYSTAL = custom("genesis_crystal", () -> new Block(cluster()));
    public static final RegistryObject<Block> GENESIS_LIGHT = custom("genesis_light", () -> new TempBlock(
            BlockBehaviour.Properties.of().strength(0.2f).sound(SoundType.AMETHYST).lightLevel(x -> 15).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> ZERO_STONE = custom("zero_stone", () -> new Block(stone()));
    public static final RegistryObject<Block> ZERO_GRASS = custom("zero_grass", () -> new Block(
            BlockBehaviour.Properties.of().strength(0.7f).sound(SoundType.GRASS).lightLevel(x -> 3)));
    public static final RegistryObject<Block> STAR_LEAVES = custom("star_leaves", () -> new Block(
            BlockBehaviour.Properties.of().strength(0.3f).sound(SoundType.GRASS).lightLevel(x -> 8).noOcclusion()));
    public static final RegistryObject<Block> GLOW_REED = custom("glow_reed", () -> new ReedBlock(
            BlockBehaviour.Properties.of().noCollission().instabreak().sound(SoundType.GRASS).lightLevel(x -> 10)));
    public static final RegistryObject<Block> GLOW_CAP = custom("glow_cap", () -> new Block(
            BlockBehaviour.Properties.of().strength(0.4f).sound(SoundType.SHROOMLIGHT).lightLevel(x -> 13)));
    public static final RegistryObject<Block> GLOW_STEM = custom("glow_stem", () -> new Block(
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.STEM).lightLevel(x -> 6)));
    public static final RegistryObject<Block> MEMORY = custom("memory_stone", () -> new MemoryBlock(stone().lightLevel(x -> 10)));
    static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, ID);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ISLANDS =
            FEATURES.register("islands", () -> new IslandFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Item> EMBER_ESSENCE = item("ember_essence", Rarity.RARE);
    public static final RegistryObject<Item> RIFT_ESSENCE = item("rift_essence", Rarity.RARE);
    public static final RegistryObject<Item> GENESIS_ESSENCE = item("genesis_essence", Rarity.RARE);
    private static BlockBehaviour.Properties cluster() {
        return BlockBehaviour.Properties.of().strength(2f, 6f).sound(SoundType.AMETHYST).lightLevel(s -> 12).noOcclusion();
    }
    static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final RegistryObject<BlockEntityType<ForgeStationEntity>> FORGE_ENTITY = BLOCK_ENTITIES.register(
            "arcane_forge", () -> BlockEntityType.Builder.of(ForgeStationEntity::new, ARCANE_FORGE.get()).build(null));

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.STONE);
    }
    private static BlockBehaviour.Properties altar() {
        return stone().strength(-1f, 3600000f).lightLevel(s -> 11).noOcclusion();
    }
    private static RegistryObject<Block> custom(String name, java.util.function.Supplier<Block> supplier) {
        RegistryObject<Block> b = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    public static final RegistryObject<Item> COMPASS = ITEMS.register("magic_compass",
            () -> new CompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    private static RegistryObject<Block> block(String name, int light) {
        RegistryObject<Block> b = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .strength(3f, 6f).lightLevel(s -> light).sound(SoundType.AMETHYST)));
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    public static final RegistryObject<Item> EMBER = ITEMS.register("ember_shard",
            () -> new CrystalItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 0));
    public static final RegistryObject<Item> TIDE = ITEMS.register("rift_shard",
            () -> new CrystalItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 1));
    public static final RegistryObject<Item> VERDANT = ITEMS.register("genesis_shard",
            () -> new CrystalItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), 2));
    public static final RegistryObject<Item> ZERO = item("zero_point_shard", Rarity.EPIC);
    public static final RegistryObject<Item> BARE = item("bare_scepter", Rarity.UNCOMMON);
    public static final RegistryObject<Item> FORGED = ITEMS.register("forged_scepter",
            () -> new ScepterItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ULTIMATE = ITEMS.register("ultimate_scepter",
            () -> new UltimateScepter(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    private static RegistryObject<Item> item(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new LoreItem(new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.zeropoint"))
            .icon(() -> new ItemStack(ULTIMATE.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(e -> out.accept(e.get())))
            .build());

    public ZeroPoint() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        BLOCK_ENTITIES.register(bus);
        FEATURES.register(bus);
        Net.register();
    }
}
