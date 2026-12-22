package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.sound.ModSounds;
import com.lefilou.projecteklipse.world.EclipseCycle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Plafonnier de la Galerie : blanc et parfait en phase Claire,
 * il grésille en Partielle et meurt par intermittence en Totale.
 * La lumière obéit à l'éclipse, pas à l'interrupteur.
 */
public class EclipseLampBlock extends Block {
	public static final BooleanProperty LIT = BooleanProperty.create("lit");

	public EclipseLampBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
				&& level instanceof ServerLevel serverLevel) {
			boolean lit = !state.getValue(LIT);
			level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
			serverLevel.playSound(null, pos, ModSounds.INTERCOM_CHIME, SoundSource.BLOCKS, 0.5f, lit ? 1.4f : 0.6f);
			serverPlayer.sendSystemMessage(Component.literal(lit
					? "§7Le plafonnier se rallume. Il n'aime pas ça."
					: "§8Le plafonnier meurt. L'éclipse " + EclipseCycle.phase().label + " décide du reste."));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		boolean lit = state.getValue(LIT);
		switch (EclipseCycle.phase()) {
			case CLAIRE -> {
				if (!lit) {
					level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
				}
			}
			// Petit PC : chaque bascule 15 -> 1 force un recalcul
			// d'éclairage et un remaillage de chunk. On garde le
			// grésillement, mais rare : avant, en Partielle, un
			// plafonnier éteint se rallumait au random tick suivant,
			// donc des centaines de bascules par minute dans la Réserve.
			case PARTIELLE -> {
				if (lit && random.nextInt(300) == 0) {
					level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
				} else if (!lit && random.nextInt(30) == 0) {
					level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
				}
			}
			case TOTALE -> {
				if (lit && random.nextInt(80) == 0) {
					level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
				} else if (!lit && random.nextInt(80) == 0) {
					level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
