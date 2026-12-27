/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.client.mob;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.mob.HoundEntity;
import minefantasy.mfr.mob.MinotaurBreed;
import minefantasy.mfr.mob.MinotaurEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

/** Renderers of the minotaur (holding its weapon) and the hound (1.12.2 RenderMinotaur, RenderHound) */
public final class MobRenderers {

	private MobRenderers() {}

	public static class Minotaur extends MobRenderer<MinotaurEntity, MinotaurModel> {

		public Minotaur(EntityRendererProvider.Context context)
		{
			super(context, new MinotaurModel(context.bakeLayer(MinotaurModel.LAYER)), 1F);
			addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
		}

		@Override
		public ResourceLocation getTextureLocation(MinotaurEntity mino)
		{
			return MineFantasyReforged.id("textures/models/monster/minotaur/"
					+ MinotaurBreed.getTexture(mino.getSpecies(), mino.getTier(), mino.isBloodied()) + ".png");
		}
	}

	public static class Hound extends MobRenderer<HoundEntity, HoundModel> {

		private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/models/animal/hound/hound.png");

		public Hound(EntityRendererProvider.Context context)
		{
			super(context, new HoundModel(context.bakeLayer(HoundModel.LAYER)), 0.5F);
		}

		@Override
		public ResourceLocation getTextureLocation(HoundEntity hound)
		{
			return TEXTURE;
		}
	}
}
