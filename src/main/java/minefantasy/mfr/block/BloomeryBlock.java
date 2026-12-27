/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.BloomeryBlockEntity;
import minefantasy.mfr.init.MFRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Bloomery (1.12.2 BlockBloomery). Right-click with ore and carbon to open it, flint and steel or a fire charge to
 * light it, a hammer (either click) to break the bloom. Glows while it holds a bloom.
 */
public class BloomeryBlock extends BaseEntityBlock {

	public static final BooleanProperty BLOOM = BooleanProperty.create("bloom");

	public BloomeryBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(BLOOM, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(BLOOM);
	}

	@Override
	@SuppressWarnings("deprecation")
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Override
	public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos)
	{
		return state.getValue(BLOOM) ? 9 : 0;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new BloomeryBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.BLOOMERY.get(), BloomeryBlockEntity::serverTick);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof BloomeryBlockEntity bloomery))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ServerPlayer serverPlayer = (ServerPlayer) player;
		bloomery.setKnownResearch(BloomeryBlockEntity.researchOf(player));
		if (bloomery.tryHammer(serverPlayer))
			return InteractionResult.CONSUME;
		ItemStack held = player.getMainHandItem();
		if (held.getItem() instanceof FlintAndSteelItem || held.getItem() instanceof FireChargeItem
				|| held.getItem() instanceof minefantasy.mfr.gadget.TinderboxItem)
		{
			// The bloomery only lights when it's loaded, so check before striking
			if (bloomery.canIgnite() && minefantasy.mfr.gadget.TinderboxItem.tryLight(level, pos, player, hand)
					== minefantasy.mfr.gadget.TinderboxItem.Result.LIT)
				bloomery.ignite();
			return InteractionResult.CONSUME;
		}
		if (!bloomery.isActive() && !bloomery.hasBloom())
			NetworkHooks.openScreen(serverPlayer, bloomery, pos);
		return InteractionResult.CONSUME;
	}

	/** The bloom isn't lost when the bloomery is broken while it still holds ore or carbon; the bloom itself is */
	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BloomeryBlockEntity bloomery)
		{
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bloomery.getInventory().getStackInSlot(BloomeryBlockEntity.INPUT));
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bloomery.getInventory().getStackInSlot(BloomeryBlockEntity.CARBON));
		}
		super.onRemove(state, level, pos, newState, moved);
	}
}
