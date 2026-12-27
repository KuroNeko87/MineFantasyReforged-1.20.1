/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.heating.Heatable;
import minefantasy.mfr.heating.HeatingEvents;
import minefantasy.mfr.heating.SmithingData;
import minefantasy.mfr.heating.TongsItem;
import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Stone forge (tier 0) and advanced metal forge (tier 1) (1.12.2 BlockForge). The north/east/south/west properties
 * say where a side wall is drawn: forges placed next to each other merge into one long hearth.
 * <p>
 * Right-click with fuel to add it, with a heatable item to put it in, with tongs on the top to grab or place, with
 * flint and steel or a fire charge to light a stone forge (the metal one runs on redstone). Anything else opens the
 * forge, unless something sits on it. A lit forge burns players without blacksmith attire.
 */
public class ForgeBlock extends BaseEntityBlock {

	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final BooleanProperty UNDER = BooleanProperty.create("under");
	/**
	 * How hot it burns: 0 out, 1 lit (under 500), 2 hot (under 1500), 3 very hot. Not used by MineFantasy's own models;
	 * it lets other mods (Legendary Survival Overhaul's block temperatures, I4) tell a smouldering forge from a roaring one.
	 */
	public static final net.minecraft.world.level.block.state.properties.IntegerProperty HEAT =
			net.minecraft.world.level.block.state.properties.IntegerProperty.create("heat", 0, 3);
	public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final BooleanProperty EAST = BlockStateProperties.EAST;
	public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final BooleanProperty WEST = BlockStateProperties.WEST;
	private static final Map<Direction, BooleanProperty> WALLS = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
			Direction.SOUTH, SOUTH, Direction.WEST, WEST);
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

	private final int tier;

	public ForgeBlock(Properties properties, int tier)
	{
		super(properties);
		this.tier = tier;
		registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(UNDER, false).setValue(HEAT, 0)
				.setValue(NORTH, true).setValue(EAST, true).setValue(SOUTH, true).setValue(WEST, true));
	}

	public int getTier()
	{
		return tier;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(LIT, UNDER, HEAT, NORTH, EAST, SOUTH, WEST);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		BlockState state = defaultBlockState();
		for (Map.Entry<Direction, BooleanProperty> wall : WALLS.entrySet())
			state = state.setValue(wall.getValue(), !isForge(context.getLevel().getBlockState(context.getClickedPos().relative(wall.getKey()))));
		return state;
	}

	private static boolean isForge(BlockState state)
	{
		return state.getBlock() instanceof ForgeBlock;
	}

	@Override
	@SuppressWarnings("deprecation")
	public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos)
	{
		BooleanProperty wall = WALLS.get(direction);
		if (wall != null)
			return state.setValue(wall, !isForge(neighbour));
		if (direction == Direction.UP && level.getBlockEntity(pos) instanceof ForgeBlockEntity forge)
			return state.setValue(UNDER, forge.hasBlockAbove());
		return state;
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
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
		return new ForgeBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.FORGE.get(), ForgeBlockEntity::serverTick);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof ForgeBlockEntity forge))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ItemStack held = player.getMainHandItem();
		if (forge.isLit() && !HeatingEvents.isProtected(player) && !player.isCreative())
		{
			player.setSecondsOnFire(5);
			player.hurt(player.damageSources().onFire(), player.isInWaterOrRain() ? 3 : 1);
			player.displayClientMessage(Component.translatable("info.noHeatProtection.message"), true);
		}
		if (!held.isEmpty())
		{
			if (hit.getDirection() == Direction.UP && held.getItem() instanceof TongsItem && useTongs(player, held, forge))
				return InteractionResult.CONSUME;
			if (held.getItem() instanceof FlintAndSteelItem || held.getItem() instanceof FireChargeItem
					|| held.getItem() instanceof minefantasy.mfr.gadget.TinderboxItem)
			{
				if (!forge.isLit() && forge.getFuel() > 0 && tier != 1 && minefantasy.mfr.gadget.TinderboxItem.tryLight(level, pos, player, hand)
						== minefantasy.mfr.gadget.TinderboxItem.Result.LIT)
					forge.ignite();
				return InteractionResult.CONSUME;
			}
			if (Heatable.canHeat(held) && forge.tryAddHeatable(held))
			{
				if (!player.isCreative())
					held.shrink(1);
				return InteractionResult.CONSUME;
			}
			SmithingData.ForgeFuel fuel = SmithingData.getFuel(held);
			if (fuel != null && forge.addFuel(fuel, true))
			{
				if (!player.isCreative())
				{
					ItemStack remainder = held.getCraftingRemainingItem();
					held.shrink(1);
					if (!remainder.isEmpty())
					{
						if (held.isEmpty())
							player.setItemInHand(hand, remainder);
						else
							minefantasy.mfr.util.ItemUtil.giveOrDrop(player, remainder);
					}
				}
				return InteractionResult.CONSUME;
			}
		}
		if (!forge.hasBlockAbove() && player instanceof ServerPlayer serverPlayer)
			NetworkHooks.openScreen(serverPlayer, forge, pos);
		return InteractionResult.CONSUME;
	}

	/** Grab the hot item with empty tongs, or put the held one back (1.12.2 onUsedTongs) */
	private static boolean useTongs(Player player, ItemStack tongs, ForgeBlockEntity forge)
	{
		ItemStack contents = forge.getInventory().getStackInSlot(0);
		ItemStack grabbed = TongsItem.getHeld(tongs);
		if (grabbed.isEmpty())
		{
			if (Heatable.isHot(contents) && TongsItem.trySetHeld(tongs, contents))
			{
				forge.getInventory().setStackInSlot(0, ItemStack.EMPTY);
				return true;
			}
		}
		else if (contents.isEmpty())
		{
			forge.getInventory().setStackInSlot(0, grabbed);
			TongsItem.clearHeld(tongs, player);
			return true;
		}
		return false;
	}

	/** The advanced forge burns while powered (1.12.2 neighborChanged) */
	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving)
	{
		super.neighborChanged(state, level, pos, block, from, moving);
		if (tier != 1 || level.isClientSide || !(level.getBlockEntity(pos) instanceof ForgeBlockEntity forge))
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if (forge.isLit() && !powered)
		{
			forge.forceExtinguish();
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1F);
		}
		else if (!forge.isLit() && powered && forge.getFuel() > 0)
		{
			forge.ignite();
			level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F, 1F);
		}
	}

	@Override
	public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos)
	{
		return state.getValue(LIT) ? 15 : 0;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random)
	{
		if (!state.getValue(LIT))
			return;
		boolean outside = level.canSeeSky(pos.above());
		for (int i = 0; i < 3; i++)
		{
			double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
			double y = pos.getY() + random.nextDouble() * 0.5;
			double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
			level.addParticle(ParticleTypes.FLAME, x, y, z, 0, 0, 0);
			if (outside)
				level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0, 0);
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ForgeBlockEntity forge)
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), forge.getInventory().getStackInSlot(0));
		super.onRemove(state, level, pos, newState, moved);
	}
}
