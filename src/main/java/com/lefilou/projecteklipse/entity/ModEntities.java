package com.lefilou.projecteklipse.entity;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final EntityType<ClientPenguin> CLIENT_PENGUIN = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ProjectEklipse.id("client_penguin"),
			EntityType.Builder.of(ClientPenguin::new, MobCategory.MONSTER)
					.sized(0.6f, 1.1f)
					.clientTrackingRange(10)
					.build(ResourceKey.create(Registries.ENTITY_TYPE,
							ProjectEklipse.id("client_penguin"))));

	private ModEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CLIENT_PENGUIN,
				ClientPenguin.createAttributes());
	}
}
