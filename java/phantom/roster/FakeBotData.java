package phantom.roster;

import net.sf.l2j.commons.random.Rnd;

/**
 * @author Junior
 */
public final class FakeBotData
{
	public final int slot;
	public int objectId;
	public final String name;
	public final String title;
	public final int classId;
	public final int level;
	public final int sex;
	public final int face;
	public final int hairStyle;
	public final int hairColor;
	public final String nameColor;
	public final String titleColor;
	public final String gearSet;
	public final String grade;
	public final int enchant;
	/** Enchant per kind of item; -1 = use {@link #enchant}. Set after loading (columns enchant_weapon / enchant_armor / enchant_jewel / enchant_tattoo). */
	public int enchantWeapon = -1;
	public int enchantArmor = -1;
	public int enchantJewel = -1;
	public int enchantTattoo = -1;
	public final boolean pvp;
	public final boolean events;
	public final int clanId;
	/** true = lives in a peaceful spot (default Giran) instead of the PvP city: stands there, never fights. */
	public final boolean peace;
	public final int peaceX;
	public final int peaceY;
	public final int peaceZ;
	
	/** @param kind WEAPON, ARMOR, JEWEL or TATTOO @return the enchant this bot wears on that kind of item 
	 * @return */
	public int enchantFor(String kind)
	{
		final int v;
		switch (kind)
		{
			case "WEAPON":
				v = enchantWeapon;
				break;
			case "JEWEL":
				v = enchantJewel;
				break;
			case "TATTOO":
				v = enchantTattoo;
				break;
			default:
				v = enchantArmor;
				break;
		}
		return v >= 0 ? v : enchant;
	}
	
	public FakeBotData(int slot, int objectId, String name, String title, int classId, int level, int sex, int face, int hairStyle, int hairColor, String nameColor, String titleColor, String gearSet, String grade, int enchant, boolean pvp, boolean events, int clanId, boolean peace, int peaceX, int peaceY, int peaceZ)
	{
		this.slot = slot;
		this.objectId = objectId;
		this.name = name;
		this.title = title;
		this.classId = classId;
		this.level = level;
		this.sex = sex;
		this.face = face;
		this.hairStyle = hairStyle;
		this.hairColor = hairColor;
		this.nameColor = nameColor;
		this.titleColor = titleColor;
		this.gearSet = gearSet;
		this.grade = grade;
		this.enchant = enchant;
		this.pvp = pvp;
		this.events = events;
		this.clanId = clanId;
		this.peace = peace;
		this.peaceX = peaceX;
		this.peaceY = peaceY;
		this.peaceZ = peaceZ;
	}
}
