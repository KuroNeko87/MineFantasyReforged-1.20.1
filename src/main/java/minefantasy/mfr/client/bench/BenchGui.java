/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.tool.Tool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Tool requirement icons and their tooltip text (1.12.2 GuiHelper.renderToolIcon / getToolTypeIcon) */
public final class BenchGui {

	public static final ResourceLocation ICONS = MineFantasyReforged.id("textures/gui/icons.png");
	public static final ResourceLocation HUD = MineFantasyReforged.id("textures/gui/hud_overlay.png");

	private BenchGui() {}

	/** Column of a tool (or "anvil"/"carpenter" bench) icon in icons.png; benches are on the next row */
	private static int[] iconFor(String type)
	{
		return switch (type)
		{
			case "knife" -> new int[] {20, 0};
			case "saw" -> new int[] {40, 0};
			case "mallet" -> new int[] {60, 0};
			case "needle" -> new int[] {80, 0};
			case "hammer" -> new int[] {100, 0};
			case "heavy_hammer" -> new int[] {120, 0};
			case "spoon" -> new int[] {140, 0};
			case "shears" -> new int[] {160, 0};
			case "spanner" -> new int[] {180, 0};
			case "brush" -> new int[] {220, 0};
			case "anvil" -> new int[] {0, 40};
			case "carpenter" -> new int[] {20, 40};
			case "tanner" -> new int[] {40, 40};
			case "kitchen_bench" -> new int[] {60, 40};
			default -> new int[] {0, 0};
		};
	}

	/** A 20x20 button with the tool icon and the tier; red when the player's tool or the bench isn't good enough */
	public static void drawToolIcon(GuiGraphics graphics, String type, int tier, int x, int y, boolean available)
	{
		if (!available)
			graphics.setColor(1F, 0.3F, 0.3F, 1F);
		int[] icon = iconFor(type);
		graphics.blit(ICONS, x, y, 0, 0, 20, 20);
		graphics.blit(ICONS, x, y, icon[0], icon[1] + 20, 20, 20);
		graphics.setColor(1F, 1F, 1F, 1F);
		if (tier > -1)
			graphics.drawString(Minecraft.getInstance().font, String.valueOf(tier), x + 4, y + 10, 0xFFFFFF, true);
	}

	/** "Hammer, Tier 2" */
	public static Component requirement(Component name, int tier)
	{
		return name.copy().append(", ").append(tier > -1
				? Component.translatable("attribute.mfcrafttier.name").append(" " + tier)
				: Component.translatable("attribute.nomfcrafttier.name"));
	}

	public static Component toolName(Tool tool)
	{
		return tool.getDisplayName();
	}
}
