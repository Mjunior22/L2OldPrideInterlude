package phantom.roster;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.sf.l2j.commons.concurrent.ThreadPool;
import net.sf.l2j.commons.random.Rnd;

import net.sf.l2j.Config;
import net.sf.l2j.L2DatabaseFactory;
import net.sf.l2j.gameserver.data.sql.PlayerInfoTable;
import net.sf.l2j.gameserver.data.xml.MapRegionData.TeleportType;
import net.sf.l2j.gameserver.data.xml.PlayerData;
import net.sf.l2j.gameserver.idfactory.IdFactory;
import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.item.instance.ItemInstance;
import net.sf.l2j.gameserver.model.item.kind.Item;
import net.sf.l2j.gameserver.model.item.kind.Weapon;
import net.sf.l2j.gameserver.model.zone.ZoneId;
import net.sf.l2j.gameserver.network.L2GameClient;
import net.sf.l2j.gameserver.network.L2GameClient.GameClientState;

import phantom.FakePlayer;
import phantom.FakePlayerManager;
import phantom.helpers.FakeHelpers;

/**
 * @author Junior
 */
public class FakeRoster
{
	private static final Logger LOG = Logger.getLogger(FakeRoster.class.getName());
	
	private static final String ACCOUNT = "fake_bot";
	
	/** slot -> data, ordered by slot (so "who joins first" is always the same). */
	private final Map<Integer, FakeBotData> _bots = new LinkedHashMap<>();
	/** "SET|GRADE" -> item ids, in insertion order. */
	private final Map<String, List<Integer>> _gear = new HashMap<>();
	/** slot -> the bot currently in the world. */
	private final Map<Integer, FakePlayer> _active = new ConcurrentHashMap<>();
	
	/** slot -> time until which an event cannot pick this bot again (it was refused by an event). */
	private final Map<Integer, Long> _rejectedUntil = new ConcurrentHashMap<>();
	
	/** item_id -> WEAPON / ARMOR / JEWEL / TATTOO, only for the items marked in fake_gear_sets.kind (the rest is detected from the item). */
	private final Map<Integer, String> _kindOverride = new ConcurrentHashMap<>();
	
	private ScheduledFuture<?> _pvpTask;
	private ScheduledFuture<?> _peaceTask;
	
	private FakeRoster()
	{
	}
	
	// ------------------------------------------------------------------ loading
	
