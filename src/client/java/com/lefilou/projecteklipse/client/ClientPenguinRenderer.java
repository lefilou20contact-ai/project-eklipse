package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.entity.ClientPenguin;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

/**
 * Rendu du pingouin-client : modèle 3D dédié (ClientPenguinModel,
 * v0.6.0) au lieu de l'ancienne silhouette de poulet texturée.
 */
public class ClientPenguinRenderer
		extends MobRenderer<ClientPenguin, ClientPenguinRenderState, ClientPenguinModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(
			ProjectEklipse.id("client_penguin"), "main");
	private static final Identifier TEXTURE =
			ProjectEklipse.id("textures/entity/client_penguin.png");

	public ClientPenguinRenderer(EntityRendererProvider.Context context) {
		super(context, new ClientPenguinModel(context.bakeLayer(LAYER)), 0.45f);
	}

	@Override
	public ClientPenguinRenderState createRenderState() {
		return new ClientPenguinRenderState();
	}

	@Override
	public Identifier getTextureLocation(ClientPenguinRenderState state) {
		return TEXTURE;
	}
}
