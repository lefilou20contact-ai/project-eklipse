package com.lefilou.projecteklipse.network;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Le vrai screamer pingouin : le serveur ordonne, le client affiche
 *  le visage plein écran une fraction de seconde (prompt : « les
 *  screameurs seront des pingouins »). Aucune donnée, juste l'ordre. */
public record ScreamerPayload() implements CustomPacketPayload {
	public static final Type<ScreamerPayload> TYPE =
			new Type<>(ProjectEklipse.id("screamer"));
	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ScreamerPayload> CODEC =
			StreamCodec.unit(new ScreamerPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
