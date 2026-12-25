package com.zeropoint;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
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
    public static final RegistryObject<Block> VOID_CRYSTAL = block("void_crystal", 14);
    public static final RegistryObject<Item> COMPASS = ITEMS.register("magic_compass",
            () -> new CompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    private static RegistryObject<Block> block(String name, int light) {
        RegistryObject<Block> b = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .strength(3f, 6f).lightLevel(s -> light).sound(SoundType.AMETHYST)));
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    public static final RegistryObject<Item> EMBER = item("ember_shard", Rarity.RARE);
    public static final RegistryObject<Item> TIDE = item("rift_shard", Rarity.RARE);
    public static final RegistryObject<Item> VERDANT = item("genesis_shard", Rarity.RARE);
    public static final RegistryObject<Item> ZERO = item("zero_point_shard", Rarity.EPIC);
    public static final RegistryObject<Item> BARE = item("bare_scepter", Rarity.UNCOMMON);
    public static final RegistryObject<Item> FORGED = item("forged_scepter", Rarity.RARE);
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
        Net.register();
    }
}
