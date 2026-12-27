/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.TanningRackBlockEntity;
import minefantasy.mfr.init.MFRBlocks;
import minefantasy.mfr.init.MFRRecipes;
import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.material.MaterialHelper;
import minefantasy.mfr.recipe.TannerRecipe;
import minefantasy.mfr.tool.IToolMFR;
import minefantasy.mfr.tool.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Workstation flows against the 1.12.2 rules. Tanning (TileEntityTanningRack.interact, v0.3.9): the hung item needs the
 * recipe's tool type at the recipe's tier or better; every stroke damages the tool by 1 and adds the tool's crafter
 * efficiency to the progress; the result replaces the input when progress reaches the recipe time; other tools do
 * nothing. The 1.12.2 swing penalty (swingProgress) does not apply to a right click by a player at rest, so plain
 * strokes are comparable.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkstationTests {

	private WorkstationTests() {}

	@GameTest(template = "empty")
	public static void tanningFlow(GameTestHelper helper)
	{
		ServerPlayer player = Gt.serverPlayer(helper);
		List<String> problems = new ArrayList<>();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
		try
		{
			run(helper, player, pos, problems);
		}
		finally
		{
			helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			Gt.remove(player);
		}
		Gt.check(helper, "tanningFlow", problems, "strokes, tool wear, wrong tool, save/reload mid-work, result");
	}

	private static void run(GameTestHelper helper, ServerPlayer player, BlockPos pos, List<String> problems)
	{
		// the refined rack: the basic one may break at random when a job finishes (1.12.2 too)
		helper.getLevel().setBlockAndUpdate(pos, MFRBlocks.TANNER_REFINED.get().defaultBlockState());
		if (!(helper.getLevel().getBlockEntity(pos) instanceof TanningRackBlockEntity rack))
		{
			problems.add("no tanning rack block entity");
			return;
		}
		TannerRecipe recipe = null;
		ItemStack tool = ItemStack.EMPTY;
		for (TannerRecipe candidate : helper.getLevel().getRecipeManager().getAllRecipesFor(MFRRecipes.TANNER.get()))
		{
			ItemStack found = findTool(candidate.getTool(), candidate.getToolTier(), true);
			if (!found.isEmpty() && candidate.getIngredients().get(0).getItems().length > 0)
			{
				recipe = candidate;
				tool = found;
				break;
			}
		}
		if (recipe == null)
		{
			problems.add("no tanner recipe with a usable MineFantasy tool");
			return;
		}
		if (!recipe.getResearch().isEmpty())
			rack.setKnownResearch(Set.of(recipe.getResearch()));
		ItemStack input = recipe.getIngredients().get(0).getItems()[0].copyWithCount(1);
		rack.getInventory().setStackInSlot(0, input.copy());
		float efficiency = ToolHelper.getCrafterEfficiency(tool);
		int strokes = (int) Math.ceil(recipe.getTime() / efficiency);
		String what = recipe.getId() + " (time " + recipe.getTime() + ", " + recipe.getTool() + " tier " + recipe.getToolTier()
				+ ", efficiency " + efficiency + ", " + strokes + " strokes)";

		// a tool of another type does nothing
		ItemStack wrong = findOtherTool(recipe.getTool());
		if (!wrong.isEmpty())
		{
			player.setItemInHand(InteractionHand.MAIN_HAND, wrong);
			rack.interact(player, false);
			if (rack.getProgress() != 0F || !ItemStack.isSameItemSameTags(rack.getHung(), input))
				problems.add("a " + ToolHelper.getToolType(wrong) + " changed the work on " + what);
		}

		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		for (int i = 0; i < strokes - 1; i++)
			rack.interact(player, false);
		if (!ItemStack.isSameItemSameTags(rack.getHung(), input))
			problems.add("finished early after " + (strokes - 1) + " strokes: " + what);
		if (!Gt.near(rack.getProgress(), (strokes - 1) * efficiency))
			problems.add("progress " + rack.getProgress() + " after " + (strokes - 1) + " strokes, expected " + (strokes - 1) * efficiency);
		if (player.getMainHandItem().isDamageableItem() && player.getMainHandItem().getDamageValue() != strokes - 1)
			problems.add("tool damage " + player.getMainHandItem().getDamageValue() + " after " + (strokes - 1) + " strokes");

		// save and reload in the middle of the work
		CompoundTag saved = rack.saveWithFullMetadata();
		BlockEntity reloaded = BlockEntity.loadStatic(pos, rack.getBlockState(), saved);
		if (!(reloaded instanceof TanningRackBlockEntity copy) || copy.getProgress() != rack.getProgress()
				|| !ItemStack.isSameItemSameTags(copy.getHung(), rack.getHung()))
			problems.add("progress or hung item lost through save/reload");

		if (strokes > 0)
			rack.interact(player, false);
		ItemStack expected = recipe.getResult();
		if (!ItemStack.isSameItemSameTags(rack.getHung(), expected) || rack.getHung().getCount() != expected.getCount())
			problems.add("after " + strokes + " strokes the rack holds " + rack.getHung() + ", expected " + expected + ": " + what);
	}

	/** A MineFantasy tool of the type, made of steel when it takes a material; tier at least (or below) the value */
	private static ItemStack findTool(minefantasy.mfr.tool.Tool type, int tier, boolean atLeast)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (!(item instanceof IToolMFR))
				continue;
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			if (ToolHelper.getToolType(stack) == type && ToolHelper.getCrafterEfficiency(stack) > 0F
					&& (atLeast ? ToolHelper.getCrafterTier(stack) >= tier : ToolHelper.getCrafterTier(stack) < tier))
				return stack;
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack findOtherTool(minefantasy.mfr.tool.Tool type)
	{
		for (Item item : ForgeRegistries.ITEMS)
		{
			if (!(item instanceof IToolMFR))
				continue;
			ItemStack stack = item instanceof IMaterialItem ? MaterialHelper.construct(item, "steel") : new ItemStack(item);
			minefantasy.mfr.tool.Tool other = ToolHelper.getToolType(stack);
			if (other != type && other != minefantasy.mfr.tool.Tool.OTHER && other != minefantasy.mfr.tool.Tool.HANDS)
				return stack;
		}
		return ItemStack.EMPTY;
	}
}