	public synchronized void load()
	{
		FakeRosterConfig.load();
		
		_bots.clear();
		_gear.clear();
		_kindOverride.clear();
		_rejectedUntil.clear();
		
		try (Connection con = L2DatabaseFactory.getInstance().getConnection())
		{
			// Gear sets.
			try (PreparedStatement ps = con.prepareStatement("SELECT * FROM fake_gear_sets ORDER BY id");
				ResultSet rs = ps.executeQuery())
			{
				// The kind column is optional (sql/fake_players_enchants.sql adds it).
				final boolean hasKind = hasColumn(rs, "kind");
				while (rs.next())
				{
					final int itemId = rs.getInt("item_id");
					_gear.computeIfAbsent(gearKey(rs.getString("gear_set"), rs.getString("grade")), k -> new ArrayList<>()).add(itemId);
					
					final String kind = hasKind ? rs.getString("kind") : null;
					if (kind != null && !kind.trim().isEmpty())
						_kindOverride.put(itemId, kind.trim().toUpperCase());
				}
			}
			
			// Bots.
			final List<FakeBotData> loaded = new ArrayList<>();
			try (PreparedStatement ps = con.prepareStatement("SELECT * FROM fake_players WHERE enabled = 1 AND slot BETWEEN 1 AND " + FakeRosterConfig.MAX_BOTS + " ORDER BY slot");
				ResultSet rs = ps.executeQuery())
			{
				// The peace columns are optional (sql/fake_players_peace.sql adds them): an old table still loads.
				final boolean hasPeace = hasColumn(rs, "peace");
				final boolean hasEnchants = hasColumn(rs, "enchant_weapon");
				while (rs.next())
				{
					final boolean peace = hasPeace && rs.getBoolean("peace");
					final int px = hasPeace && rs.getInt("peace_x") != 0 ? rs.getInt("peace_x") : FakeRosterConfig.PEACE_X;
					final int py = hasPeace && rs.getInt("peace_y") != 0 ? rs.getInt("peace_y") : FakeRosterConfig.PEACE_Y;
					final int pz = hasPeace && rs.getInt("peace_z") != 0 ? rs.getInt("peace_z") : FakeRosterConfig.PEACE_Z;
					final FakeBotData bd = new FakeBotData(rs.getInt("slot"), rs.getInt("obj_id"), rs.getString("char_name"), rs.getString("title"), rs.getInt("class_id"), rs.getInt("level"), rs.getInt("sex"), rs.getInt("face"), rs.getInt("hair_style"), rs.getInt("hair_color"), rs.getString("name_color"), rs.getString("title_color"), rs.getString("gear_set"), rs.getString("grade"), rs.getInt("enchant"), rs.getBoolean("pvp"), rs.getBoolean("events"), rs.getInt("clan_id"), peace, px, py, pz);
					if (hasEnchants)
					{
						bd.enchantWeapon = rs.getInt("enchant_weapon");
						bd.enchantArmor = rs.getInt("enchant_armor");
						bd.enchantJewel = rs.getInt("enchant_jewel");
						bd.enchantTattoo = rs.getInt("enchant_tattoo");
					}
					loaded.add(bd);
				}
			}
			
			for (FakeBotData d : loaded)
			{
				if (PlayerData.getInstance().getTemplate(d.classId) == null)
				{
					LOG.warning("FakeRoster: slot " + d.slot + " (" + d.name + ") ignored: unknown class_id " + d.classId + ".");
					continue;
				}
				
				// First boot: give the bot its permanent objectId.
				if (d.objectId <= 0)
				{
					d.objectId = IdFactory.getInstance().getNextId();
					try (PreparedStatement ps = con.prepareStatement("UPDATE fake_players SET obj_id = ? WHERE slot = ?"))
					{
						ps.setInt(1, d.objectId);
						ps.setInt(2, d.slot);
						ps.executeUpdate();
					}
				}
				
				// The name must not belong to a real character.
				final int owner = PlayerInfoTable.getInstance().getPlayerObjectId(d.name);
				if (owner > 0 && owner != d.objectId)
				{
					LOG.warning("FakeRoster: slot " + d.slot + " ignored: the name '" + d.name + "' already belongs to a real character.");
					continue;
				}
				
				// Reserve the name (nobody can create a character with it).
				PlayerInfoTable.getInstance().addPlayer(d.objectId, ACCOUNT, d.name, 0);
				
				_bots.put(d.slot, d);
			}
			
			// Items left by a crash while a bot was spawned (despawn normally deletes them).
			try (Statement st = con.createStatement())
			{
				st.executeUpdate("DELETE FROM items WHERE owner_id IN (SELECT obj_id FROM fake_players WHERE obj_id > 0) AND owner_id NOT IN (SELECT obj_Id FROM characters)");
			}
		}
		catch (Exception e)
		{
			LOG.log(Level.SEVERE, "FakeRoster: could not load the roster. Did you run sql/fake_players.sql? " + e.getMessage(), e);
			_bots.clear();
		}
		
		LOG.info("FakeRoster: loaded " + _bots.size() + " fake player(s) and " + _gear.size() + " gear set(s).");
	}
	
	/** Despawns every bot, re-reads the tables (use after editing them) and restarts the PvP. */
	public synchronized void reload()
	{
		stopPvp();
		stopPeace();
		despawnAll();
		load();
		startPvp();
		startPeace();
	}
	
	// ------------------------------------------------------------------ PvP
	
	/** Starts the PvP check after the boot delay (used when the server starts). */
	public void startPvp()
	{
		startPvp(FakeRosterConfig.PVP_START_DELAY);
	}
	
