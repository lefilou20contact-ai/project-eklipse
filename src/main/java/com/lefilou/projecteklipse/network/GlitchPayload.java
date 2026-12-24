package com.lefilou.projecteklipse.network;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Glitch d'écran pendant un événement pingouin : barres RGB,
 * déchirures horizontales, durée courte. intense=false quand le
 * screamer est désactivé : glitch atténué, jamais agressif.
 * Les écrans secondaires reçoivent le même événement par le
 * compagnon, type "glitch".
 */
public record GlitchPayload(boolean intense) implements CustomPacketPayload {
	public static final Type<GlitchPayload> TYPE =
			new Type<>(ProjectEklipse.id("glitch"));
	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, GlitchPayload> CODEC =
			StreamCodec.of(
					(buf, payload) -> buf.writeBoolean(payload.intense()),
					buf -> new GlitchPayload(buf.readBoolean()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
