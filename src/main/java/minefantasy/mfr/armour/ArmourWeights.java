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
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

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
		event.addListener(new Loader(event.getConditionContext()));
	}

	/**
	 * Clients need the weights too (tooltips, the client half of movement and dodging): sent on join and after every
	 * reload, like the smithing data (R3-03). In singleplayer the client receives an equal copy of the same map.
	 */
	@SubscribeEvent
	public static void onDatapackSync(OnDatapackSyncEvent event)
	{
		SyncPacket packet = new SyncPacket(entries);
		if (event.getPlayer() != null)
			minefantasy.mfr.network.MFRNetwork.sendTo(event.getPlayer(), packet);
		else
			for (net.minecraft.server.level.ServerPlayer player : event.getPlayerList().getPlayers())
				minefantasy.mfr.network.MFRNetwork.sendTo(player, packet);
	}

	/** The server's armour weights, replacing the client's (registered with consumerMainThread) */
	public record SyncPacket(Map<Item, Entry> weights) {

		public void encode(net.minecraft.network.FriendlyByteBuf buf)
		{
			buf.writeVarInt(weights.size());
			weights.forEach((item, entry) -> {
				buf.writeRegistryIdUnsafe(ForgeRegistries.ITEMS, item);
				buf.writeFloat(entry.weight());
				buf.writeEnum(entry.weightClass());
				buf.writeBoolean(entry.slows());
			});
		}

		public static SyncPacket decode(net.minecraft.network.FriendlyByteBuf buf)
		{
			int size = buf.readVarInt();
			Map<Item, Entry> weights = new HashMap<>();
			for (int i = 0; i < size; i++)
			{
				Item item = buf.readRegistryIdUnsafe(ForgeRegistries.ITEMS);
				weights.put(item, new Entry(buf.readFloat(), buf.readEnum(ArmourDesign.WeightClass.class), buf.readBoolean()));
			}
			return new SyncPacket(weights);
		}

		public void handle(Supplier<NetworkEvent.Context> context)
		{
			entries = Map.copyOf(weights);
			context.get().setPacketHandled(true);
		}
	}

	@Nullable
	public static Entry get(ItemStack stack)
	{
		return entries.get(stack.getItem());
	}

	/** Files in precedence order; a later file's entry for the same item wins (R5-01, DataPrecedence) */
	private static final class Loader extends minefantasy.mfr.data.DataPrecedence.Listener {

		Loader(net.minecraftforge.common.crafting.conditions.ICondition.IContext context)
		{
			super(MineFantasyReforged.MOD_ID + "/armour_weights", context);
		}

		@Override
		protected void apply(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files)
		{
			entries = parse(files, true);
		}
	}

	/** Builds the weight map from files in precedence order (also used by the GameTests) */
	public static Map<Item, Entry> parse(List<minefantasy.mfr.data.DataPrecedence.SourcedJson> files, boolean report)
	{
		minefantasy.mfr.data.DataPrecedence.Keyed<Item, Entry> loaded = new minefantasy.mfr.data.DataPrecedence.Keyed<>("armour_weights",
				item -> String.valueOf(ForgeRegistries.ITEMS.getKey(item)));
		for (minefantasy.mfr.data.DataPrecedence.SourcedJson file : files)
		{
			try
			{
				JsonObject json = GsonHelper.convertToJsonObject(file.json(), "armour weights");
				for (JsonElement entryElement : GsonHelper.getAsJsonArray(json, "entries"))
				{
					JsonObject entry = GsonHelper.convertToJsonObject(entryElement, "entry");
					ResourceLocation itemId = new ResourceLocation(GsonHelper.getAsString(entry, "item"));
					if (!ForgeRegistries.ITEMS.containsKey(itemId))
						continue;
					loaded.put(ForgeRegistries.ITEMS.getValue(itemId), new Entry(GsonHelper.getAsFloat(entry, "weight"),
							ArmourDesign.WeightClass.byName(GsonHelper.getAsString(entry, "class", "medium")),
							GsonHelper.getAsBoolean(entry, "slows", true)), file.source());
				}
			}
			catch (RuntimeException e)
			{
				MineFantasyReforged.LOG.error("Couldn't load armour weights {}: {}", file.source(), e.getMessage());
			}
		}
		return loaded.build(report);
	}
}
