/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.archery;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.archery.MFRArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/** Flying MFR arrows and bolts: the vanilla arrow shape with textures/projectile/&lt;item&gt;.png (1.12.2 RenderArrowMF) */
public class MFRArrowRenderer extends ArrowRenderer<MFRArrowEntity> {

	private static final ResourceLocation FALLBACK = MineFantasyReforged.id("textures/projectile/standard_arrow.png");
	private static final Map<ResourceLocation, ResourceLocation> TEXTURES = new HashMap<>();

	public MFRArrowRenderer(EntityRendererProvider.Context context)
	{
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(MFRArrowEntity arrow)
	{
		if (arrow.getArrow().isEmpty())
			return FALLBACK;
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(arrow.getArrow().getItem());
		if (id == null)
			return FALLBACK;
		return TEXTURES.computeIfAbsent(id, key -> new ResourceLocation(key.getNamespace(), "textures/projectile/" + key.getPath() + ".png"));
	}
}
