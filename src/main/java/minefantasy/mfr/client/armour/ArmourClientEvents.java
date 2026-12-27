/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.armour;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.armour.ArmourCalculator;
import minefantasy.mfr.armour.ArmourDesign;
import minefantasy.mfr.armour.MFRArmourItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Armour on the client: the armour bar counts MFR pieces (they give no vanilla armour points), armour tooltips
 * show the weight class and, holding shift, the ratings against cutting, piercing and blunt blows compared with what
 * you wear; weapon tooltips show what their blows are made of (1.12.2 getArmorDisplay, MFREventHandler tooltips).
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID, value = Dist.CLIENT)
public final class ArmourClientEvents {

	private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");

	private ArmourClientEvents() {}

	/** Vanilla's armour bar, with MFR pieces' points added */
	@SubscribeEvent
	public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event)
	{
		if (!event.getOverlay().id().equals(VanillaGuiOverlay.ARMOR_LEVEL.id()))
			return;
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || !(minecraft.gui instanceof ForgeGui gui))
			return;
		int extra = 0;
		for (ItemStack stack : player.getArmorSlots())
			extra += ArmourCalculator.getArmourBarPoints(stack);
		if (extra <= 0)
			return;
		event.setCanceled(true);
		if (minecraft.options.hideGui || !gui.shouldDrawSurvivalElements())
			return;
		gui.setupOverlayRenderState(true, false);
		GuiGraphics graphics = event.getGuiGraphics();
		int width = event.getWindow().getGuiScaledWidth();
		int height = event.getWindow().getGuiScaledHeight();
		int left = width / 2 - 91;
		int top = height - gui.leftHeight;
		int level = player.getArmorValue() + extra;
		for (int i = 1; i < 20; i += 2)
		{
			if (i < level)
				graphics.blit(ICONS, left, top, 34, 9, 9, 9);
			else if (i == level)
				graphics.blit(ICONS, left, top, 25, 9, 9, 9);
			else
				graphics.blit(ICONS, left, top, 16, 9, 9, 9);
			left += 8;
		}
		gui.leftHeight += 10;
	}

	@SubscribeEvent
	public static void onTooltip(ItemTooltipEvent event)
	{
		ItemStack stack = event.getItemStack();
		List<Component> tooltip = event.getToolTip();
		Player player = event.getEntity();
		if (stack.getItem() instanceof ArmorItem armour)
			addArmourLines(stack, armour, player, tooltip);
		if (ArmourCalculator.advancedDamageTypes() && !(stack.getItem() instanceof ArmorItem))
		{
			float[] ratio = ArmourCalculator.getRatioForWeapon(null, stack);
			if (ratio != null)
				addDamageTypes(ratio, tooltip);
		}
	}

	private static void addArmourLines(ItemStack stack, ArmorItem armour, Player player, List<Component> tooltip)
	{
		ArmourDesign.WeightClass weightClass = ArmourCalculator.getWeightClass(stack);
		if (weightClass == null)
			return;
		tooltip.add(Component.empty());
		tooltip.add(Component.translatable("attribute.armour." + weightClass.getName()).withStyle(ChatFormatting.GRAY));
		if (!(stack.getItem() instanceof MFRArmourItem))
			return;
		if (!Screen.hasShiftDown())
		{
			tooltip.add(Component.translatable("info.tooltip.moreinfo", "SHIFT").withStyle(ChatFormatting.DARK_GRAY));
			return;
		}
		ItemStack worn = player != null ? player.getItemBySlot(armour.getEquipmentSlot()) : ItemStack.EMPTY;
		if (ArmourCalculator.advancedDamageTypes())
		{
			tooltip.add(Component.translatable("attribute.armour.protection").withStyle(ChatFormatting.BLUE));
			addRating(stack, worn, ArmourCalculator.CUTTING, tooltip, true);
			addRating(stack, worn, ArmourCalculator.PIERCING, tooltip, true);
			addRating(stack, worn, ArmourCalculator.BLUNT, tooltip, true);
		}
		else
			addRating(stack, worn, ArmourCalculator.CUTTING, tooltip, false);
	}

	/** One rating line, with the difference to the worn piece (1.12.2 addSingleDamageReductionTooltip) */
	private static void addRating(ItemStack stack, ItemStack worn, int type, List<Component> tooltip, boolean advanced)
	{
		int rating = (int) (ArmourCalculator.getDisplayRating(stack, type) * 100F);
		int equipped = worn == stack ? 0 : (int) (ArmourCalculator.getDisplayRating(worn, type) * 100F);
		if (rating <= 0 && equipped <= 0)
			return;
		MutableComponent line = advanced ? Component.translatable("attribute.armour.rating." + type).append(" " + rating)
				: Component.translatable("attribute.armour.protection").append(": " + rating);
		line.withStyle(ChatFormatting.BLUE);
		if (equipped > 0 && rating != equipped)
		{
			int difference = rating - equipped;
			line.append(Component.literal(" (" + (difference > 0 ? "+" : "") + difference + ")")
					.withStyle(difference > 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
		}
		tooltip.add(line);
	}

	/** "Cutting Damage 75%" and so on (1.12.2 displayWeaponTraits) */
	private static void addDamageTypes(float[] ratio, List<Component> tooltip)
	{
		float total = ratio[0] + ratio[1] + ratio[2];
		if (total <= 0)
			return;
		addDamageType(tooltip, (int) (ratio[0] / total * 100F), "cutting");
		addDamageType(tooltip, (int) (ratio[2] / total * 100F), "piercing");
		addDamageType(tooltip, (int) (ratio[1] / total * 100F), "blunt");
	}

	private static void addDamageType(List<Component> tooltip, int percent, String name)
	{
		if (percent <= 0)
			return;
		MutableComponent line = Component.translatable("attribute.weapon." + name);
		if (percent < 100)
			line.append(" " + percent + "%");
		tooltip.add(line.withStyle(ChatFormatting.GRAY));
	}
}
