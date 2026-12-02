/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.client.bench.BigFurnaceRenderer;
import minefantasy.mfr.client.bench.QuernRenderer;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Items for blocks drawn by a block entity renderer: the big furnaces and the quern */
public class RenderedBlockItem extends MFRBlockItem {

	private final boolean quern;

	public RenderedBlockItem(Block block, Properties properties, boolean quern)
	{
		super(block, properties, MFRRarity.COMMON);
		this.quern = quern;
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer)
	{
		consumer.accept(new IClientItemExtensions() {
			private BlockEntityWithoutLevelRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer()
			{
				if (renderer == null)
					renderer = quern ? new QuernRenderer.Item() : new BigFurnaceRenderer.Item();
				return renderer;
			}
		});
	}
}
