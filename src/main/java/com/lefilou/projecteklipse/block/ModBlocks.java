package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.ProjectEklipse;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Blocs de la Galerie Éclipse et de sa Réserve : blanc froid, bleu nuit, or éteint. */
public final class ModBlocks {
	public static final Block GALLERY_WALL = register("gallery_wall", Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GRAY)
					.strength(2.0f, 6.0f)
					.sound(SoundType.STONE));
	public static final Block COLD_FLOOR = register("cold_floor", Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_BLUE)
					.strength(0.8f)
					.sound(SoundType.STONE));
	public static final Block CEILING_PANEL = register("ceiling_panel", Block::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GRAY)
					.strength(0.6f)
					.sound(SoundType.STONE));
	public static final Block ECLIPSE_LAMP = register("eclipse_lamp", EclipseLampBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_LIGHT_GRAY)
					.strength(0.4f)
					.lightLevel(state -> state.getValue(EclipseLampBlock.LIT) ? 15 : 1)
					.sound(SoundType.GLASS));
	public static final Block AISLE_SHELF = register("aisle_shelf", AisleShelfBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLUE)
					.strength(1.5f)
					.sound(SoundType.METAL));
	public static final Block ARTICLE = register("article", ArticleBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_YELLOW)
					.strength(0.5f)
					.sound(SoundType.WOOL));
	public static final Block RESERVE_DOOR = register("reserve_door", ReserveDoorBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.strength(-1.0f, 3600000.0f)
					.noLootTable()
					.sound(SoundType.METAL));
	public static final Block CHECKOUT_COUNTER = register("checkout_counter", CheckoutCounterBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_GRAY)
					.strength(1.5f)
					.sound(SoundType.METAL));
	public static final Block SERVICE_BELL = register("service_bell", ServiceBellBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_YELLOW)
					.strength(0.3f)
					.sound(SoundType.METAL));
	public static final Block EXIT_CHECKOUT = register("exit_checkout", ExitCheckoutBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.COLOR_BLACK)
					.strength(-1.0f, 3600000.0f)
					.noLootTable()
					.sound(SoundType.METAL));

	private ModBlocks() {
	}

	private static Block register(String name,
			Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		// Depuis Minecraft 1.21.2, les Properties doivent porter l'id du
		// bloc AVANT sa construction, sinon le constructeur de Block
		// plante au chargement : « Block id not set » dans
		// BlockBehaviour.Properties.effectiveDrops() (crash du
		// 23 décembre 2026, v0.6.0). Même règle pour l'item du bloc,
		// qui doit en plus utiliser la clé de traduction block.*.
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK,
				ProjectEklipse.id(name));
		Block block = factory.apply(properties.setId(blockKey));
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM,
				ProjectEklipse.id(name));
		Registry.register(BuiltInRegistries.ITEM, itemKey,
				new BlockItem(block, new Item.Properties()
						.setId(itemKey)
						.useBlockDescriptionPrefix()));
		return block;
	}

	public static void register() {
		ProjectEklipse.LOGGER.debug("Blocs PROJECT: EKLIPSE enregistrés");
	}
}
