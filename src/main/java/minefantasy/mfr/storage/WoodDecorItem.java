/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.storage;

import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.item.MFRBlockItem;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** A wooden fixture's item: "Oak Tool Rack", one per wood in the creative tab (1.12.2 ItemBlockBase with wood) */
public class WoodDecorItem extends MFRBlockItem implements IMaterialItem {

	public WoodDecorItem(Block block, Properties properties)
	{
		super(block, properties, MFRRarity.COMMON);
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.WOOD_MATERIAL;
	}

	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (CustomMaterial material : CustomMaterialRegistry.getList(CustomMaterialType.WOOD_MATERIAL))
			output.accept(MaterialHelper.construct(this, material.getName()));
	}

	@Override
	public Component getName(ItemStack stack)
	{
		CustomMaterial wood = MaterialHelper.getMain(stack);
		return Component.translatable(getDescriptionId(stack), MaterialHelper.getMaterialName(
				wood != CustomMaterialRegistry.NONE ? wood : CustomMaterialRegistry.getMaterial(WoodDecorBlockEntity.SCRAP_WOOD)));
	}
}
