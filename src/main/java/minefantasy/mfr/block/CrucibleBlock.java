/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.block;

import minefantasy.mfr.blockentity.CrucibleBlockEntity;
import minefantasy.mfr.config.MFRConfig;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.item.FilledMouldItem;
import minefantasy.mfr.recipe.GridRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/**
 * Crucible (1.12.2 BlockCrucible): tier 0 stone, 1 fireclay and auto, 2 ancient (mythic), 3 master ancient.
 * Needs the bronze smelting research to use. Right-click with an ingot mould to pour a result; a trilogy jewel
 * turns a working ancient crucible into the master one.
 */
public class CrucibleBlock extends BaseEntityBlock {

	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	public static final String USE_RESEARCH = "smelt_bronze";

	private final int tier;
	private final boolean auto;

	public CrucibleBlock(Properties properties, int tier, boolean auto)
	{
		super(properties);
		this.tier = tier;
		this.auto = auto;
		registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
	}

	public int getTier()
	{
		return tier;
	}

	public boolean isAuto()
	{
		return auto;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(ACTIVE);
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
		return new CrucibleBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		return level.isClientSide ? null : createTickerHelper(type, MFRBlockEntities.CRUCIBLE.get(), CrucibleBlockEntity::serverTick);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible))
			return InteractionResult.PASS;
		if (!GridRecipe.knowsResearch(player, USE_RESEARCH))
		{
			if (!level.isClientSide)
				player.sendSystemMessage(Component.translatable("knowledge.unknownUse"));
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		crucible.setKnownResearch(CrucibleBlockEntity.researchOf(player));
		ItemStack held = player.getMainHandItem();

		if (held.is(MFRItems.TRILOGY_JEWEL.get()))
		{
			if (tier == 2 && crucible.isCoated())
			{
				if (!player.isCreative())
					held.shrink(1);
				LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
				if (bolt != null)
				{
					bolt.moveTo(pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5);
					bolt.setVisualOnly(true);
					level.addFreshEntity(bolt);
				}
				// keep the contents: swap the block but carry the inventory over
				ItemStackHandler contents = new ItemStackHandler(CrucibleBlockEntity.OUTPUT + 1);
				contents.deserializeNBT(crucible.getInventory().serializeNBT());
				level.setBlock(pos, MFRBlocks.CRUCIBLE_MASTER.get().defaultBlockState(), 3);
				if (level.getBlockEntity(pos) instanceof CrucibleBlockEntity master)
					master.getInventory().deserializeNBT(contents.serializeNBT());
			}
			return InteractionResult.CONSUME;
		}

		ItemStack out = crucible.getInventory().getStackInSlot(CrucibleBlockEntity.OUTPUT);
		if (held.is(MFRItems.INGOT_MOULD.get()) && !out.isEmpty() && !(out.getItem() instanceof BlockItem))
		{
			ItemStack mould = FilledMouldItem.create(out.copyWithCount(1));
			crucible.getInventory().extractItem(CrucibleBlockEntity.OUTPUT, 1, false);
			held.shrink(1);
			if (held.isEmpty())
				player.setItemInHand(hand, mould);
			else
				minefantasy.mfr.util.ItemUtil.giveOrDrop(player, mould);
			// Without hardcore ingots the XP comes from taking the output slot instead
			if (MFRConfig.get(MFRConfig.HARDCORE_INGOTS))
				crucible.rewardExtraction(player);
			return InteractionResult.CONSUME;
		}

		NetworkHooks.openScreen((ServerPlayer) player, crucible, pos);
		return InteractionResult.CONSUME;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved)
	{
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible
				&& !(newState.getBlock() instanceof CrucibleBlock))
		{
			ItemStackHandler inventory = crucible.getInventory();
			for (int slot = 0; slot < inventory.getSlots(); slot++)
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), inventory.getStackInSlot(slot));
		}
		super.onRemove(state, level, pos, newState, moved);
	}
}
