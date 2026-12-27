/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import com.mojang.blaze3d.systems.RenderSystem;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.knowledge.KnowledgeCategory;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import minefantasy.mfr.knowledge.KnowledgeRegistry;
import minefantasy.mfr.knowledge.PlayerData;
import minefantasy.mfr.knowledge.ResearchLogic;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.SkillProgress;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.network.MFRNetwork;
import minefantasy.mfr.network.ResearchPurchasePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The research tree opened by the research book (1.12.2 GuiKnowledgeMenu): an achievement style map per category,
 * drag to scroll, wheel to zoom, the player's skills on the left, and a purchase dialog for entries that are bought
 * rather than studied.
 */
public class KnowledgeScreen extends Screen {

	private static final ResourceLocation WINDOW = MineFantasyReforged.id("textures/gui/knowledge/knowledge.png");
	private static final ResourceLocation PURCHASE = MineFantasyReforged.id("textures/gui/knowledge/purchase.png");
	private static final ResourceLocation SKILLS = MineFantasyReforged.id("textures/gui/knowledge/skill_list.png");
	private static final ResourceLocation PLANKS = new ResourceLocation("minecraft", "block/oak_planks");

	private static final int WIDTH = 256;
	private static final int HEIGHT = 202;
	private static final int OFFSET_X = 70;
	private static final int VIEW_WIDTH = 224;
	private static final int VIEW_HEIGHT = 155;
	private static final int GRID = 24;
	private static final int BUY_WIDTH = 225;
	private static final int BUY_HEIGHT = 72;
	private static final int SKILL_WIDTH = 143;
	private static final int SKILL_HEIGHT = 156;

	// Remembered while the game runs, like 1.12.2's static fields
	private static KnowledgeCategory category = KnowledgeCategory.BASICS;
	private static double scrollX = Double.NaN;
	private static double scrollY;
	private static float zoom = 1.0F;

	@Nullable
	private KnowledgeEntry hovered;
	@Nullable
	private KnowledgeEntry selected;
	private Button categoryButton;
	private Button purchaseButton;
	private Button cancelButton;

	public KnowledgeScreen()
	{
		super(Component.translatable("gui.information"));
	}

	private int left()
	{
		return (width - WIDTH) / 2 + OFFSET_X;
	}

	private int top()
	{
		return (height - HEIGHT) / 2;
	}

	private Player player()
	{
		return minecraft.player;
	}

