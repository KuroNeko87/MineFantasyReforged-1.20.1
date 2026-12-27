/*=============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - GameTests (development only, never in the release jar)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.gametest;

import io.netty.buffer.Unpooled;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Round trips that a dedicated server and its clients depend on: every MineFantasy recipe through its network
 * serializer (what the server sends on login and /reload) and every MineFantasy block entity through save and load
 * (what the world file keeps). R3 checked both statically (docs/audits/R3_AUDIT.md); these run the real code.
 */
@GameTestHolder(MineFantasyReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public class RoundTripTests {

	/** toNetwork -> fromNetwork consumes exactly what was written, and writing the copy gives the same bytes */
	@GameTest(template = "empty")
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void recipeNetworkRoundTrip(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		int checked = 0;
		for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes())
		{
			RecipeSerializer serializer = recipe.getSerializer();
			ResourceLocation key = ForgeRegistries.RECIPE_SERIALIZERS.getKey(serializer);
			if (key == null || !key.getNamespace().equals(MineFantasyReforged.MOD_ID))
				continue;
			checked++;
			try
			{
				FriendlyByteBuf first = new FriendlyByteBuf(Unpooled.buffer());
				serializer.toNetwork(first, recipe);
				byte[] written = Arrays.copyOf(first.array(), first.writerIndex());
				Recipe<?> copy = serializer.fromNetwork(recipe.getId(), first);
				if (first.readableBytes() != 0)
				{
					problems.add(recipe.getId() + ": " + first.readableBytes() + " bytes left unread");
					continue;
				}
				FriendlyByteBuf second = new FriendlyByteBuf(Unpooled.buffer());
				serializer.toNetwork(second, copy);
				byte[] rewritten = Arrays.copyOf(second.array(), second.writerIndex());
				if (!Arrays.equals(written, rewritten))
					problems.add(recipe.getId() + ": copy serializes differently (" + written.length + " vs " + rewritten.length + " bytes)");
			}
			catch (RuntimeException e)
			{
				problems.add(recipe.getId() + ": " + e);
			}
		}
		if (checked == 0)
			problems.add("no MineFantasy recipes found");
		Gt.check(helper, "recipe network round trip", problems, checked + " recipes");
	}

	/** Every MineFantasy block entity (with an item in its first slot when it has an item handler) saves, loads and saves the same */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void blockEntitySaveLoad(GameTestHelper helper)
	{
		List<String> problems = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
		int checked = 0;
		for (Block block : ForgeRegistries.BLOCKS.getValues())
		{
			ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
			if (id == null || !id.getNamespace().equals(MineFantasyReforged.MOD_ID) || !(block instanceof EntityBlock))
				continue;
			BlockState state = block.defaultBlockState();
			try
			{
				level.setBlock(pos, state, Block.UPDATE_CLIENTS);
				BlockEntity original = level.getBlockEntity(pos);
				if (original == null)
					continue;
				checked++;
				original.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
					if (handler.getSlots() > 0)
						handler.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
				});
				CompoundTag saved = original.saveWithFullMetadata();
				BlockEntity loaded = original.getType().create(pos, state);
				if (loaded == null)
				{
					problems.add(id + ": type creates no block entity");
					continue;
				}
				loaded.setLevel(level);
				loaded.load(saved);
				CompoundTag resaved = loaded.saveWithFullMetadata();
				if (!saved.equals(resaved))
					problems.add(id + ": saved " + saved + " but reloaded " + resaved);
			}
			catch (RuntimeException e)
			{
				problems.add(id + ": " + e);
			}
			finally
			{
				level.removeBlockEntity(pos);
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		if (checked == 0)
			problems.add("no MineFantasy block entities found");
		Gt.check(helper, "block entity save/load", problems, checked + " block entities");
	}
}
