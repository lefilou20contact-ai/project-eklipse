package com.lefilou.projecteklipse.sound;

import com.lefilou.projecteklipse.ProjectEklipse;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Identité sonore de la Galerie : interphone, musique d'ascenseur, clients. */
public final class ModSounds {
	public static final SoundEvent PENGUIN_CALL = register("penguin_call");
	public static final SoundEvent PENGUIN_MURMUR = register("penguin_murmur");
	public static final SoundEvent MUZAK_HUM = register("muzak_hum");
	public static final SoundEvent INTERCOM_CHIME = register("intercom_chime");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT,
				ProjectEklipse.id(name),
				SoundEvent.createVariableRangeEvent(ProjectEklipse.id(name)));
	}

	public static void register() {
	}
}
