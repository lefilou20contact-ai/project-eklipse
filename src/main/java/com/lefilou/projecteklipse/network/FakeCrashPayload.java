package com.lefilou.projecteklipse.network;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Faux crash (v0.10) : le serveur ordonne, le client affiche un
 * faux écran de crash quelques secondes. Pseudo en jeu uniquement,
 * jamais de nom de PC/utilisateur réel. Désactivable
 * (/eklipse fauxcrash non), aucun flash rapide.
 */
public record FakeCrashPayload(String playerName) implements CustomPacketPayload {
	public static final Type<FakeCrashPayload> TYPE =
			new Type<>(ProjectEklipse.id("fake_crash"));
	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, FakeCrashPayload> CODEC =
			StreamCodec.of(
					(buf, payload) -> buf.writeUtf(payload.playerName(), 64),
					buf -> new FakeCrashPayload(buf.readUtf(64)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
