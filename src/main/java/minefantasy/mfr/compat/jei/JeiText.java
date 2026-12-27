/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.compat.jei;

import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.recipe.GridRecipe;
import minefantasy.mfr.tool.Tool;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Text and tool helpers shared by the categories. Only what the recipes really say is shown. */
final class JeiText {

	static final int COLOR = 0xFF404040;
	static final int LINE = 10;
	private static final Map<Tool, List<ItemStack>> TOOLS = new EnumMap<>(Tool.class);

	private JeiText() {}

	static MutableComponent key(String key, Object... args)
	{
		return Component.translatable("jei.minefantasyreforged." + key, args);
	}

	/** Every registered item of a crafting tool type (hammers, saws, ...), in registry order */
	private static int toolsVersion = -1;

	static List<ItemStack> toolStacks(Tool tool)
	{
		// datapack tool mappings (R3-01) and the material table (MFR-025) change on reload and on joining a server
		int current = minefantasy.mfr.tool.ExternalTools.version() * 31 + minefantasy.mfr.material.CustomMaterialRegistry.version();
		if (toolsVersion != current)
		{
			TOOLS.clear();
			toolsVersion = current;
		}
		return TOOLS.computeIfAbsent(tool, t -> {
			List<ItemStack> list = new ArrayList<>();
			for (Item item : ForgeRegistries.ITEMS)
			{
				ItemStack stack = new ItemStack(item);
				if (ToolHelper.getToolType(stack) == t)
					list.add(stack);
			}
			return list;
		});
	}

	/** "Tool: Hammer (tier 2+)"; tier -1 is any, or the material's for custom material recipes */
	static Component tool(Tool tool, int tier, boolean customMaterial)
	{
		if (tool == Tool.HANDS)
			return key("by_hand");
		if (tier > 0)
			return key("tool_tier", tool.getDisplayName(), tier);
		if (customMaterial && tool.hasTiers())
			return key("tool_material_tier", tool.getDisplayName());
		return key("tool", tool.getDisplayName());
	}

	/** The research line, red with a lock when the player hasn't got it (D4). Null for none. */
	@Nullable
	static Component research(String research)
	{
		if (research == null || research.isEmpty() || research.equalsIgnoreCase("none"))
			return null;
		if (research.equals(GridRecipe.TIER_RESEARCH))
			return key("research_tier");
		Component name = Component.translatable("knowledge." + research);
		if (knows(research))
			return key("research", name);
		return key("research_locked", name).withStyle(ChatFormatting.DARK_RED);
	}

	static boolean knows(String research)
	{
		if (research == null || research.isEmpty() || research.equalsIgnoreCase("none") || research.equals(GridRecipe.TIER_RESEARCH))
			return true;
		Player player = Minecraft.getInstance().player;
		return player == null || player.isCreative() || ResearchLogic.hasUnlocked(player, research);
	}

	@Nullable
	static Component skill(@Nullable Skill skill, int xp)
	{
		if (skill == null)
			return null;
		return xp > 0 ? key("skill_xp", skill.getDisplayName(), xp) : key("skill", skill.getDisplayName());
	}

	/** Lines from the top, shrunk to fit the width when one is too long */
	static void draw(GuiGraphics graphics, List<Component> lines, int x, int y, int width)
	{
		Font font = Minecraft.getInstance().font;
		for (Component line : lines)
		{
			if (line == null)
				continue;
			int w = font.width(line);
			if (w <= width)
				graphics.drawString(font, line, x, y, COLOR, false);
			else
			{
				float scale = (float) width / w;
				graphics.pose().pushPose();
				graphics.pose().translate(x, y + (1 - scale) * 4, 0);
				graphics.pose().scale(scale, scale, 1F);
				graphics.drawString(font, line, 0, 0, COLOR, false);
				graphics.pose().popPose();
			}
			y += LINE;
		}
	}
}