	@Override
	protected void init()
	{
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
				.bounds(width / 2 + 24, height / 2 + 101, 150, 20).build());
		categoryButton = addRenderableWidget(Button.builder(category.getTitle(), b -> {
			if (selected == null)
			{
				category = category.next();
				b.setMessage(category.getTitle());
				centre();
			}
		}).bounds((width - WIDTH) / 2 + 24, height / 2 + 101, 125, 20).build());
		int px = left() + (WIDTH - BUY_WIDTH) / 2;
		int py = top() + (HEIGHT - BUY_HEIGHT) / 2;
		purchaseButton = addRenderableWidget(Button.builder(Component.translatable("gui.purchase"), b -> {
			if (selected != null)
				MFRNetwork.sendToServer(new ResearchPurchasePacket(selected.getName()));
			selected = null;
		}).bounds(px + 19, py + 47, 81, 20).build());
		cancelButton = addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> selected = null)
				.bounds(px + 125, py + 47, 81, 20).build());
		if (Double.isNaN(scrollX))
			centre();
		updateButtons();
	}

	private List<KnowledgeEntry> entries()
	{
		return KnowledgeRegistry.getCategory(category);
	}

	/** Centre the view on the entry at 0,0 (or the first one) */
	private void centre()
	{
		KnowledgeEntry focus = null;
		for (KnowledgeEntry entry : entries())
			if (focus == null || (entry.getX() == 0 && entry.getY() == 0))
				focus = entry;
		int x = focus != null ? focus.getX() : 0;
		int y = focus != null ? focus.getY() : 0;
		scrollX = x * GRID + 12 - VIEW_WIDTH * zoom / 2;
		scrollY = y * GRID + 12 - VIEW_HEIGHT * zoom / 2;
		clampScroll();
	}

	private void clampScroll()
	{
		int minX = 0, maxX = 0, minY = 0, maxY = 0;
		for (KnowledgeEntry entry : entries())
		{
			minX = Math.min(minX, entry.getX());
			maxX = Math.max(maxX, entry.getX());
			minY = Math.min(minY, entry.getY());
			maxY = Math.max(maxY, entry.getY());
		}
		double loX = minX * GRID - 112;
		double hiX = Math.max(loX, maxX * GRID + GRID + 112 - VIEW_WIDTH * zoom);
		double loY = minY * GRID - 77;
		double hiY = Math.max(loY, maxY * GRID + GRID + 77 - VIEW_HEIGHT * zoom);
		scrollX = Mth.clamp(scrollX, loX, hiX);
		scrollY = Mth.clamp(scrollY, loY, hiY);
	}

	private void updateButtons()
	{
		boolean dialog = selected != null;
		purchaseButton.visible = dialog;
		cancelButton.visible = dialog;
		purchaseButton.active = dialog && ResearchLogic.hasSkills(player(), selected);
		categoryButton.active = !dialog;
		if (dialog)
		{
			int offset = -19 + 19 * ResearchLogic.getRequirementLines(selected).size();
			int py = top() + (HEIGHT - BUY_HEIGHT) / 2 + 47 + offset;
			purchaseButton.setY(py);
			cancelButton.setY(py);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		updateButtons();
		renderTree(graphics, mouseX, mouseY);
		graphics.blit(WINDOW, left(), top(), 0, 0, WIDTH, HEIGHT);
		graphics.drawString(font, title, left() + 15, top() + 5, 0x404040, false);
		renderSkills(graphics);
		if (selected != null)
			renderPurchase(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		if (selected == null && hovered != null)
			renderEntryTooltip(graphics, hovered, mouseX, mouseY);
	}

	// ------------------------------------------------------------------ tree

	private int nodeX(KnowledgeEntry entry)
	{
		return (int) (entry.getX() * GRID - scrollX);
	}

	private int nodeY(KnowledgeEntry entry)
	{
		return (int) (entry.getY() * GRID - scrollY);
	}

	private void renderTree(GuiGraphics graphics, int mouseX, int mouseY)
	{
		Player player = player();
		int vx = left() + 16;
		int vy = top() + 17;
		graphics.enableScissor(vx, vy, vx + VIEW_WIDTH, vy + VIEW_HEIGHT);
		graphics.pose().pushPose();
		graphics.pose().translate(vx, vy, 0);
		graphics.pose().scale(1F / zoom, 1F / zoom, 1F);

		// Plank background, darker further down (1.12.2 shaded rows the same way)
		TextureAtlasSprite planks = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(PLANKS);
		int startX = (int) Math.floor(scrollX / 16) * 16;
		int startY = (int) Math.floor(scrollY / 16) * 16;
		for (int y = startY; y - scrollY < VIEW_HEIGHT * zoom; y += 16)
		{
			float shade = Mth.clamp(0.6F - (y / 16F + 18) / 25F * 0.3F, 0.15F, 0.6F);
			for (int x = startX; x - scrollX < VIEW_WIDTH * zoom; x += 16)
				graphics.blit((int) (x - scrollX), (int) (y - scrollY), 0, 16, 16, planks, shade, shade, shade, 1F);
		}

		List<KnowledgeEntry> entries = entries();
		// Lines to parents in the same category
		for (KnowledgeEntry entry : entries)
		{
			KnowledgeEntry parent = entry.getParent();
			if (parent == null || parent.getCategory() != category || ResearchLogic.getVisibility(player, entry) > 1)
				continue;
			int x1 = nodeX(entry) + 11, y1 = nodeY(entry) + 11;
			int x2 = nodeX(parent) + 11, y2 = nodeY(parent) + 11;
			int colour = ResearchLogic.check(player, entry) ? 0xFFA0A0A0 : 0xFF000000;
			graphics.hLine(Math.min(x1, x2), Math.max(x1, x2), y1, colour);
			graphics.vLine(x2, Math.min(y1, y2), Math.max(y1, y2), colour);
			if (x1 > x2)
				graphics.blit(WINDOW, x1 - 11 - 7, y1 - 5, 114, 234, 7, 11);
			else if (x1 < x2)
				graphics.blit(WINDOW, x1 + 11, y1 - 5, 107, 234, 7, 11);
			else if (y1 > y2)
				graphics.blit(WINDOW, x1 - 5, y1 - 11 - 7, 96, 234, 11, 7);
			else if (y1 < y2)
				graphics.blit(WINDOW, x1 - 5, y1 + 11, 96, 241, 11, 7);
		}

		// Nodes
		hovered = null;
		double treeMouseX = (mouseX - vx) * zoom + scrollX;
		double treeMouseY = (mouseY - vy) * zoom + scrollY;
		boolean mouseInView = mouseX >= vx && mouseX < vx + VIEW_WIDTH && mouseY >= vy && mouseY < vy + VIEW_HEIGHT;
		for (KnowledgeEntry entry : entries)
		{
			int x = nodeX(entry);
			int y = nodeY(entry);
			if (x < -GRID || y < -GRID || x > VIEW_WIDTH * zoom || y > VIEW_HEIGHT * zoom)
				continue;
			int visibility = ResearchLogic.getVisibility(player, entry);
			float shade;
			float green = 1F;
			if (ResearchLogic.check(player, entry))
				shade = 0.75F;
			else if (ResearchLogic.canUnlock(player, entry))
			{
				shade = 0.5F;
				green = 1F;
			}
			else if (visibility < 2)
				shade = green = 0.3F;
			else if (visibility == 2)
				shade = green = 0.2F;
			else if (visibility == 3)
				shade = green = 0.1F;
			else
				continue;
			if (ResearchLogic.check(player, entry))
				green = shade;
			RenderSystem.enableBlend();
			RenderSystem.setShaderColor(shade, green, shade, 1F);
			int u = entry.isSpecial() ? 26 : entry.isPerk() ? 52 : 0;
			graphics.blit(WINDOW, x - 2, y - 2, u, 202, 26, 26);
			RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
			graphics.renderItem(entry.getIcon(), x + 3, y + 3);
			if (!ResearchLogic.canUnlock(player, entry))
				graphics.fill(x + 3, y + 3, x + 19, y + 19, 300, 0xC0000000);
			if (mouseInView && treeMouseX >= entry.getX() * GRID && treeMouseX <= entry.getX() * GRID + 22
					&& treeMouseY >= entry.getY() * GRID && treeMouseY <= entry.getY() * GRID + 22)
				hovered = entry;
		}
		graphics.pose().popPose();
		graphics.disableScissor();
	}

	// ------------------------------------------------------------------ tooltip

	private Component entryName(KnowledgeEntry entry)
	{
		Player player = player();
		Component name = entry.getTitle();
		if (!ResearchLogic.isEasy(entry) && !ResearchLogic.hasUnlocked(player, entry))
			name = name.copy().append(Component.translatable("research.cluecount",
					PlayerData.get(player).getArtefactCount(entry.getName()), entry.getArtefactCount()));
		return name;
	}

	private void renderEntryTooltip(GuiGraphics graphics, KnowledgeEntry entry, int mouseX, int mouseY)
	{
		Player player = player();
		List<FormattedCharSequence> lines = new ArrayList<>();
		int wrap = 160;
		boolean canUnlock = ResearchLogic.canUnlock(player, entry);
		int visibility = ResearchLogic.getVisibility(player, entry);
		if (!canUnlock)
		{
			if (visibility > 3 || entry.getParent() == null)
				return;
			Component name = visibility == 3 ? Component.translatable("research.unknown") : entryName(entry);
			lines.add(name.copy().withStyle(entry.isSpecial() ? ChatFormatting.GOLD : ChatFormatting.GRAY).getVisualOrderText());
			lines.addAll(font.split(Component.translatable("research.requires", entry.getParent().getTitle())
					.withStyle(ChatFormatting.DARK_RED), wrap));
		}
		else
		{
			lines.add(entryName(entry).copy().withStyle(entry.isSpecial() ? ChatFormatting.YELLOW : ChatFormatting.WHITE).getVisualOrderText());
			String description = entry.getDescription().getString().replace("^", "\n");
			lines.addAll(font.split(Component.literal(description).withStyle(ChatFormatting.GRAY), wrap));
			List<Component> requirements = ResearchLogic.getRequirementLines(entry);
			if (!requirements.isEmpty() && !ResearchLogic.hasUnlocked(player, entry))
			{
				lines.add(FormattedCharSequence.EMPTY);
				for (Component requirement : requirements)
					lines.add(requirement.copy().withStyle(ChatFormatting.GRAY).getVisualOrderText());
			}
			if (ResearchLogic.check(player, entry))
				lines.add(Component.translatable("information.discovered").withStyle(ChatFormatting.AQUA).getVisualOrderText());
			else if (ResearchLogic.isEasy(entry) && ResearchLogic.canPurchase(player, entry))
				lines.add(Component.translatable("information.buy").withStyle(ChatFormatting.AQUA).getVisualOrderText());
		}
		graphics.renderTooltip(font, lines, mouseX, mouseY);
	}

	// ------------------------------------------------------------------ purchase dialog + skills

	private void renderPurchase(GuiGraphics graphics)
	{
		int x = left() + (WIDTH - BUY_WIDTH) / 2;
		int y = top() + (HEIGHT - BUY_HEIGHT) / 2;
		List<Component> requirements = ResearchLogic.getRequirementLines(selected);
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 400);
		graphics.blit(PURCHASE, x, y, 0, 0, BUY_WIDTH, 27);
		for (int i = 0; i < requirements.size(); i++)
			graphics.blit(PURCHASE, x, y + 27 + i * 19, 0, 27, BUY_WIDTH, 19);
		graphics.blit(PURCHASE, x, y + 27 + requirements.size() * 19, 0, 46, BUY_WIDTH, 26);
		graphics.drawString(font, selected.getTitle(), x + 22, y + 12, 0xFFFFFF, false);
		List<Skill> skills = new ArrayList<>(selected.getSkillRequirements().keySet());
		for (int i = 0; i < requirements.size(); i++)
		{
			Skill skill = skills.get(i);
			boolean met = Skills.hasLevel(player(), skill, selected.getSkillRequirements().get(skill));
			graphics.drawString(font, requirements.get(i), x + 20, y + 32 + i * 19, met ? 0xFFFFFF : 0xDC0000, true);
		}
		graphics.pose().popPose();
	}

	private void renderSkills(GuiGraphics graphics)
	{
		int x = left() - SKILL_WIDTH;
		int y = top();
		graphics.blit(SKILLS, x, y, 0, 0, SKILL_WIDTH, SKILL_HEIGHT);
		PlayerData data = PlayerData.get(player());
		Skill[] order = {Skill.ARTISANRY, Skill.CONSTRUCTION, Skill.PROVISIONING, Skill.ENGINEERING, Skill.COMBAT};
		for (int i = 0; i < order.length; i++)
		{
			int sx = x + 20;
			int sy = y + 20 + i * 24;
			SkillProgress progress = data.getSkill(order[i]);
			int max = progress.getXPForLevel();
			float ratio = progress.getLevel() >= Skill.MAX_LEVEL ? 1F : max <= 0 ? 0F : Math.min(1F, progress.getXP() / (float) max);
			graphics.blit(SKILLS, sx + 22, sy + 13, 0, 156, (int) (78F * ratio), 5);
			graphics.drawString(font, order[i].getDisplayName(), sx + 2, sy + 1, 0, false);
			graphics.drawString(font, String.valueOf(progress.getLevel()), sx + 1, sy + 10, 0, false);
		}
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (super.mouseClicked(mouseX, mouseY, button))
			return true;
		if (selected == null && button == 0 && hovered != null)
		{
			Player player = player();
			if (ResearchLogic.check(player, hovered) && !EntryPages.build(hovered).isEmpty())
			{
				minecraft.setScreen(new KnowledgeEntryScreen(this, hovered));
				return true;
			}
			if (ResearchLogic.isEasy(hovered) && ResearchLogic.canPurchase(player, hovered))
			{
				selected = hovered;
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
	{
		if (selected == null && button == 0)
		{
			scrollX -= dragX * zoom;
			scrollY -= dragY * zoom;
			clampScroll();
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta)
	{
		float old = zoom;
		zoom = Mth.clamp(zoom - (float) delta * 0.25F, 1.0F, 3.0F);
		if (zoom != old)
		{
			scrollX -= VIEW_WIDTH * (zoom - old) * 0.5F;
			scrollY -= VIEW_HEIGHT * (zoom - old) * 0.5F;
			clampScroll();
		}
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers)
	{
		if (minecraft.options.keyInventory.matches(keyCode, scanCode))
		{
			onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}
}
