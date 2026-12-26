package tnt.craft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.EnumMap;
import java.util.Map;

public class TNTCraft implements ModInitializer {
	public static final String MOD_ID = "tnt-craft";
	public static final Map<TntType, Block> BLOCKS = new EnumMap<>(TntType.class);

	@Override
	public void onInitialize() {
		for (TntType type : TntType.values()) {
			register(type);
		}

		CreativeModeTab tab = FabricItemGroup.builder()
				.icon(() -> new ItemStack(BLOCKS.get(TntType.NUKE)))
				.title(Component.translatable("itemGroup.tnt-craft"))
				.displayItems((params, output) -> BLOCKS.values().forEach(output::accept))
				.build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("tnt_craft"), tab);

		ServerTickEvents.END_SERVER_TICK.register(server -> Crater.tickAll());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Crater.clear());
	}

	private static void register(TntType type) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(type.id));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey,
				new CustomTntBlock(type, BlockBehaviour.Properties.of()
						.instabreak()
						.sound(SoundType.GRASS)
						.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(type.id));
		Registry.register(BuiltInRegistries.ITEM, itemKey,
				new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));

		BLOCKS.put(type, block);
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