	/**
	 * Starts the PvP check. No-op if already running or if EnableFakePvP is off.
	 * @param delaySeconds
	 */
	public synchronized void startPvp(int delaySeconds)
	{
		if (!Config.ENABLE_FAKE_PVP)
			return;
		
		if (_pvpTask != null)
			return;
		
		_pvpTask = ThreadPool.scheduleAtFixedRate(this::pvpCheck, delaySeconds * 1000L, FakeRosterConfig.PVP_CHECK_SECONDS * 1000L);
	}
	
	/** Stops the PvP check and removes the bots that are in the PvP city. */
	public synchronized void stopPvp()
	{
		if (_pvpTask != null)
		{
			_pvpTask.cancel(false);
			_pvpTask = null;
		}
		
		for (FakePlayer f : new ArrayList<>(_active.values()))
			if (f.isFakePvp())
				f.despawnPlayer();
	}
	
	public synchronized boolean isPvpRunning()
	{
		return _pvpTask != null;
	}
	
	private synchronized void pvpCheck()
	{
		try
		{
			int spawned = 0;
			for (FakeBotData d : _bots.values())
			{
				if (!d.pvp || d.peace)
					continue;
				
				final FakePlayer current = getActive(d.slot);
				if (current == null)
				{
					if (spawned >= FakeRosterConfig.PVP_SPAWN_PER_CHECK)
						continue;
					
					final int r = FakeRosterConfig.PVP_SPAWN_RADIUS;
					final FakePlayer f = spawn(d, FakeRosterConfig.PVP_X + Rnd.get(-r, r), FakeRosterConfig.PVP_Y + Rnd.get(-r, r), FakeRosterConfig.PVP_Z);
					if (f != null)
					{
						f.setFakePvp(true);
						f.setLastCords(f.getX(), f.getY(), f.getZ());
						f.assignDefaultAI();
						spawned++;
					}
				}
				else if (current.isFakePvp() && !current.isDead() && FakeRosterConfig.PVP_LEASH_RADIUS > 0)
				{
					// Wandered too far from the city: bring it back.
					final long dx = current.getX() - FakeRosterConfig.PVP_X;
					final long dy = current.getY() - FakeRosterConfig.PVP_Y;
					final long max = FakeRosterConfig.PVP_LEASH_RADIUS;
					if (dx * dx + dy * dy > max * max)
					{
						final int r = FakeRosterConfig.PVP_SPAWN_RADIUS;
						current.teleToLocation(FakeRosterConfig.PVP_X + Rnd.get(-r, r), FakeRosterConfig.PVP_Y + Rnd.get(-r, r), FakeRosterConfig.PVP_Z, 0);
					}
				}
			}
		}
		catch (Exception e)
		{
			LOG.log(Level.WARNING, "FakeRoster: PvP check failed: " + e.getMessage(), e);
		}
	}
	
	// ------------------------------------------------------------------ events
	
	// ------------------------------------------------------------------ peace
	
	/** Starts keeping the peaceful bots (peace = 1) standing in their town. */
	public void startPeace()
	{
		startPeace(FakeRosterConfig.PVP_START_DELAY);
	}
	
	public synchronized void startPeace(int delaySeconds)
	{
		if (_peaceTask != null)
			return;
		
		_peaceTask = ThreadPool.scheduleAtFixedRate(this::peaceCheck, delaySeconds * 1000L, FakeRosterConfig.PVP_CHECK_SECONDS * 1000L);
	}
	
	/** Stops the peace check and removes the peaceful bots from the world. */
	public synchronized void stopPeace()
	{
		if (_peaceTask != null)
		{
			_peaceTask.cancel(false);
			_peaceTask = null;
		}
		
		for (FakeBotData d : _bots.values())
		{
			if (!d.peace)
				continue;
			
			final FakePlayer f = getActive(d.slot);
			if (f != null && !f.isFakeEvent())
				f.despawnPlayer();
		}
	}
	
