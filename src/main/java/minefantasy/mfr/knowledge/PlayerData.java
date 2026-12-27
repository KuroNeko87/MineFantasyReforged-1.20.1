/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per player MineFantasy data (1.12.2 data.PlayerData skill/knowledge variables): skills, unlocked research, artefacts
 * studied, and whether the research book was handed out. Kept on death, synced to the owning client.
 */
public class PlayerData {

	public static final Capability<PlayerData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});
	public static final ResourceLocation ID = MineFantasyReforged.id("player_data");

	private final Map<Skill, SkillProgress> skills = new EnumMap<>(Skill.class);
	private final Set<String> research = new HashSet<>();
	private final Map<String, Integer> artefactCounts = new HashMap<>();
	/** "research|item id" keys: each item only counts once per research */
	private final Set<String> usedArtefacts = new HashSet<>();
	private boolean receivedBook;

	public PlayerData()
	{
		for (Skill skill : Skill.values())
			skills.put(skill, new SkillProgress());
	}

	/** Never null for players: the capability is attached to every player */
	private static boolean fallbackLogged;

	/**
	 * The player's data. Without the capability (a player whose capabilities were invalidated, i.e. removed and not
	 * revived) this returns a detached object whose changes are not kept; that is logged once (MFR-024).
	 */
	public static PlayerData get(Player player)
	{
		return player.getCapability(CAPABILITY).orElseGet(() -> {
			if (!fallbackLogged)
			{
				fallbackLogged = true;
				MineFantasyReforged.LOG.warn("Player data requested for {} without its capability (player removed?); changes to it are not kept. Logged once.",
						player.getGameProfile().getName());
			}
			return new PlayerData();
		});
	}

	public SkillProgress getSkill(Skill skill)
	{
		return skills.get(skill);
	}

	public Set<String> getResearch()
	{
		return research;
	}

	public boolean hasResearch(String name)
	{
		return research.contains(name);
	}

	public void addResearch(String name)
	{
		research.add(name);
	}

	public void removeResearch(String name)
	{
		research.remove(name);
		artefactCounts.remove(name);
		usedArtefacts.removeIf(key -> key.startsWith(name + "|"));
	}

	public int getArtefactCount(String research)
	{
		return artefactCounts.getOrDefault(research, 0);
	}

	public int addArtefact(String research, String itemId)
	{
		usedArtefacts.add(research + "|" + itemId);
		return artefactCounts.merge(research, 1, Integer::sum);
	}

	public boolean usedArtefact(String research, String itemId)
	{
		return usedArtefacts.contains(research + "|" + itemId);
	}

	public boolean hasReceivedBook()
	{
		return receivedBook;
	}

	public void setReceivedBook()
	{
		receivedBook = true;
	}

	public CompoundTag save()
	{
		CompoundTag tag = new CompoundTag();
		CompoundTag skillTag = new CompoundTag();
		skills.forEach((skill, progress) -> skillTag.put(skill.getName(), progress.save()));
		tag.put("skills", skillTag);
		tag.put("research", toList(research));
		CompoundTag counts = new CompoundTag();
		artefactCounts.forEach(counts::putInt);
		tag.put("artefact_counts", counts);
		tag.put("used_artefacts", toList(usedArtefacts));
		tag.putBoolean("received_book", receivedBook);
		return tag;
	}

	public void load(CompoundTag tag)
	{
		CompoundTag skillTag = tag.getCompound("skills");
		for (Skill skill : Skill.values())
			skills.get(skill).load(skillTag.getCompound(skill.getName()));
		research.clear();
		fromList(tag.getList("research", Tag.TAG_STRING), research);
		artefactCounts.clear();
		CompoundTag counts = tag.getCompound("artefact_counts");
		for (String key : counts.getAllKeys())
			artefactCounts.put(key, counts.getInt(key));
		usedArtefacts.clear();
		fromList(tag.getList("used_artefacts", Tag.TAG_STRING), usedArtefacts);
		receivedBook = tag.getBoolean("received_book");
	}

	public void copyFrom(PlayerData other)
	{
		load(other.save());
	}

	private static ListTag toList(Set<String> values)
	{
		ListTag list = new ListTag();
		values.stream().sorted().forEach(value -> list.add(StringTag.valueOf(value)));
		return list;
	}

	private static void fromList(ListTag list, Set<String> into)
	{
		for (int i = 0; i < list.size(); i++)
			into.add(list.getString(i));
	}

	public static class Provider implements ICapabilitySerializable<CompoundTag> {

		private final PlayerData data = new PlayerData();
		private LazyOptional<PlayerData> optional = LazyOptional.of(() -> data);

		/**
		 * Called when the player's capabilities are invalidated (removal, death, dimension change): every LazyOptional
		 * handed out so far stops resolving (MFR-024). Forge answers queries with an empty optional while the
		 * capabilities are invalid; after reviveCaps (used by the clone event) a fresh one is handed out.
		 */
		public void invalidate()
		{
			optional.invalidate();
		}

		@Override
		public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side)
		{
			if (!optional.isPresent())
				optional = LazyOptional.of(() -> data);
			return CAPABILITY.orEmpty(capability, optional);
		}

		@Override
		public CompoundTag serializeNBT()
		{
			return data.save();
		}

		@Override
		public void deserializeNBT(CompoundTag tag)
		{
			data.load(tag);
		}
	}
}
