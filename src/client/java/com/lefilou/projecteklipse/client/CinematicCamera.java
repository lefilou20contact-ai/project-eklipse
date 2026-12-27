package com.lefilou.projecteklipse.client;

import com.lefilou.projecteklipse.ProjectEklipse;
import com.lefilou.projecteklipse.network.CinematicPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/**
 * Trailer Minecraft style Paladium/NG (style seulement, aucun asset repris) : vraie cinématique teaser Fabric : caméra détachée (support
 * d'armure invisible côté client, aucun bloc, aucun inventaire
 * touché), plans cinématographiques autour du point d'ancrage :
 * plongée aérienne, travelling ras du sol, orbite, push-in,
 * coupe nette, contre-plongée dolly-zoom, plongée tournante,
 * orbite basse, travelling avant dans le vide, pull-back logo.
 * FOV animé, HUD masqué puis restauré, bandes letterbox, logo
 * final sans date (2027 au montage). Le joueur reste sur place ;
 * le serveur le rend exactement à l'origine à la fin.
 */
public final class CinematicCamera {
	public static final int DURATION_TICKS = 640; // 32 s

	/** Plan : durée, caméra début/fin et regard début/fin en
	 *  repère local (droite, haut, avant) autour de l'ancre,
	 *  FOV début/fin. Coupe nette entre plans, interpolation
	 *  douce (smoothstep) dans chaque plan. */
	private record Shot(int ticks, Vec3 camFrom, Vec3 camTo,
			Vec3 lookFrom, Vec3 lookTo, double fovFrom, double fovTo) {
	}

	private static Vec3 v(double right, double up, double forward) {
		return new Vec3(right, up, forward);
	}

	private static final Shot[] SHOTS = {
			// 1. Plongée aérienne : très haut derrière, descente en arc.
			new Shot(70, v(-22, 26, -30), v(-6, 5, -10),
					v(0, 1.5, 6), v(0, 1.5, 6), 96, 68),
			// 2. Travelling ras du sol, latéral, contre-plongée pingouins.
			new Shot(60, v(-16, 0.3, 10), v(16, 0.6, 8),
					v(0, 1.8, 6), v(0, 1.8, 6), 78, 72),
			// 3. Orbite 180° autour du joueur et des clients.
			new Shot(80, v(15, 2.0, 3), v(-15, 4.0, 3),
					v(0, 1.6, 3), v(0, 1.6, 3), 70, 64),
			// 4. Push-in lent sur le joueur, FOV qui se resserre.
			new Shot(60, v(0, 2.2, 16), v(0.6, 1.75, 3.0),
					v(0, 1.65, 0), v(0, 1.65, 0), 92, 38),
			// 5. Coupe nette : travelling arrière rapide, grand angle.
			new Shot(50, v(3, 1.6, 16), v(-5, 7, -22),
					v(0, 1.6, 6), v(0, 2.2, 6), 104, 90),
			// 6. Contre-plongée pingouin central, dolly-zoom.
			new Shot(60, v(0, 0.3, 11), v(0, 0.45, 7.2),
					v(0, 2.0, 6), v(0, 2.1, 6), 42, 100),
			// 7. Plongée verticale tournante, éclipse.
			new Shot(60, v(12, 24, 12), v(-12, 18, -12),
					v(0, 1.2, 3), v(0, 1.2, 3), 76, 68),
			// 8. Orbite basse rapide pendant le noir, clients partis.
			new Shot(60, v(12, 0.8, 10), v(-12, 1.6, 10),
					v(0, 1.6, 6), v(0, 1.6, 6), 88, 80),
			// 9. Travelling avant lent dans le vide laissé.
			new Shot(60, v(0, 1.6, -6), v(0, 1.7, 4.5),
					v(0, 1.7, 12), v(0, 1.8, 12), 66, 58),
			// 10. Pull-back logo : recul et montée, place pour 2027.
			new Shot(80, v(0, 2.0, 7), v(0, 14, -26),
					v(0, 2.0, 6), v(0, 3.0, 6), 62, 74),
	};

	private static ArmorStand camera;
	private static Vec3 anchor;
	private static Vec3 forward;
	private static Vec3 right;
	private static int elapsed;
	private static int shotOffset;
	private static int shotDuration = DURATION_TICKS;
	private static int savedFov = -1;
	private static boolean hidHud;
	private static final Component TITLE =
			Component.literal("PROJECT: EKLIPSE");
	private static final Component SUBTITLE =
			Component.literal("vous êtes en rayon");

	private CinematicCamera() {
	}

