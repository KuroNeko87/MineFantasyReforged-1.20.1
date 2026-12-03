/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Items set down on the ground (1.12.2 BlockComponent), drawn by ComponentRenderer. Its outline grows with the pile;
 * it has no drops of its own: what it holds comes out when it is broken or loses its footing.
 */
public class ComponentBlock extends BaseEntityBlock {

	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	/** Placed with a persistent component flag: stays when emptied, showing a frame (1.12.2 BlockComponent.PERSIST) */
	public static final BooleanProperty PERSIST = BooleanProperty.create("persist");

	public ComponentBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PERSIST, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FACING, PERSIST);
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState rotate(BlockState state, Rotation rotation)
	{
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		float height = level.getBlockEntity(pos) instanceof ComponentBlockEntity pile ? pile.getHeight() : 1F;
		return Shapes.box(1 / 16D, 0D, 1 / 16D, 15 / 16D, Math.min(1D, Math.max(1 / 16D, height)), 15 / 16D);
	}

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		// the block model is empty, or the persistent frame; the pile itself is drawn by ComponentRenderer
		return RenderShape.MODEL;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ComponentBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
	{
		return ComponentPlacement.canBuildOn(level, pos.below());
	}

	/** Falls apart when what it stands on goes (1.12.2 TileEntityComponent.checkStack) */
	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving)
	{
		if (!level.isClientSide && fromPos.equals(pos.below()) && !canSurvive(state, level, pos))
			level.destroyBlock(pos, false);
	}

	/** Right-click with the same item adds to the pile (sneaking is handled in ComponentPlacement) */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof ComponentBlockEntity pile))
			return InteractionResult.PASS;
		ItemStack held = player.getMainHandItem();
		if (!pile.canAdd(held))
			return InteractionResult.PASS;
		if (!level.isClientSide)
			pile.add(player, held);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Left-click takes one back, or the whole pile when sneaking */
	@Override
	@SuppressWarnings("deprecation")
	public void attack(BlockState state, Level level, BlockPos pos, Player player)
	{
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof ComponentBlockEntity pile)
			pile.take(player);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ComponentBlockEntity pile)
			pile.dropContents();
		super.onRemove(state, level, pos, newState, moved);
	}

	@Override
	public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player)
	{
		return level.getBlockEntity(pos) instanceof ComponentBlockEntity pile && !pile.getStack().isEmpty()
				? pile.getStack().copyWithCount(1) : ItemStack.EMPTY;
	}
}
