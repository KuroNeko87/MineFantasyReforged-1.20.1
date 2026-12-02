/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.cogwork;

import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Cogwork frame (1.12.2 BlockFrame): iron struts that join up with each other and stand on solid ground. A frame
 * with three struts beside it, given a cogwork pulley with a spanner, becomes the frame holder a suit is built and
 * plated under. Suits walk through frames, which only stop them at a thin post.
 */
public class FrameBlock extends Block {

	public static final Map<Direction, BooleanProperty> CONNECTIONS = new EnumMap<>(Map.of(
			Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST, BlockStateProperties.EAST,
			Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST,
			Direction.UP, BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN));
	private static final VoxelShape CENTRE = Block.box(4, 4, 4, 12, 12, 12);
	private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Map.of(
			Direction.DOWN, Block.box(4, 0, 4, 12, 4, 12), Direction.UP, Block.box(4, 12, 4, 12, 16, 12),
			Direction.NORTH, Block.box(4, 4, 0, 12, 12, 4), Direction.SOUTH, Block.box(4, 4, 12, 12, 12, 16),
			Direction.WEST, Block.box(0, 4, 4, 4, 12, 12), Direction.EAST, Block.box(12, 4, 4, 16, 12, 12)));
	private static final VoxelShape SUIT_POST = Block.box(6, 0, 6, 10, 16, 10);

	public FrameBlock(Properties properties)
	{
		super(properties);
		BlockState state = stateDefinition.any();
		for (BooleanProperty property : CONNECTIONS.values())
			state = state.setValue(property, false);
		registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(CONNECTIONS.values().toArray(new BooleanProperty[0]));
	}

	/** Frames join frames and holders, and stand on any solid top that isn't a suit block */
	private static boolean connects(BlockGetter level, BlockPos pos, Direction side)
	{
		BlockPos other = pos.relative(side);
		BlockState state = level.getBlockState(other);
		if (state.getBlock() instanceof FrameBlock || state.getBlock() instanceof FrameHolderBlock)
			return true;
		return side == Direction.DOWN && !(state.getBlock() instanceof CogworkBlock) && !state.hasBlockEntity()
				&& state.isFaceSturdy(level, other, Direction.UP);
	}

	private BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos)
	{
		for (Map.Entry<Direction, BooleanProperty> entry : CONNECTIONS.entrySet())
			state = state.setValue(entry.getValue(), connects(level, pos, entry.getKey()));
		return state;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		return withConnections(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
	{
		return state.setValue(CONNECTIONS.get(side), connects(level, pos, side));
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		VoxelShape shape = CENTRE;
		for (Map.Entry<Direction, BooleanProperty> entry : CONNECTIONS.entrySet())
			if (state.getValue(entry.getValue()))
				shape = Shapes.or(shape, ARMS.get(entry.getKey()));
		return shape;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		if (context instanceof EntityCollisionContext entity && entity.getEntity() instanceof CogworkEntity)
			return SUIT_POST;
		return getShape(state, level, pos, context);
	}

	/** A frame or holder with exactly three frames beside it (1.12.2 PowerArmour.isBasicStationFrame) */
	public static boolean isStationFrame(Level level, BlockPos pos)
	{
		Block block = level.getBlockState(pos).getBlock();
		if (!(block instanceof FrameBlock || block instanceof FrameHolderBlock))
			return false;
		int struts = 0;
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (level.getBlockState(pos.relative(side)).getBlock() instanceof FrameBlock)
				struts++;
		return struts == 3;
	}

	/** A finished frame holder (1.12.2 PowerArmour.isStationBlock) */
	public static boolean isStation(Level level, BlockPos pos)
	{
		return level.getBlockState(pos).getBlock() instanceof FrameHolderBlock && isStationFrame(level, pos);
	}

	/** A spanner and a pulley turn a station frame into a frame holder (1.12.2 tryBuild) */
	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (ToolHelper.getToolType(player.getItemInHand(hand)) != Tool.SPANNER)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		int pulley = findPulley(player);
		if (pulley < 0 && !player.getAbilities().instabuild)
			player.sendSystemMessage(Component.translatable("vehicle.noPulley"));
		else if (!isStationFrame(level, pos))
			player.sendSystemMessage(Component.translatable("vehicle.noFrame"));
		else
		{
			if (!player.getAbilities().instabuild)
				player.getInventory().removeItem(pulley, 1);
			level.setBlock(pos, MFRBlocks.COGWORK_HOLDER.get().defaultBlockState(), 3);
		}
		return InteractionResult.CONSUME;
	}

	private static int findPulley(Player player)
	{
		for (int i = 0; i < player.getInventory().getContainerSize(); i++)
		{
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(MFRItems.COGWORK_PULLEY.get()))
				return i;
		}
		return -1;
	}
}
