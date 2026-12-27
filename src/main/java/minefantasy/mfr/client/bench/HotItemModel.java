/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.heating.Heatable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * A hot item shows the model of the item inside it (1.12.2 drew it with a custom renderer). The heat glow is the item
 * colour of hot_item, applied on top of the inner item's own colours.
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HotItemModel {

	private HotItemModel() {}

	@SubscribeEvent
	public static void modifyBakingResult(ModelEvent.ModifyBakingResult event)
	{
		ModelResourceLocation id = new ModelResourceLocation(MineFantasyReforged.id("hot_item"), "inventory");
		BakedModel original = event.getModels().get(id);
		if (original != null)
			event.getModels().put(id, new Wrapper(original));
	}

	/** Heat colour times the inner item's colour for the same layer */
	public static int getColour(ItemStack hot, int tint)
	{
		int heat = Heatable.getHeatColour(hot);
		ItemStack inside = Heatable.getContents(hot);
		int own = inside.isEmpty() ? -1 : Minecraft.getInstance().getItemColors().getColor(inside, tint);
		if (own == -1)
			return heat;
		int r = (heat >> 16 & 255) * (own >> 16 & 255) / 255;
		int g = (heat >> 8 & 255) * (own >> 8 & 255) / 255;
		int b = (heat & 255) * (own & 255) / 255;
		return (r << 16) | (g << 8) | b;
	}

	private static final class Wrapper extends BakedModelWrapper<BakedModel> {

		private final ItemOverrides overrides = new ItemOverrides() {
			@Nullable
			@Override
			public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed)
			{
				ItemStack inside = Heatable.getContents(stack);
				if (inside.isEmpty())
					return originalModel;
				return Minecraft.getInstance().getItemRenderer().getModel(inside, level, entity, seed);
			}
		};

		Wrapper(BakedModel original)
		{
			super(original);
		}

		@Override
		public ItemOverrides getOverrides()
		{
			return overrides;
		}
	}
}
