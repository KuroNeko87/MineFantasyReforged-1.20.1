/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Metal shears (1.12.2 ItemShearsMFR): vanilla shears that are also the "shears" crafting tool, with the durability,
 * speed and tier of their metal.
 */
public class ShearsToolItem extends ShearsItem implements IToolMFR, IMaterialItem {

	public ShearsToolItem(Properties properties)
	{
		super(properties);
	}

	@Override
	public Tool getToolType(ItemStack stack)
	{
		return Tool.SHEARS;
	}

	@Override
	public int getCrafterTier(ItemStack stack)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return main != CustomMaterialRegistry.NONE ? main.getCrafterTier() : 0;
	}

	@Override
	public float getCrafterEfficiency(ItemStack stack)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		return ToolHelper.applyQuality(stack, main != CustomMaterialRegistry.NONE ? 2F + main.getSharpness() * 2F : 2F);
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		CustomMaterial main = MaterialHelper.getMain(stack);
		int durability = main != CustomMaterialRegistry.NONE ? (int) (main.getDurability() * 100) : super.getMaxDamage(stack);
		return ToolHelper.applyQuality(stack, durability);
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return MaterialHelper.getRarity(stack, MFRRarity.COMMON);
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.METAL_MATERIAL;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (CustomMaterial material : CustomMaterialRegistry.getList(CustomMaterialType.METAL_MATERIAL))
			if (!material.getIngredient().isEmpty())
				output.accept(MaterialHelper.construct(this, material.getName()));
	}

	@Override
	public Component getName(ItemStack stack)
	{
		return MaterialHelper.getLocalisedName(stack, getDescriptionId(stack));
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		ToolHelper.addCrafterLines(stack, tooltip);
		ToolHelper.addCraftLines(stack, tooltip);
	}
}
