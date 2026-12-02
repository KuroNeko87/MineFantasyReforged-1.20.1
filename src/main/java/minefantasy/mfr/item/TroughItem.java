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
import minefantasy.mfr.material.MFRRarity;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/** Trough item: "Oak Trough", tinted by its wood, keeps its water (1.12.2 ItemBlockTrough) */
public class TroughItem extends MFRBlockItem implements IMaterialItem {

	public TroughItem(Block block, Properties properties)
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
				wood != CustomMaterialRegistry.NONE ? wood : CustomMaterialRegistry.getMaterial("scrap_wood")));
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		super.appendHoverText(stack, level, tooltip, flag);
		CompoundTag blockEntity = BlockItem.getBlockEntityData(stack);
		if (blockEntity != null && blockEntity.getInt("fill") > 0)
			tooltip.add(Component.translatable("block.minecraft.water").append(": " + blockEntity.getInt("fill"))
					.withStyle(ChatFormatting.AQUA));
	}
}
