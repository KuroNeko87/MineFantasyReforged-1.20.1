/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.item;

import minefantasy.mfr.block.RepairKitBlock;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Repair kit item: stacks to 8 and shows the kit's odds (1.12.2 ItemBlockRepairKit) */
public class RepairKitItem extends MFRBlockItem {

	private final RepairKitBlock kit;

	public RepairKitItem(RepairKitBlock kit, Properties properties)
	{
		super(kit, properties.stacksTo(8), kit.isOrnate() ? MFRRarity.RARE : kit.repairLevel >= 1F ? MFRRarity.UNCOMMON : MFRRarity.COMMON);
		this.kit = kit;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		if (kit.isOrnate())
		{
			tooltip.add(line("attribute.kit.repairRate_normal.name", kit.repairLevel));
			tooltip.add(line("attribute.kit.repairRate_enchant.name", kit.repairLevelEnchanted));
		}
		else
			tooltip.add(line("attribute.kit.repairRate.name", kit.repairLevel));
		tooltip.add(line("attribute.kit.repairChance.name", kit.successRate));
		tooltip.add(line("attribute.kit.breakChance.name", kit.breakChance));
		super.appendHoverText(stack, level, tooltip, flag);
	}

	private static Component line(String key, float value)
	{
		return Component.translatable(key).append(": " + Math.round(value * 100F) + "%").withStyle(ChatFormatting.GRAY);
	}
}
