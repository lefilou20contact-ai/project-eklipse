package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Blocs de la Galerie Éclipse et de sa Réserve : blanc froid, bleu nuit, or éteint. */
public final class ModBlocks {
	public static final Block GALLERY_WALL = register("gallery_wall",
			new Block(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GRAY)
					.strength(2.0f, 6.0f)
					.sound(SoundType.STONE)));
	public static final Block COLD_FLOOR = register("cold_floor",
			new Block(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_BLUE)
					.strength(0.8f)
					.sound(SoundType.STONE)));
	public static final Block CEILING_PANEL = register("ceiling_panel",
			new Block(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GRAY)
					.strength(0.6f)
					.sound(SoundType.STONE)));
	public static final Block ECLIPSE_LAMP = register("eclipse_lamp",
			new EclipseLampBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GRAY)
					.strength(0.4f)
					.lightLevel(state -> state.getValue(EclipseLampBlock.LIT) ? 15 : 1)
					.sound(SoundType.GLASS)));
	public static final Block AISLE_SHELF = register("aisle_shelf",
			new AisleShelfBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLUE)
					.strength(1.5f)
					.sound(SoundType.METAL)));
	public static final Block ARTICLE = register("article",
			new ArticleBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_YELLOW)
					.strength(0.5f)
					.sound(SoundType.WOOL)));
	public static final Block RESERVE_DOOR = register("reserve_door",
			new ReserveDoorBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.strength(-1.0f, 3600000.0f)
					.noLootTable()
					.sound(SoundType.METAL)));
	public static final Block CHECKOUT_COUNTER = register("checkout_counter",
			new CheckoutCounterBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_GRAY)
					.strength(1.5f)
					.sound(SoundType.METAL)));
	public static final Block SERVICE_BELL = register("service_bell",
			new ServiceBellBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_YELLOW)
					.strength(0.3f)
					.sound(SoundType.METAL)));
	public static final Block EXIT_CHECKOUT = register("exit_checkout",
			new ExitCheckoutBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.strength(-1.0f, 3600000.0f)
					.noLootTable()
					.sound(SoundType.METAL)));

	private ModBlocks() {
	}

	private static Block register(String name, Block block) {
		Registry.register(BuiltInRegistries.BLOCK, ProjectEklipse.id(name), block);
		Registry.register(BuiltInRegistries.ITEM, ProjectEklipse.id(name),
				new BlockItem(block, new Item.Properties()));
		return block;
	}

	public static void register() {
		ProjectEklipse.LOGGER.debug("Blocs PROJECT: EKLIPSE enregistrés");
	}
}
