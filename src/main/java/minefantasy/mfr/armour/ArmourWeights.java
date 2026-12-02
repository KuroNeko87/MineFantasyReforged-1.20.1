/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.armour;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Weight and class of armour that isn't MFR's: vanilla and other mods' (1.12.2 CustomArmourEntry,
 * MineFantasyArmorCustomEntries), from {@code data/<ns>/minefantasyreforged/armour_weights/*.json}:
 * <pre>
 * {"entries": [{"item": "minecraft:iron_helmet", "weight": 18, "class": "medium", "slows": true}]}
 * </pre>
 * "weight" is kg for the piece, "class" light, medium or heavy, "slows" (default true) whether it counts for
 * movement speed. Armour without an entry counts as basic medium armour (12-18 kg a piece).
 */
@Mod.EventBusSubscriber(modid = MineFantasyReforged.MOD_ID)
public final class ArmourWeights {

	public record Entry(float weight, ArmourDesign.WeightClass weightClass, boolean slows) {}

	private static final Gson GSON = new GsonBuilder().create();
	private static Map<Item, Entry> entries = Map.of();

	private ArmourWeights() {}

	@SubscribeEvent
	public static void addReloadListener(AddReloadListenerEvent event)
	{
		event.addListener(new Loader());
	}

	@Nullable
	public static Entry get(ItemStack stack)
	{
		return entries.get(stack.getItem());
	}

	private static final class Loader extends SimpleJsonResourceReloadListener {

		Loader()
		{
			super(GSON, MineFantasyReforged.MOD_ID + "/armour_weights");
		}

		@Override
		protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler)
		{
			Map<Item, Entry> loaded = new HashMap<>();
			files.forEach((id, element) -> {
				try
				{
					JsonObject json = GsonHelper.convertToJsonObject(element, "armour weights");
					for (JsonElement entryElement : GsonHelper.getAsJsonArray(json, "entries"))
					{
						JsonObject entry = GsonHelper.convertToJsonObject(entryElement, "entry");
						ResourceLocation itemId = new ResourceLocation(GsonHelper.getAsString(entry, "item"));
						Item item = ForgeRegistries.ITEMS.getValue(itemId);
						if (item == null || !ForgeRegistries.ITEMS.containsKey(itemId))
							continue;
						loaded.put(item, new Entry(GsonHelper.getAsFloat(entry, "weight"),
								ArmourDesign.WeightClass.byName(GsonHelper.getAsString(entry, "class", "medium")),
								GsonHelper.getAsBoolean(entry, "slows", true)));
					}
				}
				catch (RuntimeException e)
				{
					MineFantasyReforged.LOG.error("Couldn't load armour weights {}: {}", id, e.getMessage());
				}
			});
			entries = loaded;
		}
	}
}
