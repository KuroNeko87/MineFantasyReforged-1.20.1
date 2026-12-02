/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.bomb.BombComponentItem;
import minefantasy.mfr.bomb.BombItem;
import minefantasy.mfr.bomb.ExplodingArrowItem;
import minefantasy.mfr.bomb.Explosive;
import minefantasy.mfr.bomb.ExplosiveItem;
import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.menu.BombBenchMenu;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Bomb crafting table (1.12.2 TileEntityBombBench): a casing, powder, filling and fuse become a bomb, mine, bomb
 * arrow or explosive quarrel. Spanner strokes on the top build it (25 progress, 2 engineering XP); a bomb press
 * above does it in one push. Empty clay pots from powders and fillings go to the spare slot. Holding a slime ball
 * (with the "sticky_bomb" research) makes the finished bombs sticky.
 */
public class BombBenchBlockEntity extends SyncedBlockEntity implements MenuProvider {

	public static final int CASING = 0;
	public static final int POWDER = 1;
	public static final int FILLING = 2;
	public static final int FUSE = 3;
	public static final int RESULT = 4;
	public static final int SPARE = 5;
	public static final float MAX_PROGRESS = 25F;
	public static final String STICKY_RESEARCH = "sticky_bomb";

	private float progress;

	private final ItemStackHandler inventory = new ItemStackHandler(6) {
		@Override
		public boolean isItemValid(int slot, @Nonnull ItemStack stack)
		{
			if (slot == RESULT || slot == SPARE)
				return false;
			if (!(stack.getItem() instanceof BombComponentItem part))
				return false;
			return switch (slot)
			{
				case CASING -> part.getType().isCasing();
				case POWDER -> part.getType() == BombComponentItem.Type.POWDER;
				case FILLING -> part.getType() == BombComponentItem.Type.FILLING;
				default -> part.getType() == BombComponentItem.Type.FUSE;
			};
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			sendUpdate();
		}
	};

	public BombBenchBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.BOMB_BENCH.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	public float getProgress()
	{
		return progress / MAX_PROGRESS;
	}

	@Nullable
	private BombComponentItem part(int slot)
	{
		return inventory.getStackInSlot(slot).getItem() instanceof BombComponentItem part ? part : null;
	}

	private boolean isProjectile()
	{
		BombComponentItem casing = part(CASING);
		return casing != null && (casing.getType() == BombComponentItem.Type.ARROW_CASE || casing.getType() == BombComponentItem.Type.BOLT_CASE);
	}

	/** What the parts in the bench make, or empty (1.12.2 findResult) */
	public ItemStack findResult()
	{
		BombComponentItem casing = part(CASING);
		BombComponentItem powder = part(POWDER);
		BombComponentItem filling = part(FILLING);
		BombComponentItem fuse = part(FUSE);
		if (casing == null || powder == null)
			return ItemStack.EMPTY;
		Explosive.Powder powderType = Explosive.Powder.of(powder.getComponent());
		Explosive.Filling fillingType = filling != null ? Explosive.Filling.of(filling.getComponent()) : Explosive.Filling.BASIC;
		return switch (casing.getType())
		{
			case ARROW_CASE -> ((ExplodingArrowItem) MFRItems.EXPLODING_ARROW.get()).create(powderType, fillingType);
			case BOLT_CASE -> ((ExplodingArrowItem) MFRItems.EXPLODING_BOLT.get()).create(powderType, fillingType);
			case BOMB_CASE, MINE_CASE -> {
				if (fuse == null)
					yield ItemStack.EMPTY;
				ExplosiveItem design = casing.getType() == BombComponentItem.Type.BOMB_CASE ? MFRItems.BOMB_CUSTOM.get() : MFRItems.MINE_CUSTOM.get();
				yield design.create(new Explosive(Explosive.Casing.of(casing.getComponent()), fillingType, Explosive.Fuse.of(fuse.getComponent()),
						powderType, false), 1);
			}
			default -> ItemStack.EMPTY;
		};
	}

