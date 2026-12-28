/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.compat.ponder.MFRPonderScenes;
import net.createmod.ponder.api.registration.StoryBoardEntry;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.GZIPInputStream;

/**
 * Ponder scene probe for the scripted client (RP.4: PC-1 on the client, PF-1, PF-2, PF-4 at run time). Only touched
 * when Ponder is loaded, so the harness still runs without it. In a world (Ponder builds scenes in a level copy):
 * <ul>
 * <li>MineFantasy's storyboards are registered, one schematic each, as many as MFRPonderScenes.SCENE_COUNT;</li>
 * <li>each schematic is found and readable, every palette block exists and every property it sets is one the block
 * really has with a valid value;</li>
 * <li>each scene compiles and plays to its end, ticked without the UI, without throwing;</li>
 * <li>each scene's title and first text resolve from the language file.</li>
 * </ul>
 */
final class HarnessPonder {

	/** Upper bound for one scene's playback; the longest is about 1300 ticks */
	private static final int MAX_TICKS = 20 * 60 * 3;

	private HarnessPonder() {}

	static List<String> check(StringBuilder summary)
	{
		List<String> problems = new ArrayList<>();
		Map<ResourceLocation, StoryBoardEntry> boards = new LinkedHashMap<>();
		int registrations = 0;
		for (Map.Entry<ResourceLocation, StoryBoardEntry> entry : PonderIndex.getSceneAccess().getRegisteredEntries())
		{
			StoryBoardEntry board = entry.getValue();
			if (!MineFantasyReforged.MOD_ID.equals(board.getNamespace()))
				continue;
			registrations++;
			boards.putIfAbsent(board.getSchematicLocation(), board);
		}
		if (boards.size() != MFRPonderScenes.SCENE_COUNT)
			problems.add(boards.size() + " storyboards registered, MFRPonderScenes.SCENE_COUNT is " + MFRPonderScenes.SCENE_COUNT);

		int played = 0;
		for (StoryBoardEntry board : boards.values())
		{
			ResourceLocation id = board.getSchematicLocation();
			problems.addAll(checkSchematic(id));
			try
			{
				List<PonderScene> scenes = PonderIndex.getSceneAccess().compile(List.of(board));
				if (scenes.size() != 1)
				{
					problems.add(id + ": compiled into " + scenes.size() + " scenes");
					continue;
				}
				PonderScene scene = scenes.get(0);
				int ticks = 0;
				while (!scene.isFinished() && ticks < MAX_TICKS)
				{
					scene.tick();
					ticks++;
				}
				if (!scene.isFinished())
					problems.add(id + ": still playing after " + MAX_TICKS + " ticks");
				else
					played++;
				String prefix = id.getNamespace() + ".ponder." + scene.getId().getPath() + ".";
				if (!Language.getInstance().has(prefix + "header"))
					problems.add(id + ": no language entry " + prefix + "header");
				if (!Language.getInstance().has(prefix + "text_1"))
					problems.add(id + ": no language entry " + prefix + "text_1");
			}
			catch (Throwable t)
			{
				problems.add(id + ": threw " + t);
			}
		}
		summary.append(boards.size()).append(" storyboards (").append(registrations).append(" item registrations), ")
				.append(played).append(" played to the end");
		return problems;
	}

	/** The schematic as Ponder reads it: present, readable, real blocks, real properties with valid values */
	private static List<String> checkSchematic(ResourceLocation id)
	{
		List<String> problems = new ArrayList<>();
		ResourceLocation file = new ResourceLocation(id.getNamespace(), "ponder/" + id.getPath() + ".nbt");
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
		if (resource.isEmpty())
			return List.of(id + ": schematic " + file + " missing");
		CompoundTag nbt;
		try (InputStream in = resource.get().open())
		{
			nbt = NbtIo.read(new DataInputStream(new GZIPInputStream(in)), new NbtAccounter(0x2000000L));
		}
		catch (Exception e)
		{
			return List.of(id + ": schematic " + file + " unreadable: " + e);
		}
		ListTag palette = nbt.getList("palette", Tag.TAG_COMPOUND);
		if (palette.isEmpty() || nbt.getList("blocks", Tag.TAG_COMPOUND).isEmpty())
			problems.add(id + ": schematic has no blocks");
		for (int i = 0; i < palette.size(); i++)
		{
			CompoundTag entry = palette.getCompound(i);
			ResourceLocation blockId = ResourceLocation.tryParse(entry.getString("Name"));
			if (blockId == null || !BuiltInRegistries.BLOCK.containsKey(blockId))
			{
				problems.add(id + ": schematic block " + entry.getString("Name") + " does not exist");
				continue;
			}
			Block block = BuiltInRegistries.BLOCK.get(blockId);
			CompoundTag properties = entry.getCompound("Properties");
			for (String key : properties.getAllKeys())
			{
				Property<?> property = block.getStateDefinition().getProperty(key);
				if (property == null)
					problems.add(id + ": " + blockId + " has no property " + key);
				else if (property.getValue(properties.getString(key)).isEmpty())
					problems.add(id + ": " + blockId + " " + key + "=" + properties.getString(key) + " is not a valid value");
			}
		}
		return problems;
	}
}
