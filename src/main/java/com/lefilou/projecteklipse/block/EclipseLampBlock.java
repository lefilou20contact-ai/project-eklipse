package com.lefilou.projecteklipse.block;

import com.lefilou.projecteklipse.world.EclipseCycle;
import net.minecraft.core.BlockPos;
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
			case PARTIELLE -> {
				if (lit && random.nextInt(40) == 0) {
					level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
				} else if (!lit) {
					level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
				}
			}
			case TOTALE -> {
				if (lit && random.nextInt(6) == 0) {
					level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
				} else if (!lit && random.nextInt(10) == 0) {
					level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