	private boolean canFit(ItemStack result)
	{
		ItemStack current = inventory.getStackInSlot(RESULT);
		return current.isEmpty() || ItemStack.isSameItemSameTags(current, result) && current.getCount() + result.getCount() <= current.getMaxStackSize();
	}

	/**
	 * A spanner stroke (or, with {@code press}, the bomb press). False when there's nothing to build, so a
	 * right-click opens the bench instead.
	 */
	public boolean tryCraft(@Nullable Player player, boolean press)
	{
		if (player != null && !press && player.getMainHandItem().is(Items.SLIME_BALL) && GridRecipe.knowsResearch(player, STICKY_RESEARCH))
		{
			if (applySlime())
			{
				if (!player.getAbilities().instabuild)
					player.getMainHandItem().shrink(1);
				return true;
			}
		}
		ItemStack result = findResult();
		if (result.isEmpty() || !canFit(result))
		{
			if (progress != 0F)
			{
				progress = 0F;
				sendUpdate();
			}
			return false;
		}
		float efficiency;
		if (press)
			efficiency = MAX_PROGRESS;
		else
		{
			ItemStack spanner = player != null ? player.getMainHandItem() : ItemStack.EMPTY;
			if (ToolHelper.getToolType(spanner) != Tool.SPANNER)
				return false;
			efficiency = ToolHelper.getCrafterEfficiency(spanner);
			level.playSound(null, worldPosition, MFRSounds.TWIST_BOLT.get(), SoundSource.BLOCKS, 0.25F, 1F);
			spanner.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		}
		progress += efficiency;
		if (progress >= MAX_PROGRESS)
		{
			craft(result);
			progress = 0F;
			level.playSound(null, worldPosition, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 0.35F, 0.5F);
			if (player instanceof ServerPlayer serverPlayer)
				Skills.addXP(serverPlayer, Skill.ENGINEERING, 2);
		}
		sendUpdate();
		return true;
	}

	private void craft(ItemStack result)
	{
		ItemStack current = inventory.getStackInSlot(RESULT);
		if (current.isEmpty())
			inventory.setStackInSlot(RESULT, result);
		else
		{
			current.grow(result.getCount());
			inventory.setStackInSlot(RESULT, current);
		}
		boolean projectile = isProjectile();
		for (int slot = CASING; slot <= FUSE; slot++)
		{
			if (projectile && slot == FUSE)
				continue;
			ItemStack used = inventory.getStackInSlot(slot);
			if (used.isEmpty())
				continue;
			ItemStack container = used.getCraftingRemainingItem();
			inventory.extractItem(slot, 1, false);
			if (!container.isEmpty())
				storeSpare(container);
		}
	}

	/** Empty pots go to the spare slot, or onto the floor if it's full (1.12.2 tryCraft) */
	private void storeSpare(ItemStack container)
	{
		ItemStack spare = inventory.getStackInSlot(SPARE);
		if (spare.isEmpty())
		{
			inventory.setStackInSlot(SPARE, container);
			return;
		}
		if (ItemStack.isSameItemSameTags(spare, container))
		{
			int moved = Math.min(container.getCount(), spare.getMaxStackSize() - spare.getCount());
			spare.grow(moved);
			inventory.setStackInSlot(SPARE, spare);
			container.shrink(moved);
		}
		if (!container.isEmpty())
			Containers.dropItemStack(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 1D, worldPosition.getZ() + 0.5D, container);
	}

	/** Slime makes the finished bombs sticky (1.12.2 applySlime) */
	private boolean applySlime()
	{
		ItemStack result = inventory.getStackInSlot(RESULT);
		if (!(result.getItem() instanceof BombItem) || result.getItem() instanceof BombItem.Crude
				|| result.getTag() == null || result.getTag().getBoolean(Explosive.STICKY))
			return false;
		ItemStack sticky = result.copy();
		sticky.getOrCreateTag().putBoolean(Explosive.STICKY, true);
		inventory.setStackInSlot(RESULT, sticky);
		return true;
	}

	@Override
	public Component getDisplayName()
	{
		return getBlockState().getBlock().getName();
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player)
	{
		return new BombBenchMenu(id, playerInventory, this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
	}
}
