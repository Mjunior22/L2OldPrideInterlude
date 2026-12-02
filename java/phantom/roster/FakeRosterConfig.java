package phantom.roster;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Junior
 */
public class FakeRosterConfig
{
	private static final Logger LOG = Logger.getLogger(FakeRosterConfig.class.getName());
	private static final String FILE = "./config/phantom/FakeRoster.properties";
	
	/** Hard limit of bots (also enforced when reading the table). */
	public static final int MAX_BOTS = 20;
	
	/** Seconds to wait after boot before the first PvP bot appears. */
	public static int PVP_START_DELAY = 30;
	/** Seconds between checks that every PvP bot is in the city (and respawns the missing ones). */
	public static int PVP_CHECK_SECONDS = 10;
	/** Max bots spawned per check (avoids a burst of 20 spawns at once). */
	public static int PVP_SPAWN_PER_CHECK = 5;
	
	/** true = the events start with bots even when no real player registered (the bots fill the minimum). false = at least one real player is needed. */
	public static boolean EVENTS_WITHOUT_REAL_PLAYERS = true;
	
	/** Events that use roster bots. TvT, DM and KTB are always on; the others are off for now. */
	public static boolean BOTS_IN_CTF = false;
	public static boolean BOTS_IN_DICE = false;
	public static boolean BOTS_IN_DOMINATION = false;
	
	/** Default spot of the peaceful bots (Giran Castle Town) when their row has no peace_x/y/z. */
	public static int PEACE_X = 83464;
	public static int PEACE_Y = 148616;
	public static int PEACE_Z = -3400;
	/** Peaceful bots stand at a random point inside this square around their spot. */
	public static int PEACE_SPAWN_RADIUS = 1000;
	
	/** Centre of the PvP city (default: Gludin Village). */
	public static int PVP_X = -82056;
	public static int PVP_Y = 150856;
	public static int PVP_Z = -3120;
	/** Bots spawn at a random point inside this square around the centre. */
	public static int PVP_SPAWN_RADIUS = 400;
	/** A PvP bot farther than this from the centre is sent back to it. 0 = disabled. */
	public static int PVP_LEASH_RADIUS = 2500;
	
	private FakeRosterConfig()
	{
	}
	
	public static void load()
	{
		final Properties p = new Properties();
		try (InputStream is = new FileInputStream(FILE))
		{
			p.load(is);
		}
		catch (Exception e)
		{
			LOG.log(Level.INFO, "FakeRoster: " + FILE + " not found, using defaults.");
		}
		
		PVP_START_DELAY = Math.max(0, getInt(p, "PvpStartDelay", PVP_START_DELAY));
		PVP_CHECK_SECONDS = Math.max(2, getInt(p, "PvpCheckSeconds", PVP_CHECK_SECONDS));
		PVP_SPAWN_PER_CHECK = Math.max(1, getInt(p, "PvpSpawnPerCheck", PVP_SPAWN_PER_CHECK));
		EVENTS_WITHOUT_REAL_PLAYERS = Boolean.parseBoolean(p.getProperty("EventsWithoutRealPlayers", "true").trim());
		BOTS_IN_CTF = Boolean.parseBoolean(p.getProperty("BotsInCTF", "false").trim());
		BOTS_IN_DICE = Boolean.parseBoolean(p.getProperty("BotsInDice", "false").trim());
		BOTS_IN_DOMINATION = Boolean.parseBoolean(p.getProperty("BotsInDomination", "false").trim());
		PEACE_X = getInt(p, "PeaceCityX", PEACE_X);
		PEACE_Y = getInt(p, "PeaceCityY", PEACE_Y);
		PEACE_Z = getInt(p, "PeaceCityZ", PEACE_Z);
		PEACE_SPAWN_RADIUS = Math.max(0, getInt(p, "PeaceSpawnRadius", PEACE_SPAWN_RADIUS));
		PVP_X = getInt(p, "PvpCityX", PVP_X);
		PVP_Y = getInt(p, "PvpCityY", PVP_Y);
		PVP_Z = getInt(p, "PvpCityZ", PVP_Z);
		PVP_SPAWN_RADIUS = Math.max(0, getInt(p, "PvpSpawnRadius", PVP_SPAWN_RADIUS));
		PVP_LEASH_RADIUS = Math.max(0, getInt(p, "PvpLeashRadius", PVP_LEASH_RADIUS));
	}
	
	private static int getInt(Properties p, String key, int def)
	{
		final String v = p.getProperty(key);
		if (v == null || v.trim().isEmpty())
			return def;
		try
		{
			return Integer.parseInt(v.trim());
		}
		catch (NumberFormatException e)
		{
			LOG.warning("FakeRoster: invalid value for " + key + " ('" + v + "'), using " + def);
			return def;
		}
	}
}
