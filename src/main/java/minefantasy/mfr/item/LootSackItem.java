/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.item;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Common, valuable and exquisite loot sacks (1.12.2 ItemLootSack), dropped by dragons and minotaurs: right-click to
 * open one into the loot table minefantasyreforged:loot_sack/common, valuable or exquisite.
 */
public class LootSackItem extends MFRItem {

	private static final String[] TABLES = {"common", "valuable", "exquisite"};

	private final ResourceLocation table;

	public LootSackItem(Properties properties, int tier)
	{
		super(properties, tier == 0 ? MFRRarity.COMMON : tier == 1 ? MFRRarity.UNCOMMON : MFRRarity.EPIC);
		this.table = MineFantasyReforged.id("loot_sack/" + TABLES[Math.max(0, Math.min(2, tier))]);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		player.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 1F, 1.5F);
		if (level instanceof ServerLevel server)
		{
			LootTable loot = server.getServer().getLootData().getLootTable(table);
			LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, player.position())
					.withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
			for (ItemStack drop : loot.getRandomItems(params))
				minefantasy.mfr.util.ItemUtil.giveOrDrop(player, drop);
			if (!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