	public static boolean active() {
		return camera != null;
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CinematicPayload.TYPE,
				(payload, context) -> context.client().execute(() -> {
					if (payload.start()) {
						start(payload);
					} else {
						stop();
					}
				}));
		ClientTickEvents.END_CLIENT_TICK.register(CinematicCamera::tick);
		HudElementRegistry.addLast(ProjectEklipse.id("cinematic_hud"),
				(graphics, tickCounter) -> {
					if (!active()) {
						return;
					}
					int w = graphics.guiWidth();
					int h = graphics.guiHeight();
					int bar = Math.max(24, h / 9);
					graphics.fill(0, 0, w, bar, 0xFF000000);
					graphics.fill(0, h - bar, w, h, 0xFF000000);
					// Logo final sur les 4 dernières secondes, sans
					// date : 2027 s'ajoute au montage du teaser.
					if (shotDuration == DURATION_TICKS && elapsed >= DURATION_TICKS - 80) {
						Minecraft client = Minecraft.getInstance();
						int tw = client.font.width(TITLE);
						int sw = client.font.width(SUBTITLE);
						graphics.text(client.font, TITLE,
								(w - tw) / 2, h - bar - 42, 0xFFE8C46A, true);
						graphics.text(client.font, SUBTITLE,
								(w - sw) / 2, h - bar - 28, 0xFFD9E8F2, true);
					}
				});
	}

	private static void start(CinematicPayload payload) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		stop();
		anchor = new Vec3(payload.x(), payload.y(), payload.z());
		double yawRad = Math.toRadians(payload.yaw());
		// Avant horizontal du joueur : yaw Minecraft, 0 = sud (+z).
		forward = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
		right = new Vec3(forward.z, 0, -forward.x);
		camera = new ArmorStand(client.level, anchor.x, anchor.y, anchor.z);
		camera.setInvisible(true);
		camera.setNoGravity(true);
		camera.noPhysics = true;
		camera.setPermanentlyInvulnerable(true);
		client.level.addEntity(camera);
		client.setCameraEntity(camera);
		savedFov = client.options.fov().get();
		hidHud = !client.gui.hud.isHidden();
		if (hidHud) {
			client.gui.hud.toggle();
		}
		elapsed = 0;
		// Plan séparé (v0.10) : un seul plan à filmer.
		shotOffset = 0;
		shotDuration = DURATION_TICKS;
		if (payload.shot() >= 1 && payload.shot() <= SHOTS.length) {
			for (int i = 0; i < payload.shot() - 1; i++) {
				shotOffset += SHOTS[i].ticks();
			}
			shotDuration = SHOTS[payload.shot() - 1].ticks();
		}
		applyShot(shotOffset);
	}

	/** Arrêt propre : caméra rendue au joueur, FOV et HUD restaurés. */
	public static void stop() {
		Minecraft client = Minecraft.getInstance();
		if (camera != null) {
			if (client.level != null) {
				client.level.removeEntity(camera.getId(),
						net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			}
			camera = null;
		}
		if (client.player != null && client.getCameraEntity() != client.player) {
			client.setCameraEntity(client.player);
		}
		if (savedFov > 0) {
			client.options.fov().set(savedFov);
			savedFov = -1;
		}
		if (hidHud && client.gui.hud.isHidden()) {
			client.gui.hud.toggle();
		}
		hidHud = false;
		elapsed = 0;
		shotOffset = 0;
		shotDuration = DURATION_TICKS;
	}

	private static void tick(Minecraft client) {
		if (!active()) {
			return;
		}
		if (client.level == null || client.player == null
				|| !client.player.isAlive()) {
			stop();
			return;
		}
		elapsed++;
		if (elapsed >= shotDuration) {
			stop();
			return;
		}
		applyShot(shotOffset + elapsed);
	}

	private static Vec3 local(Vec3 offset) {
		return anchor.add(right.scale(offset.x))
				.add(0, offset.y, 0)
				.add(forward.scale(offset.z));
	}

	private static double smooth(double t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
		return a.add(b.subtract(a).scale(t));
	}

	private static void applyShot(int tick) {
		Minecraft client = Minecraft.getInstance();
		int cursor = 0;
		for (Shot shot : SHOTS) {
			if (tick < cursor + shot.ticks()) {
				double raw = (tick - cursor) / (double) shot.ticks();
				// Orbite/plongée tournante : interpolation angulaire
				// autour du regard pour un vrai arc, pas une corde.
				Vec3 camLocal;
				Vec3 lookLocal = lerp(shot.lookFrom(), shot.lookTo(), smooth(raw));
				if (isOrbit(shot)) {
					camLocal = orbit(shot, lookLocal, raw);
				} else {
					camLocal = lerp(shot.camFrom(), shot.camTo(), smooth(raw));
				}
				Vec3 camPos = local(camLocal);
				Vec3 lookPos = local(lookLocal);
				Vec3 delta = lookPos.subtract(camPos);
				double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
				float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
				float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
				// Yeux du support d'armure ~1,78 : on compense pour
				// que la caméra soit exactement au plan voulu.
				double eye = camera.getEyeHeight();
				camera.setOldPosAndRot();
				camera.absSnapTo(camPos.x, camPos.y - eye, camPos.z, yaw, pitch);
				camera.setYHeadRot(yaw);
				double fov = shot.fovFrom()
						+ (shot.fovTo() - shot.fovFrom()) * smooth(raw);
				client.options.fov().set((int) Math.round(fov));
				return;
			}
			cursor += shot.ticks();
		}
	}

	private static boolean isOrbit(Shot shot) {
		return shot.ticks() == 80 && shot.camFrom().x > 0
				|| shot.ticks() == 60 && shot.camFrom().y > 10
				|| shot.ticks() == 60 && shot.camFrom().x == 8;
	}

	/** Arc autour du point regardé : angle et rayon interpolés. */
	private static Vec3 orbit(Shot shot, Vec3 lookLocal, double raw) {
		Vec3 a = shot.camFrom().subtract(lookLocal);
		Vec3 b = shot.camTo().subtract(lookLocal);
		double angleA = Math.atan2(a.z, a.x);
		double angleB = Math.atan2(b.z, b.x);
		double diff = angleB - angleA;
		while (diff > Math.PI) {
			diff -= Math.PI * 2;
		}
		while (diff < -Math.PI) {
			diff += Math.PI * 2;
		}
		double t = smooth(raw);
		double angle = angleA + diff * t;
		double radius = Math.sqrt(a.x * a.x + a.z * a.z)
				+ (Math.sqrt(b.x * b.x + b.z * b.z)
						- Math.sqrt(a.x * a.x + a.z * a.z)) * t;
		double up = shot.camFrom().y
				+ (shot.camTo().y - shot.camFrom().y) * t;
		return new Vec3(lookLocal.x + Math.cos(angle) * radius, up,
				lookLocal.z + Math.sin(angle) * radius);
	}
}
