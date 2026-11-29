package phantom.roster;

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
	public final boolean pvp;
	public final boolean events;
	public final int clanId;
	/** true = lives in a peaceful spot (default Giran) instead of the PvP city: stands there, never fights. */
	public final boolean peace;
	public final int peaceX;
	public final int peaceY;
	public final int peaceZ;
	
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
