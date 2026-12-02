/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.ChimneyBlockEntity;
import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Stone chimney (1.12.2 BlockChimney): thin (holds 5 smoke), wide (10, takes smoke sideways from pipes) and the wide
 * extractor (15), which also draws smoke from forges and crucibles beside or below it.
 */
public class ChimneyBlock extends BaseEntityBlock {

	private static final VoxelShape THIN = Block.box(4, 0, 4, 12, 16, 12);

	private final int size;
	private final boolean wide;
	private final boolean indirect;

	public ChimneyBlock(Properties properties, int size, boolean wide, boolean indirect)
	{
		super(properties);
		this.size = size;
		this.wide = wide;
		this.indirect = indirect;
	}

	public int getSize()
	{
		return size;
	}

	public boolean isWide()
	{
		return wide;
	}

	public boolean isIndirect()
	{
		return indirect;
	}

	public boolean isPipe()
	{
		return false;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return wide ? Shapes.block() : THIN;
	}

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ChimneyBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.CHIMNEY.get(), ChimneyBlockEntity::serverTick);
	}
}
