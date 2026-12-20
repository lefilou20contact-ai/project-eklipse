package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.entity.ClientPenguin;
import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.resources.Identifier;

/**
 * Rendu du pingouin-client : silhouette d'oiseau, texture sombre
 * générée pour le mod (textures/entity/client_penguin.png).
 * Un modèle 3D dédié viendra en v2 ; la silhouette + la texture
 * suffisent à le reconnaître dans un allée froide. Malheureusement.
 */
public class ClientPenguinRenderer
		extends MobRenderer<ClientPenguin, ChickenRenderState, AdultChickenModel> {
	private static final Identifier TEXTURE =
			ProjectEklipse.id("textures/entity/client_penguin.png");

	public ClientPenguinRenderer(EntityRendererProvider.Context context) {
		super(context, new AdultChickenModel(context.bakeLayer(ModelLayers.CHICKEN)), 0.5f);
	}

	@Override
	public ChickenRenderState createRenderState() {
		return new ChickenRenderState();
	}

	@Override
	public Identifier getTextureLocation(ChickenRenderState state) {
		return TEXTURE;
	}
}
