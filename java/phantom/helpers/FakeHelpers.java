package phantom.helpers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.l2j.commons.random.Rnd;

import net.sf.l2j.gameserver.data.SkillTable;
import net.sf.l2j.gameserver.data.sql.ClanTable;
import net.sf.l2j.gameserver.data.xml.PlayerData;
import net.sf.l2j.gameserver.model.actor.Creature;
import net.sf.l2j.gameserver.model.actor.appearance.PcAppearance;
import net.sf.l2j.gameserver.model.actor.template.PlayerTemplate;
import net.sf.l2j.gameserver.model.base.ClassId;
import net.sf.l2j.gameserver.model.base.ClassRace;
import net.sf.l2j.gameserver.model.base.Experience;
import net.sf.l2j.gameserver.model.base.Sex;
import net.sf.l2j.gameserver.model.item.instance.ItemInstance;
import net.sf.l2j.gameserver.model.pledge.Clan;

import phantom.FakePlayer;
import phantom.ai.FakePlayerAI;
import phantom.ai.FallbackAI;
import phantom.ai.classes.AdventurerAI;
import phantom.ai.classes.ArchmageAI;
import phantom.ai.classes.DoomCryerAI;
import phantom.ai.classes.DreadnoughtAI;
import phantom.ai.classes.FortuneSeekerAI;
import phantom.ai.classes.GhostHunterAI;
import phantom.ai.classes.GhostSentinelAI;
import phantom.ai.classes.GrandKhavatariAI;
import phantom.ai.classes.MoonlightSentinelAI;
import phantom.ai.classes.MysticMuseAI;
import phantom.ai.classes.SaggitariusAI;
import phantom.ai.classes.SoultakerAI;
import phantom.ai.classes.SpectralDancerAI;
import phantom.ai.classes.StormScreamerAI;
import phantom.ai.classes.SwordMuseAI;
import phantom.ai.classes.TitanAI;
import phantom.ai.classes.WindRiderAI;
import phantom.roster.FakeBotData;
import phantom.roster.FakeRoster;

public class FakeHelpers
{
	public static Class<? extends Creature> getTestTargetClass()
	{
		return Creature.class;
	}
	
	public static int getTestTargetRange()
	{
		return 10000;
	}
	
	/**
	 * Builds the bot of one <code>fake_players</code> row: always the same name, class, look, title and gear.
	 * @param d : the row.
	 * @param items : item ids of the bot's gear set + grade (from <code>fake_gear_sets</code>).
	 * @return the bot, not yet in the world.
	 */
	public static FakePlayer createFromRoster(FakeBotData d, List<Integer> items)
	{
		final PlayerTemplate template = PlayerData.getInstance().getTemplate(d.classId);
		final PcAppearance app = new PcAppearance((byte) d.face, (byte) d.hairColor, (byte) d.hairStyle, d.sex == 1 ? Sex.FEMALE : Sex.MALE);
		
		final FakePlayer player = new FakePlayer(d.objectId, template, "fake_bot", app);
		player.setName(d.name);
		player.setAccessLevel(0);
		player.setBaseClass(player.getClassId());
		
		if (d.clanId > 0)
		{
			final Clan clan = ClanTable.getInstance().getClan(d.clanId);
			if (clan != null)
				clan.addClanMember(player);
		}
		
		setLevel(player, Rnd.get(83, 90));
		player.setTitle(d.title);
		
		final Integer nameColor = parseColor(d.nameColor);
		if (nameColor != null)
			player.getAppearance().setNameColor(nameColor);
		
		final Integer titleColor = parseColor(d.titleColor);
		if (titleColor != null)
			player.getAppearance().setTitleColor(titleColor);
		
		// Skills
		player.rewardSkills();
		addBalanceSkillByClass(player);
		
		// Equipment: same items, same enchant, every time.
		for (int id : items)
		{
			player.getInventory().addItem("FakeItems", id, 1, player, null);
			final ItemInstance item = player.getInventory().getItemByItemId(id);
			if (item == null)
				continue;
			
			item.setEnchantLevel(FakeRoster.getInstance().enchantFor(d, item));
			
			player.getInventory().equipItemAndRecord(item);
			player.getInventory().reloadEquippedItems();
		}
		player.broadcastCharInfo();
		
		player.buffSelf();
		
		return player;
	}
	
	private static Integer parseColor(String hex)
	{
		if (hex == null || hex.trim().isEmpty())
			return null;
		
		try
 		{
			return Integer.parseInt(hex.trim(), 16);
 		}
		catch (NumberFormatException e)
 		{
			return null;
 		}
	}
	
