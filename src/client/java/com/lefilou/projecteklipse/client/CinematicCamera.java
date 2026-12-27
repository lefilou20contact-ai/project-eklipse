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
 * Teaser validé par Alexandre le 27 décembre 2026, d'après ses
 * exemples NationsGlory Trailer Officiel et Esports World Cup
 * EWC26 Paris (style seulement, aucun asset repris) : image
 * avant texte, noir/or, montée en échelle, respiration, logo
 * seul à la fin. Storyboard 80 s en 8 temps, tourné en 10 plans
 * séparés /eklipse plan 1-10 puis monté hors jeu (docs/
 * TEASER-v0.10.md). Caméra détachée (support d'armure invisible
 * côté client, aucun bloc, aucun inventaire touché), FOV animé,
 * HUD masqué puis restauré, bandes letterbox, overlays noir/
 * éclipse dorée/logo, aucune date incrustée (2027 au montage).
 * Le joueur reste sur place ; le serveur le rend exactement à
 * l'origine à la fin.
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

	// 10 plans pour les 8 temps du storyboard 80 s validé :
	// 1 éclipse dorée, 2 grand plan Galerie, 3 mannequin tête,
	// 4 Réserve montée, 5 porte/plafonniers, 6 climax contre-
	// plongée, 7 éclipse totale clients, 8 téléphone noir,
	// 9 respiration mannequins, 10 logo noir. Durées = matière
	// à filmer, le rythme 80 s se fait au montage.
	private static final Shot[] SHOTS = {
			// 1. Noir, éclipse dorée qui se forme : push très lent.
			new Shot(70, v(0, 1.6, -8), v(0, 1.7, -4),
					v(0, 3.0, 6), v(0, 3.2, 6), 58, 50),
			// 2. Grand plan aérien, travelling lent vers la Galerie.
			new Shot(70, v(-22, 26, -30), v(-6, 5, -10),
					v(0, 1.5, 6), v(0, 1.5, 6), 96, 68),
			// 3. Travelling rayons ras du sol, mannequin tête.
			new Shot(60, v(-16, 0.3, 10), v(16, 0.6, 8),
					v(0, 1.8, 6), v(0, 1.8, 6), 78, 72),
			// 4. Réserve : push-in lent, FOV qui se resserre.
			new Shot(60, v(0, 2.2, 16), v(0.6, 1.75, 3.0),
					v(0, 1.65, 0), v(0, 1.65, 0), 92, 38),
			// 5. Coupe nette : travelling arrière, porte, plafonniers.
			new Shot(50, v(3, 1.6, 16), v(-5, 7, -22),
					v(0, 1.6, 6), v(0, 2.2, 6), 104, 90),
			// 6. Climax : contre-plongée pingouin, dolly-zoom.
			new Shot(60, v(0, 0.3, 11), v(0, 0.45, 7.2),
					v(0, 2.0, 6), v(0, 2.1, 6), 42, 100),
			// 7. Plongée tournante, éclipse totale, clients avancent.
			new Shot(60, v(12, 24, 12), v(-12, 18, -12),
					v(0, 1.2, 3), v(0, 1.2, 3), 76, 68),
			// 8. Noir téléphone : orbite basse très lente dans le noir.
			new Shot(60, v(12, 0.8, 10), v(-12, 1.6, 10),
					v(0, 1.6, 6), v(0, 1.6, 6), 88, 80),
			// 9. Respiration : travelling avant Galerie paisible.
			new Shot(60, v(0, 1.6, -6), v(0, 1.7, 4.5),
					v(0, 1.7, 12), v(0, 1.8, 12), 66, 58),
			// 10. Logo noir : pull-back, place pour 2027 au montage.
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
	private static int currentShot; // 0 = enchaîné, 1-10 = plan séparé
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
					// Image avant texte : seuls overlays du storyboard,
					// éclipse dorée (plan 1), noir téléphone (plan 8),
					// logo noir (plan 10). Aucune date : 2027 au montage.
					int shot = effectiveShot();
					Minecraft client = Minecraft.getInstance();
					if (shot == 1) {
						graphics.fill(0, 0, w, h, 0xFF000000);
						double grow = Math.min(1.0, elapsed / 60.0);
						int radius = (int) (Math.min(w, h) * 0.22 * grow) + 2;
						for (int y = -radius; y <= radius; y++) {
							int half = (int) Math.sqrt(
									(double) radius * radius - (double) y * y);
							int inner = Math.max(0, half - 3);
							graphics.fill(w / 2 - half, h / 2 + y,
									w / 2 - inner, h / 2 + y + 1, 0xFFE8C46A);
							graphics.fill(w / 2 + inner, h / 2 + y,
									w / 2 + half, h / 2 + y + 1, 0xFFE8C46A);
						}
					} else if (shot == 8) {
						graphics.fill(0, 0, w, h, 0xFF000000);
						Component phone = Component.literal(
								"Ne te retourne pas");
						graphics.text(client.font, phone,
								(w - client.font.width(phone)) / 2,
								h / 2, 0xFFD9E8F2, true);
					} else if (shot == 10) {
						graphics.fill(0, 0, w, h, 0xFF000000);
						graphics.text(client.font, TITLE,
								(w - client.font.width(TITLE)) / 2,
								h / 2 - 14, 0xFFE8C46A, true);
						graphics.text(client.font, SUBTITLE,
								(w - client.font.width(SUBTITLE)) / 2,
								h / 2 + 2, 0xFFD9E8F2, true);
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
		currentShot = payload.shot();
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
		currentShot = 0;
	}

	/** Plan courant, séparé ou déduit de l'enchaînement. */
	private static int effectiveShot() {
		if (currentShot >= 1 && currentShot <= SHOTS.length) {
			return currentShot;
		}
		int cursor = 0;
		for (int i = 0; i < SHOTS.length; i++) {
			cursor += SHOTS[i].ticks();
			if (elapsed < cursor) {
				return i + 1;
			}
		}
		return SHOTS.length;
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
		// Seule la plongée tournante du plan 7 suit un arc.
		return shot.camFrom().y > 10 && shot.camTo().y > 10;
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
