/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Bars, plates, meshes, hunks, arrowheads, timber... (1.12.2 ItemComponentMFR.setCustom / ItemMetalComponent /
 * ItemWoodComponent). One item for every material; the name is "%1$s Bar" with the material filled in, and the
 * tooltip shows tier, weight and workable temperature.
 */
public class MaterialComponentItem extends MFRItem implements IMaterialItem {

	private final CustomMaterialType materialType;
	/** Units of material in the item: weight = density x units */
	private final float units;

	public MaterialComponentItem(Properties properties, CustomMaterialType materialType, float units)
	{
		super(properties);
		this.materialType = materialType;
		this.units = units;
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return materialType;
	}

	public float getUnits()
	{
		return units;
	}

	public CustomMaterial getBase(ItemStack stack)
	{
		return MaterialHelper.getMain(stack);
	}

	public float getWeightInKg(ItemStack stack)
	{
		CustomMaterial base = getBase(stack);
		return base != CustomMaterialRegistry.NONE ? base.getDensity() * units : units;
	}

	public ItemStack create(String material, int count)
	{
		ItemStack stack = new ItemStack(this, count);
		return MaterialHelper.setMaterial(stack, MaterialHelper.SLOT_MAIN, material);
	}

	public ItemStack create(CustomMaterial material)
	{
		return create(material.getName(), 1);
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (CustomMaterial material : CustomMaterialRegistry.getList(materialType))
			output.accept(create(material));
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
		MaterialHelper.addComponentLines(tooltip, getBase(stack), units);
	}
}
