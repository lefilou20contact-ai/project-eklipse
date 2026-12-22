package com.lefilou.projecteklipse.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Vrai modèle 3D du pingouin-client (v0.6.0), dessiné pour le mod :
 * corps ovale en costume de client, tête, bec, ailerons, pieds,
 * queue et cravate-éclipse dorée. 8 boîtes seulement : léger pour
 * un GPU intégré (Celeron N3350 / HD Graphics 500).
 *
 * Texture 64x64 (textures/entity/client_penguin.png), layout :
 * tête (0,0), corps (0,16), bec (32,0), aileron (32,8),
 * pied (40,24), queue (0,36), cravate (24,36).
 * Hauteur totale 18 px = 1,125 bloc, cohérente avec la hitbox 1,1.
 */
public class ClientPenguinModel extends EntityModel<ClientPenguinRenderState> {
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftFlipper;
	private final ModelPart rightFlipper;
	private final ModelPart leftFoot;
	private final ModelPart rightFoot;

	public ClientPenguinModel(ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = root.getChild("head");
		this.leftFlipper = root.getChild("left_flipper");
		this.rightFlipper = root.getChild("right_flipper");
		this.leftFoot = root.getChild("left_foot");
		this.rightFoot = root.getChild("right_foot");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 16)
						.addBox(-5.0f, 0.0f, -4.0f, 10, 10, 8),
				PartPose.offset(0.0f, 6.0f, 0.0f));
		// Cravate-éclipse dorée, plaquée sur le ventre blanc.
		body.addOrReplaceChild("tie",
				CubeListBuilder.create().texOffs(24, 36)
						.addBox(-1.0f, 0.0f, -1.0f, 2, 4, 1),
				PartPose.offset(0.0f, 1.0f, -4.0f));
		// Queue courte, relevée vers l'arrière.
		body.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 36)
						.addBox(-3.0f, 0.0f, 0.0f, 6, 3, 3),
				PartPose.offsetAndRotation(0.0f, 7.0f, 4.0f, 0.5f, 0.0f, 0.0f));

		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0)
						.addBox(-4.0f, -6.0f, -4.0f, 8, 6, 8),
				PartPose.offset(0.0f, 6.0f, 0.0f));
		head.addOrReplaceChild("beak",
				CubeListBuilder.create().texOffs(32, 0)
						.addBox(-2.0f, -2.0f, -7.0f, 4, 2, 3),
				PartPose.ZERO);

		root.addOrReplaceChild("left_flipper",
				CubeListBuilder.create().texOffs(32, 8)
						.addBox(-2.0f, 0.0f, -2.0f, 2, 8, 4),
				PartPose.offset(-5.0f, 7.0f, 0.0f));
		root.addOrReplaceChild("right_flipper",
				CubeListBuilder.create().texOffs(32, 8).mirror()
						.addBox(0.0f, 0.0f, -2.0f, 2, 8, 4),
				PartPose.offset(5.0f, 7.0f, 0.0f));

		root.addOrReplaceChild("left_foot",
				CubeListBuilder.create().texOffs(40, 24)
						.addBox(-2.0f, 0.0f, -5.0f, 4, 2, 7),
				PartPose.offset(-3.0f, 16.0f, 0.0f));
		root.addOrReplaceChild("right_foot",
				CubeListBuilder.create().texOffs(40, 24).mirror()
						.addBox(-2.0f, 0.0f, -5.0f, 4, 2, 7),
				PartPose.offset(3.0f, 16.0f, 0.0f));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(ClientPenguinRenderState state) {
		super.setupAnim(state);
		float walk = state.walkAnimationPos;
		float speed = state.walkAnimationSpeed;
		// Dandinement de client : le corps tangue, les ailerons
		// balancent à contretemps, les pieds alternent. Au repos
		// (mannequin de vitrine), tout se fige : speed vaut 0.
		float swing = Mth.cos(walk * 0.9f) * speed;
		this.body.zRot = swing * 0.12f;
		this.body.y = 6.0f - Math.abs(Mth.sin(walk * 0.9f)) * speed * 0.6f;
		this.leftFlipper.xRot = swing * 0.7f;
		this.rightFlipper.xRot = -swing * 0.7f;
		this.leftFlipper.zRot = 0.12f + speed * 0.1f;
		this.rightFlipper.zRot = -0.12f - speed * 0.1f;
		this.leftFoot.xRot = Mth.cos(walk * 0.9f) * speed * 0.5f;
		this.rightFoot.xRot = -Mth.cos(walk * 0.9f) * speed * 0.5f;
		// La tête suit le regard du joueur... pardon, du client.
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
		// Respiration presque imperceptible quand il fait le mannequin.
		if (speed < 0.01f) {
			this.head.xRot += Mth.sin(state.ageInTicks * 0.05f) * 0.02f;
		}
	}
}
