/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.blockentity.KitchenBenchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Kitchen bench (1.12.2 BlockKitchenBench), in granite, andesite or diorite. Works like the carpenter bench; a side
 * click with a wash cloth cleans it instead of opening it.
 */
public class KitchenBenchBlock extends CarpenterBlock {

	private final String stone;

	public KitchenBenchBlock(Properties properties, String stone)
	{
		super(properties);
		this.stone = stone;
	}

	/** granite, andesite or diorite: picks the screen's look */
	public String getStone()
	{
		return stone;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new KitchenBenchBlockEntity(pos, state);
	}

	@Override
	protected boolean onSideClick(ServerPlayer player, CarpenterBlockEntity bench)
	{
		return bench instanceof KitchenBenchBlockEntity kitchen && kitchen.washFromSide(player);
	}
}