	/** Spawns the missing peaceful bots (also after an event gave them back). They have no AI: they stand there, never attack and never wander. */
	private synchronized void peaceCheck()
	{
		try
		{
			int spawned = 0;
			for (FakeBotData d : _bots.values())
			{
				if (!d.peace)
					continue;
				
				final FakePlayer current = getActive(d.slot);
				final int r = FakeRosterConfig.PEACE_SPAWN_RADIUS;
				if (current == null)
				{
					if (spawned >= FakeRosterConfig.PVP_SPAWN_PER_CHECK)
						continue;
					
					final FakePlayer f = spawn(d, d.peaceX + Rnd.get(-r, r), d.peaceY + Rnd.get(-r, r), d.peaceZ);
					if (f != null)
					{
						f.setFakePvp(false);
						f.setFakeEvent(false);
						spawned++;
					}
				}
				else if (!current.isFakeEvent() && current.isDead())
				{
					current.doRevive();
					current.teleToLocation(d.peaceX + Rnd.get(-r, r), d.peaceY + Rnd.get(-r, r), d.peaceZ, 0);
					current.heal();
				}
			}
		}
		catch (Exception e)
		{
			LOG.log(Level.WARNING, "FakeRoster: peace check failed: " + e.getMessage(), e);
		}
	}
	
	/**
	 * Gives an event one bot at (x, y, z), or null when none is available (the roster is empty or every bot that may play events is already busy).<br>
	 * Order is always by slot: bots that are not in the world first, then bots standing in the PvP city (they are taken from it; the PvP check brings them back once the event despawns them).
	 * @param x
	 * @param y
	 * @param z
	 * @return
	 */
	public synchronized FakePlayer acquireForEvent(int x, int y, int z)
	{
		// 1) A bot that is not in the world.
		for (FakeBotData d : _bots.values())
		{
			if (!d.events || isRejected(d.slot) || getActive(d.slot) != null)
				continue;
			
			final FakePlayer f = spawn(d, x, y, z);
			if (f != null)
				f.setFakeEvent(true);
			return f;
		}
		
		// 2) A bot standing in the PvP city.
		for (FakeBotData d : _bots.values())
		{
			if (!d.events || isRejected(d.slot))
				continue;
			
			final FakePlayer f = getActive(d.slot);
			if (f == null || f.isFakeEvent() || !(f.isFakePvp() || d.peace))
				continue;
			
			f.setFakePvp(false);
			f.setFakeEvent(true);
			
			// Drop whatever it was doing in the city.
			f.abortAttack();
			f.abortCast();
			f.stopMove(null);
			f.setTarget(null);
			
			if (f.isDead())
				f.doRevive();
			
			f.teleToLocation(x, y, z, 0);
			f.heal();
			return f;
		}
		
		return null;
	}
	
	/**
	 * The event refused this bot (player limit, class not allowed...): despawns it and keeps events from picking it again for a minute, so the next request gets another bot instead of the same one.
	 * @param bot
	 */
	public synchronized void rejectForEvent(FakePlayer bot)
	{
		for (FakeBotData d : _bots.values())
			if (d.objectId == bot.getObjectId())
			{
				_rejectedUntil.put(d.slot, System.currentTimeMillis() + 60000L);
				break;
			}
		
		bot.despawnPlayer();
	}
	
	private boolean isRejected(int slot)
	{
		final Long until = _rejectedUntil.get(slot);
		return until != null && until > System.currentTimeMillis();
	}
	
	// ------------------------------------------------------------------ spawn / despawn
	
	/**
	 * Spawns the bot of this slot at (x, y, z). Returns null if it is already in the world or on error.
	 * @param slot
	 * @param x
	 * @param y
	 * @param z
	 * @return
	 */
	public synchronized FakePlayer spawn(int slot, int x, int y, int z)
	{
		final FakeBotData d = _bots.get(slot);
		return d == null ? null : spawn(d, x, y, z);
	}
	
