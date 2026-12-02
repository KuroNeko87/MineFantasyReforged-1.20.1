/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.blockentity;

import minefantasy.mfr.init.MFRBlockEntities;
import minefantasy.mfr.init.MFRItems;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Artefacts;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.menu.ResearchBenchMenu;
import minefantasy.mfr.network.MFRNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.List;

/** Research bench logic (1.12.2 TileEntityResearchBench) */
public class ResearchBenchBlockEntity extends BlockEntity implements MenuProvider {

	/** progress is stored x100 in the menu data (ContainerData only holds ints) */
	public static final int DATA_SCALE = 100;

	private final ItemStackHandler inventory = new ItemStackHandler(1) {
		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return Artefacts.isArtefact(stack);
		}

		@Override
		protected void onContentsChanged(int slot)
		{
			progress = 0;
			maxProgress = 0;
			setChanged();
		}
	};
	private final LazyOptional<ItemStackHandler> inventoryCap = LazyOptional.of(() -> inventory);

	private float progress;
	private float maxProgress;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index)
		{
			return (int) ((index == 0 ? progress : maxProgress) * DATA_SCALE);
		}

		@Override
		public void set(int index, int value)
		{
			if (index == 0)
				progress = value / (float) DATA_SCALE;
			else
				maxProgress = value / (float) DATA_SCALE;
		}

		@Override
		public int getCount()
		{
			return 2;
		}
	};

	public ResearchBenchBlockEntity(BlockPos pos, BlockState state)
	{
		super(MFRBlockEntities.RESEARCH_BENCH.get(), pos, state);
	}

	public ItemStackHandler getInventory()
	{
		return inventory;
	}

	/**
	 * One study click. Returns false when there is nothing to study, so the block opens the bench instead.
	 */
	public boolean study(ServerPlayer player)
	{
		ItemStack stack = inventory.getStackInSlot(0);
		List<KnowledgeEntry> research = Artefacts.getResearch(stack);
		if (research.isEmpty())
		{
			if (!stack.isEmpty())
				player.sendSystemMessage(Component.translatable("research.null"));
			progress = 0;
			return !stack.isEmpty();
		}
		int result = canResearch(player, research, stack);
		if (result == -1)
		{
			player.sendSystemMessage(Component.translatable("research.noskill"));
			return true;
		}
		if (result == -2)
		{
			player.sendSystemMessage(Component.translatable("research.noresearch"));
			return true;
		}
		if (result == 0)
		{
			player.sendSystemMessage(Component.translatable("research.null"));
			progress = 0;
			return true;
		}
		maxProgress = Artefacts.getStudyTime(stack);
		addProgress(player);
		if (progress >= maxProgress)
		{
			addResearch(player, research, stack);
			progress = 0;
		}
		setChanged();
		return true;
	}

	private static String itemId(ItemStack stack)
	{
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** 1: something to learn, -1: needs skill, -2: needs the parent research, 0: nothing */
	private static int canResearch(Player player, List<KnowledgeEntry> research, ItemStack stack)
	{
		int result = 0;
		PlayerData data = PlayerData.get(player);
		for (KnowledgeEntry entry : research)
		{
			if (data.usedArtefact(entry.getName(), itemId(stack)))
				continue;
			boolean skills = ResearchLogic.hasSkills(player, entry);
			if (ResearchLogic.canPurchase(player, entry) && skills)
				return 1;
			if (!ResearchLogic.hasUnlocked(player, entry))
				result = skills ? -2 : -1;
		}
		return result;
	}

	private void addResearch(ServerPlayer player, List<KnowledgeEntry> research, ItemStack stack)
	{
		PlayerData data = PlayerData.get(player);
		for (KnowledgeEntry entry : research)
		{
			if (data.usedArtefact(entry.getName(), itemId(stack)) || !ResearchLogic.canPurchase(player, entry)
					|| !ResearchLogic.hasSkills(player, entry))
				continue;
			int count = data.addArtefact(entry.getName(), itemId(stack));
			boolean finished = count >= entry.getArtefactCount();
			if (finished)
				ResearchLogic.unlock(player, entry);
			MFRNetwork.syncPlayerData(player);
			level.playSound(null, worldPosition, MFRSounds.UPDATE_RESEARCH.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
			player.sendSystemMessage(finished
					? Component.translatable("research.finishResearch", entry.getTitle())
					: Component.translatable("research.addArtefact", entry.getTitle(), count, entry.getArtefactCount()));
			return;
		}
	}

	private void addProgress(ServerPlayer player)
	{
		ItemStack held = player.getMainHandItem();
		if (held.is(MFRItems.TALISMAN_LESSER.get()) || held.is(MFRItems.TALISMAN_GREATER.get()))
		{
			progress = maxProgress;
			if (!player.getAbilities().instabuild && held.is(MFRItems.TALISMAN_LESSER.get()))
				held.shrink(1);
			return;
		}
		float efficiency = 1.0F;
		float swing = player.getAttackAnim(1.0F);
		if (swing > 0)
			efficiency *= Math.max(0F, 1.0F - swing);
		level.playSound(null, worldPosition, MFRSounds.FLIP_PAGE.get(), SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.4F + 0.8F);
		progress += efficiency * getEnvironmentBoost();
	}

	/** +10% per bookshelf within 8 blocks */
	private float getEnvironmentBoost()
	{
		int books = 0;
		for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-8, -8, -8), worldPosition.offset(8, 8, 8)))
		{
			BlockState state = level.getBlockState(pos);
			if (state.is(Blocks.BOOKSHELF) || state.is(Tags.Blocks.BOOKSHELVES))
				books++;
		}
		return 1.0F + (0.1F * books);
	}

	@Override
	public Component getDisplayName()
	{
		return Component.translatable("block.minefantasyreforged.research_bench");
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player)
	{
		return new ResearchBenchMenu(id, inventory, this, data);
	}

	@Override
	protected void saveAdditional(CompoundTag tag)
	{
		super.saveAdditional(tag);
		tag.put("inventory", inventory.serializeNBT());
		tag.putFloat("progress", progress);
		tag.putFloat("max_progress", maxProgress);
	}

	@Override
	public void load(CompoundTag tag)
	{
		super.load(tag);
		inventory.deserializeNBT(tag.getCompound("inventory"));
		progress = tag.getFloat("progress");
		maxProgress = tag.getFloat("max_progress");
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
	{
		if (capability == ForgeCapabilities.ITEM_HANDLER)
			return inventoryCap.cast();
		return super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps()
	{
		super.invalidateCaps();
		inventoryCap.invalidate();
	}
}
