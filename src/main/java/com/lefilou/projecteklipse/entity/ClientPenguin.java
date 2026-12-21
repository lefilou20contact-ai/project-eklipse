package com.lefilou.projecteklipse.entity;

import com.lefilou.projecteklipse.horror.HorrorDirector;
import com.lefilou.projecteklipse.item.ModItems;
import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.EclipseCycle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Le pingouin-client. Pas un monstre qui charge : un client.
 * - Phase Claire : mannequin immobile, il fait semblant d'être en vitrine.
 * - Phase Partielle : il suit à distance, mais se fige dès qu'on le regarde.
 * - Phase Totale : il avance même regardé, lentement, poliment.
 * S'il arrive à moins de 5 blocs sans être regardé, il hurle son
 * « appel caisse » : l'interphone annonce ton nom, l'éclipse avance
 * d'une phase, et tous tes écrans le savent. Aucun effet d'obscurité :
 * ici, la punition, c'est le temps qui accélère.
 */
public class ClientPenguin extends Monster {
	private int callCooldown;
	private boolean statue;

	public ClientPenguin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 25;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, 0.30)
				.add(Attributes.ATTACK_DAMAGE, 3.0)
				.add(Attributes.FOLLOW_RANGE, 64.0);
	}

	/** Mannequin de vitrine : immobile pour toujours (magasin, phase Claire). */
	public void setStatue(boolean statue) {
		this.statue = statue;
		setNoAi(statue);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() || statue) {
			return;
		}
		if (callCooldown > 0) {
			callCooldown--;
		}
		Player nearest = level().getNearestPlayer(this, 48.0);
		if (!(nearest instanceof ServerPlayer player)
				|| !(level() instanceof ServerLevel serverLevel)) {
			return;
		}
		double dist = distanceTo(player);
		boolean observed = isObservedBy(player);
		switch (EclipseCycle.phase()) {
			case CLAIRE -> getNavigation().stop();
			case PARTIELLE -> {
				if (observed) {
					getNavigation().stop();
					lookAt(player, 30.0f, 30.0f);
				} else if (dist > 9.0) {
					getNavigation().moveTo(player, 0.9);
				} else {
					getNavigation().stop();
				}
			}
			case TOTALE -> {
				if (dist > 2.5) {
					getNavigation().moveTo(player, observed ? 0.45 : 1.05);
				}
			}
		}
		if (dist < 5.0 && !observed && callCooldown <= 0
				&& EclipseCycle.phase() != EclipseCycle.Phase.CLAIRE) {
			callCooldown = 400;
			playSound(ModSounds.PENGUIN_CALL, 2.0f, 0.9f + random.nextFloat() * 0.2f);
			HorrorDirector.onClientCall(player, serverLevel, blockPosition());
			// Après l'appel, le client retourne sagement à son allée.
			Vec3 away = position().subtract(player.position()).normalize().scale(16.0);
			setPos(player.getX() + away.x, getY(), player.getZ() + away.z);
		}
	}

	/** Le joueur regarde-t-il ce pingouin ? (produit scalaire du regard) */
	private boolean isObservedBy(Player player) {
		Vec3 look = player.getLookAngle().normalize();
		Vec3 toPenguin = position().add(0, 0.8, 0)
				.subtract(player.getEyePosition()).normalize();
		return look.dot(toPenguin) > 0.92 && player.hasLineOfSight(this);
	}

	@Override
	public void die(DamageSource source) {
		if (!level().isClientSide() && !statue) {
			var tag = new net.minecraft.world.entity.item.ItemEntity(level(), getX(), getY() + 0.5, getZ(),
					new net.minecraft.world.item.ItemStack(ModItems.PRICE_TAG));
			level().addFreshEntity(tag);
		}
		super.die(source);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.PENGUIN_MURMUR;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.PENGUIN_CALL;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.PENGUIN_CALL;
	}
}
