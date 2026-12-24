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
	private boolean tagDropped;
	// Optimisation petit PC : l'IA « réfléchit » tous les 4 ticks,
	// décalée par entité, au lieu de recalculer chemin + ligne de vue
	// à chaque tick pour chaque pingouin.
	private int thinkOffset = -1;
	private double lastPathX;
	private double lastPathZ;
	private int lastPathTick = -100;
	private boolean pathActive;

	public ClientPenguin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 25;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, 0.30)
				.add(Attributes.ATTACK_DAMAGE, 3.0)
				.add(Attributes.FOLLOW_RANGE, 40.0);
	}

	/** Mannequin de vitrine : immobile pour toujours (magasin, phase Claire). */
	public void setStatue(boolean statue) {
		this.statue = statue;
		setNoAi(statue);
		if (statue) {
			setPersistenceRequired();
		}
	}

	// Le statut de mannequin doit survivre au rechargement du chunk /
	// redémarrage : sans ça, les mannequins de vitrine redevenaient
	// des clients actifs qui erraient dans le magasin.
	@Override
	protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("EklipseStatue", statue);
	}

	@Override
	protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		setStatue(input.getBooleanOr("EklipseStatue", false));
	}

	@Override
	public void checkDespawn() {
		if (!statue) {
			super.checkDespawn();
		}
	}

	@Override
	public boolean requiresCustomPersistence() {
		return statue || super.requiresCustomPersistence();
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
		if (thinkOffset < 0) {
			thinkOffset = getId() & 3;
		}
		// 5 réflexions/seconde au lieu de 20 : invisible en jeu pour un
		// client qui marche lentement, 4x moins de pathfinding/raycasts.
		if ((tickCount & 3) != thinkOffset) {
			return;
		}
		Player nearest = level().getNearestPlayer(this, 40.0);
		if (!(nearest instanceof ServerPlayer player)
				|| !(level() instanceof ServerLevel serverLevel)) {
			stopPath();
			return;
		}
		double distSqr = distanceToSqr(player);
		boolean observed = distSqr < 1600.0 && isObservedBy(player);
		switch (EclipseCycle.phase()) {
			case CLAIRE -> stopPath();
			case PARTIELLE -> {
				if (observed) {
					stopPath();
					lookAt(player, 30.0f, 30.0f);
				} else if (distSqr > 81.0) {
					moveToward(player, 0.9);
				} else {
					stopPath();
				}
			}
			case TOTALE -> {
				if (distSqr > 6.25) {
					moveToward(player, observed ? 0.45 : 1.05);
				} else {
					stopPath();
				}
			}
		}
		if (distSqr < 25.0 && !observed && callCooldown <= 0
				&& EclipseCycle.phase() != EclipseCycle.Phase.CLAIRE) {
			callCooldown = 400;
			playSound(ModSounds.PENGUIN_CALL, 2.0f, 0.9f + random.nextFloat() * 0.2f);
			HorrorDirector.onClientCall(player, serverLevel, blockPosition());
			// Après l'appel, le client retourne sagement à son allée.
			Vec3 away = position().subtract(player.position()).normalize().scale(16.0);
			double tx = player.getX() + away.x;
			double tz = player.getZ() + away.z;
			// Ne pas se téléporter dans une étagère ou un mur.
			var dest = net.minecraft.core.BlockPos.containing(tx, getY(), tz);
			if (level().getBlockState(dest).isAir()
					&& level().getBlockState(dest.above()).isAir()) {
				setPos(tx, getY(), tz);
			}
			pathActive = false;
		}
	}

	/**
	 * Ne relance un calcul de chemin que si le joueur a bougé de plus
	 * de 2 blocs depuis le dernier, ou toutes les secondes : avant,
	 * moveTo() était appelé à chaque tick, soit un pathfinding complet
	 * 20 fois par seconde et par pingouin.
	 */
	private void moveToward(Player player, double speed) {
		double dx = player.getX() - lastPathX;
		double dz = player.getZ() - lastPathZ;
		if (pathActive && dx * dx + dz * dz < 4.0
				&& tickCount - lastPathTick < 20) {
			return;
		}
		lastPathX = player.getX();
		lastPathZ = player.getZ();
		lastPathTick = tickCount;
		pathActive = getNavigation().moveTo(player, speed);
	}

	private void stopPath() {
		if (pathActive) {
			getNavigation().stop();
			pathActive = false;
		}
	}

	/** Le joueur regarde-t-il ce pingouin ? (produit scalaire du regard,
	 *  sans allocation : avant, 4 Vec3 étaient créés à chaque tick.) */
	private boolean isObservedBy(Player player) {
		Vec3 look = player.getLookAngle();
		double dx = getX() - player.getX();
		double dy = getY() + 0.8 - player.getEyeY();
		double dz = getZ() - player.getZ();
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 0.001) {
			return true;
		}
		double dot = (look.x * dx + look.y * dy + look.z * dz) / len;
		// Le raycast de ligne de vue, le plus coûteux, n'est fait que
		// si le joueur regarde déjà dans la bonne direction.
		return dot > 0.92 && player.hasLineOfSight(this);
	}

	@Override
	public void die(DamageSource source) {
		if (!level().isClientSide() && !statue && !tagDropped
				&& com.lefilou.projecteklipse.world.ReserveDimension.isReserve(level())) {
			tagDropped = true;
			HorrorDirector.onPenguinDeath();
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
