package com.lefilou.projecteklipse.network;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Ordre de cinématique teaser : le serveur donne le point
 * d'ancrage (position/orientation du joueur au lancement), le
 * client Fabric joue de vrais plans caméra détachée autour de ce
 * point. start=false : arrêt immédiat, caméra rendue au joueur.
 * shot=0 : teaser complet ; shot=1..10 : plan séparé à filmer
 * (v0.10, mise en scène par plan pour le montage vidéo).
 */
public record CinematicPayload(boolean start, double x, double y, double z,
		float yaw, float pitch, int shot) implements CustomPacketPayload {
	public static final Type<CinematicPayload> TYPE =
			new Type<>(ProjectEklipse.id("cinematic"));
	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, CinematicPayload> CODEC =
			StreamCodec.of(
					(buf, payload) -> {
						buf.writeBoolean(payload.start());
						buf.writeDouble(payload.x());
						buf.writeDouble(payload.y());
						buf.writeDouble(payload.z());
						buf.writeFloat(payload.yaw());
						buf.writeFloat(payload.pitch());
						buf.writeVarInt(payload.shot());
					},
					buf -> new CinematicPayload(buf.readBoolean(),
							buf.readDouble(), buf.readDouble(), buf.readDouble(),
							buf.readFloat(), buf.readFloat(), buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