	public static List<ClassId> getThirdTvTAllowedClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.SAGGITARIUS);
		classes.add(ClassId.MOONLIGHT_SENTINEL);
		classes.add(ClassId.GHOST_SENTINEL);
		
		classes.add(ClassId.ARCHMAGE);
		classes.add(ClassId.SOULTAKER);
		classes.add(ClassId.MYSTIC_MUSE);
		classes.add(ClassId.STORM_SCREAMER);
		
		classes.add(ClassId.ADVENTURER);
		classes.add(ClassId.WIND_RIDER);
		classes.add(ClassId.GHOST_HUNTER);
		
		classes.add(ClassId.DREADNOUGHT);
		classes.add(ClassId.TITAN);
		classes.add(ClassId.DOOMCRYER);
		classes.add(ClassId.FORTUNE_SEEKER);
		classes.add(ClassId.GRAND_KHAVATARI);
		classes.add(ClassId.SWORD_MUSE);
		classes.add(ClassId.SPECTRAL_DANCER);
		
		return classes;
	}
	
	public static List<ClassId> getThirdClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.SAGGITARIUS);
		classes.add(ClassId.MOONLIGHT_SENTINEL);
		classes.add(ClassId.GHOST_SENTINEL);
		
		classes.add(ClassId.ARCHMAGE);
		classes.add(ClassId.SOULTAKER);
		classes.add(ClassId.MYSTIC_MUSE);
		classes.add(ClassId.STORM_SCREAMER);
		
		classes.add(ClassId.ADVENTURER);
		classes.add(ClassId.WIND_RIDER);
		classes.add(ClassId.GHOST_HUNTER);
		
		classes.add(ClassId.DREADNOUGHT);
		classes.add(ClassId.TITAN);
		classes.add(ClassId.DOOMCRYER);
		classes.add(ClassId.FORTUNE_SEEKER);
		classes.add(ClassId.GRAND_KHAVATARI);
		classes.add(ClassId.SWORD_MUSE);
		classes.add(ClassId.SPECTRAL_DANCER);
		return classes;
	}
	
	public static List<ClassId> getArcherThirdClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.SAGGITARIUS);
		classes.add(ClassId.MOONLIGHT_SENTINEL);
		classes.add(ClassId.GHOST_SENTINEL);
		
		return classes;
	}
	
	public static List<ClassId> getNukerThirdClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.ARCHMAGE);
		classes.add(ClassId.SOULTAKER);
		classes.add(ClassId.MYSTIC_MUSE);
		classes.add(ClassId.STORM_SCREAMER);
		
		return classes;
	}
	
	public static List<ClassId> getWarriorThirdClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.GRAND_KHAVATARI);
		classes.add(ClassId.TITAN);
		classes.add(ClassId.DOOMCRYER);
		classes.add(ClassId.DREADNOUGHT);
		classes.add(ClassId.FORTUNE_SEEKER);
		classes.add(ClassId.SWORD_MUSE);
		classes.add(ClassId.SPECTRAL_DANCER);
		
		return classes;
	}
	
	public static List<ClassId> getDaggerThirdClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.ADVENTURER);
		classes.add(ClassId.WIND_RIDER);
		classes.add(ClassId.GHOST_HUNTER);
		
		return classes;
	}
	
	public static List<ClassId> getEnchanterThirdClasses()
	{
		List<ClassId> classes = new ArrayList<>();
		
		classes.add(ClassId.SWORD_MUSE);
		classes.add(ClassId.SPECTRAL_DANCER);
		
		return classes;
	}
	
	public static Map<ClassId, Class<? extends FakePlayerAI>> getAllAIs()
	{
		Map<ClassId, Class<? extends FakePlayerAI>> ais = new HashMap<>();
		ais.put(ClassId.ARCHMAGE, ArchmageAI.class);
		ais.put(ClassId.SOULTAKER, SoultakerAI.class);
		ais.put(ClassId.STORM_SCREAMER, StormScreamerAI.class);
		ais.put(ClassId.MYSTIC_MUSE, MysticMuseAI.class);
		
		ais.put(ClassId.SAGGITARIUS, SaggitariusAI.class);
		ais.put(ClassId.MOONLIGHT_SENTINEL, MoonlightSentinelAI.class);
		ais.put(ClassId.GHOST_SENTINEL, GhostSentinelAI.class);
		
		ais.put(ClassId.ADVENTURER, AdventurerAI.class);
		ais.put(ClassId.WIND_RIDER, WindRiderAI.class);
		ais.put(ClassId.GHOST_HUNTER, GhostHunterAI.class);
		
		ais.put(ClassId.SWORD_MUSE, SwordMuseAI.class);
		ais.put(ClassId.SPECTRAL_DANCER, SpectralDancerAI.class);
		
		ais.put(ClassId.TITAN, TitanAI.class);
		ais.put(ClassId.FORTUNE_SEEKER, FortuneSeekerAI.class);
		ais.put(ClassId.GRAND_KHAVATARI, GrandKhavatariAI.class);
		ais.put(ClassId.DREADNOUGHT, DreadnoughtAI.class);
		ais.put(ClassId.DOOMCRYER, DoomCryerAI.class);
		return ais;
	}
	
	public static PcAppearance getRandomAppearance(ClassRace race)
	{
		Sex randomSex = Rnd.get(2) == 0 ? Sex.MALE : Sex.FEMALE;
		int hairStyle = Rnd.get(1, 3);
		int hairColor = Rnd.get(1, 2);
		int faceId = Rnd.get(1, 2);
		
		return new PcAppearance((byte) faceId, (byte) hairColor, (byte) hairStyle, randomSex);
	}
	
	public static void setLevel(FakePlayer player, int level)
	{
		if (level >= 1 && level <= Experience.MAX_LEVEL && level < Experience.LEVEL.length)
		{
			long pXp = player.getExp();
			long tXp = Experience.LEVEL[level];
			
			if (pXp > tXp)
				player.removeExpAndSp(pXp - tXp, 0);
			else if (pXp < tXp)
				player.addExpAndSp(tXp - pXp, 0);
		}
	}
	
	public static Class<? extends FakePlayerAI> getAIbyClassId(ClassId classId)
	{
		Class<? extends FakePlayerAI> ai = getAllAIs().get(classId);
		if (ai == null)
			return FallbackAI.class;
		
		return ai;
	}
	
	private static void addBalanceSkillByClass(FakePlayer player)
	{
		if (player.getClassId().getId() == 116)
		{
			if (player.getLevel() <= 83) // Doom Cryer
				player.addSkill(SkillTable.getInstance().getInfo(9905, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 3), false);
		}
		else if (player.getClassId().getId() == 89)
		{
			if (player.getLevel() <= 83) // Dreadnought
				player.addSkill(SkillTable.getInstance().getInfo(9905, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 3), false);
		}
		else if (player.getClassId().getId() == 117)
		{
			if (player.getLevel() <= 83) // Fortune Seeker
				player.addSkill(SkillTable.getInstance().getInfo(9905, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 3), false);
		}
		else if (player.getClassId().getId() == 114)
		{
			if (player.getLevel() <= 83) // Grand Khavatari
				player.addSkill(SkillTable.getInstance().getInfo(9903, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9903, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9903, 3), false);
		}
		else if (player.getClassId().getId() == 107)
		{
			if (player.getLevel() <= 83) // Spectral Dancer
				player.addSkill(SkillTable.getInstance().getInfo(9904, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9904, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9904, 3), false);
		}
		else if (player.getClassId().getId() == 100)
		{
			if (player.getLevel() <= 83) // Sword Muse
				player.addSkill(SkillTable.getInstance().getInfo(9903, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9903, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9903, 3), false);
		}
		else if (player.getClassId().getId() == 113)
		{
			if (player.getLevel() <= 83) // Titan
				player.addSkill(SkillTable.getInstance().getInfo(9905, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9905, 3), false);
		}
		
		else if (player.getClassId().getId() == 94)
		{
			if (player.getLevel() <= 83) // Archmage
				player.addSkill(SkillTable.getInstance().getInfo(9902, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 3), false);
		}
		else if (player.getClassId().getId() == 103)
		{
			if (player.getLevel() <= 83) // Mystic Muse
				player.addSkill(SkillTable.getInstance().getInfo(9902, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 3), false);
		}
		else if (player.getClassId().getId() == 95)
		{
			if (player.getLevel() <= 83) // Soultaker
				player.addSkill(SkillTable.getInstance().getInfo(9902, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 3), false);
		}
		else if (player.getClassId().getId() == 110)
		{
			if (player.getLevel() <= 83) // Storm Scream
				player.addSkill(SkillTable.getInstance().getInfo(9902, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9902, 3), false);
		}
		
		else if (player.getClassId().getId() == 93)
		{
			if (player.getLevel() <= 83) // Adventurer
				player.addSkill(SkillTable.getInstance().getInfo(9901, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9901, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9901, 3), false);
		}
		else if (player.getClassId().getId() == 101)
		{
			if (player.getLevel() <= 83) // Wind Rider
				player.addSkill(SkillTable.getInstance().getInfo(9901, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9901, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9901, 3), false);
		}
		else if (player.getClassId().getId() == 108)
		{
			if (player.getLevel() <= 83) // Ghost Hunter
				player.addSkill(SkillTable.getInstance().getInfo(9901, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9901, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9901, 3), false);
		}
		
		else if (player.getClassId().getId() == 92)
		{
			if (player.getLevel() <= 83) // Sagittarius
				player.addSkill(SkillTable.getInstance().getInfo(9900, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9900, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9900, 3), false);
		}
		else if (player.getClassId().getId() == 102)
		{
			if (player.getLevel() <= 83) // Moonlight Sentinel
				player.addSkill(SkillTable.getInstance().getInfo(9900, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9900, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9900, 3), false);
		}
		else if (player.getClassId().getId() == 109)
		{
			if (player.getLevel() <= 83) // Ghost Sentinel
				player.addSkill(SkillTable.getInstance().getInfo(9900, 1), false);
			else if (player.getLevel() > 83 && player.getLevel() <= 87)
				player.addSkill(SkillTable.getInstance().getInfo(9900, 2), false);
			else if (player.getLevel() > 87)
				player.addSkill(SkillTable.getInstance().getInfo(9900, 3), false);
		}
	}
}