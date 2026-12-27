/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.mob.DragonBreed;
import minefantasy.mfr.mob.DragonEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

/** Dragons (1.12.2 RenderDragon): the frost, venom and ash breeds have models of their own; bigger with age */
public class DragonRenderer extends MobRenderer<DragonEntity, DragonModel> {

	private final Map<DragonModel.Kind, DragonModel> models = new EnumMap<>(DragonModel.Kind.class);

	public DragonRenderer(EntityRendererProvider.Context context)
	{
		super(context, new DragonModel(context.bakeLayer(DragonModel.Kind.RED.layer), DragonModel.Kind.RED), 2F);
		for (DragonModel.Kind kind : DragonModel.Kind.values())
			models.put(kind, new DragonModel(context.bakeLayer(kind.layer), kind));
	}

	private static DragonModel.Kind kindOf(DragonBreed breed)
	{
		return switch (breed)
		{
			case WHITE -> DragonModel.Kind.FROST;
			case GREEN -> DragonModel.Kind.VENOM;
			case ASH -> DragonModel.Kind.ASH;
			default -> DragonModel.Kind.RED;
		};
	}

	@Override
	public void render(DragonEntity dragon, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light)
	{
		model = models.get(kindOf(dragon.getBreed()));
		super.render(dragon, yaw, partialTick, poseStack, buffers, light);
	}

	@Override
	protected void scale(DragonEntity dragon, PoseStack poseStack, float partialTick)
	{
		float scale = dragon.getScale();
		poseStack.scale(scale, scale, scale);
	}

	@Override
	public ResourceLocation getTextureLocation(DragonEntity dragon)
	{
		return MineFantasyReforged.id("textures/models/monster/dragon/" + dragon.getBreed().getTexture() + ".png");
	}
}
