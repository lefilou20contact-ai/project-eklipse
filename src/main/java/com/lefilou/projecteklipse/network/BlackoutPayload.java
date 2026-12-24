package com.lefilou.projecteklipse.network;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Écran noir de cinématique (village) : le serveur ordonne, le
 * client affiche. flicker=true : noir qui clignote avec effet de
 * lumière vacillante, puis arrêt net. flicker=false : simple
 * fondu noir atténué. Le client peut encore atténuer si son
 * réglage screamer local est désactivé.
 */
public record BlackoutPayload(boolean flicker) implements CustomPacketPayload {
	public static final Type<BlackoutPayload> TYPE =
			new Type<>(ProjectEklipse.id("blackout"));
	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, BlackoutPayload> CODEC =
			StreamCodec.of(
					(buf, payload) -> buf.writeBoolean(payload.flicker()),
					buf -> new BlackoutPayload(buf.readBoolean()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