	private FakePlayer spawn(FakeBotData d, int x, int y, int z)
	{
		if (getActive(d.slot) != null)
			return null;
		
		try
		{
			final List<Integer> items = _gear.getOrDefault(gearKey(d.gearSet, d.grade), Collections.emptyList());
			if (items.isEmpty())
				LOG.warning("FakeRoster: no gear for set '" + d.gearSet + "' grade '" + d.grade + "' (bot " + d.name + " will spawn without equipment).");
			
			final L2GameClient client = new L2GameClient(null);
			client.setDetached(true);
			
			final FakePlayer bot = FakeHelpers.createFromRoster(d, items);
			bot.setClient(client);
			client.setActiveChar(bot);
			bot.setOnlineStatus(true, false);
			client.setState(GameClientState.IN_GAME);
			client.setAccountName(ACCOUNT);
			World.getInstance().addPlayer(bot);
			
			FakePlayerManager.handlePlayerClanOnSpawn(bot);
			
			bot.spawnMe(x, y, z);
			bot.onPlayerEnter();
			
			if (!bot.isGM() && (!bot.isInSiege() || bot.getSiegeState() < 2) && bot.isInsideZone(ZoneId.SIEGE))
				bot.teleToLocation(TeleportType.TOWN);
			
			bot.heal();
			
			_active.put(d.slot, bot);
			return bot;
		}
		catch (Exception e)
		{
			LOG.log(Level.WARNING, "FakeRoster: could not spawn " + d.name + ": " + e.getMessage(), e);
			return null;
		}
	}
	
	public synchronized void despawn(int slot)
	{
		final FakePlayer f = _active.remove(slot);
		if (f != null)
			f.despawnPlayer();
	}
	
	public synchronized void despawnAll()
	{
		for (FakePlayer f : new ArrayList<>(_active.values()))
			f.despawnPlayer();
		_active.clear();
	}
	
	// ------------------------------------------------------------------ queries
	
	/**
	 * The bot of this slot if it is really in the world, otherwise null (also forgets a bot that was despawned by an event).
	 * @param slot
	 * @return
	 */
	public FakePlayer getActive(int slot)
	{
		final FakePlayer f = _active.get(slot);
		if (f == null)
			return null;
		
		if (f.isDespawned())
		{
			_active.remove(slot, f);
			return null;
		}
		return f;
	}
	
	public synchronized List<FakeBotData> getBots()
	{
		return new ArrayList<>(_bots.values());
	}
	
	/**
	 * "off", "pvp" or "event".
	 * @param slot
	 * @return
	 */
	public String getState(int slot)
	{
		final FakePlayer f = getActive(slot);
		if (f == null)
			return "off";
		if (f.isFakeEvent())
			return "event";
		if (f.isFakePvp())
			return "pvp";
		
		final FakeBotData d = _bots.get(slot);
		return d != null && d.peace ? "peace" : "free";
	}
	
	/** @param d 
	 * @param item 
	 * @return the enchant this bot gets on this item: weapon, armor, jewelry (neck, ears, rings) or tattoo, each with its own column; -1 columns fall back to `enchant`. */
	public int enchantFor(FakeBotData d, ItemInstance item)
	{
		String kind = _kindOverride.get(item.getItemId());
		if (kind == null)
		{
			final Item template = item.getItem();
			if (template instanceof Weapon)
				kind = "WEAPON";
			else if ((template.getBodyPart() & (Item.SLOT_R_EAR | Item.SLOT_L_EAR | Item.SLOT_NECK | Item.SLOT_R_FINGER | Item.SLOT_L_FINGER)) != 0)
				kind = "JEWEL";
			else
				kind = "ARMOR";
		}
		return d.enchantFor(kind);
	}
	
	private static boolean hasColumn(ResultSet rs, String column) throws java.sql.SQLException
	{
		final ResultSetMetaData md = rs.getMetaData();
		for (int i = 1; i <= md.getColumnCount(); i++)
			if (column.equalsIgnoreCase(md.getColumnLabel(i)))
				return true;
		return false;
	}
	
	private static String gearKey(String set, String grade)
	{
		return set.toUpperCase() + "|" + grade.toUpperCase();
	}
	
	public static FakeRoster getInstance()
	{
		return SingletonHolder.INSTANCE;
	}
	
	private static final class SingletonHolder
	{
		private static final FakeRoster INSTANCE = new FakeRoster();
	}
}