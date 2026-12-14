package custom.ghostlogout;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.sf.l2j.Config;
import net.sf.l2j.L2DatabaseFactory;
import net.sf.l2j.commons.concurrent.ThreadPool;
import net.sf.l2j.commons.random.Rnd;
import net.sf.l2j.gameserver.LoginServerThread;
import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.entity.Hero;
import net.sf.l2j.gameserver.model.group.Party.MessageType;
import net.sf.l2j.gameserver.model.location.Location;
import net.sf.l2j.gameserver.model.zone.ZoneId;
import net.sf.l2j.gameserver.network.L2GameClient;
import net.sf.l2j.gameserver.network.L2GameClient.GameClientState;

import events.dailyreward.MonthlyOnlineRewardManager;
import phantom.FakePlayer;

/**
 * @author Junior
 */
public class GhostLogoutManager
{
private static final Logger LOGGER = Logger.getLogger(GhostLogoutManager.class.getName());
	
	private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS character_ghost (char_id INT NOT NULL, orig_x INT NOT NULL, orig_y INT NOT NULL, orig_z INT NOT NULL, ghost_time BIGINT NOT NULL, sitting TINYINT(1) NOT NULL DEFAULT 0, PRIMARY KEY (char_id))";
	private static final String ADD_SITTING_COLUMN = "ALTER TABLE character_ghost ADD COLUMN sitting TINYINT(1) NOT NULL DEFAULT 0";
	private static final String SAVE_GHOST = "REPLACE INTO character_ghost (char_id,orig_x,orig_y,orig_z,ghost_time,sitting) VALUES (?,?,?,?,?,?)";
	private static final String DELETE_GHOST = "DELETE FROM character_ghost WHERE char_id=?";
	private static final String LOAD_GHOSTS = "SELECT char_id,orig_x,orig_y,orig_z,ghost_time,sitting FROM character_ghost";
	private static final String LOAD_GHOST = "SELECT orig_x,orig_y,orig_z FROM character_ghost WHERE char_id=?";
	private static final String MOVE_CHARACTER = "UPDATE characters SET x=?,y=?,z=? WHERE obj_Id=?";
	
	/** Ghosts currently in the world: objectId -> original data. */
	private final Map<Integer, GhostData> _ghosts = new ConcurrentHashMap<>();
	
	private static final class GhostData
	{
		final Location _origin;
		final long _time;
		
		GhostData(Location origin, long time)
		{
			_origin = origin;
			_time = time;
		}
	}
	
	protected GhostLogoutManager()
	{
	}
	
	/**
	 * Creates the table, restores the ghosts that were in the world when the server went down and starts the expiration task. Called once by {@link net.sf.l2j.gameserver.GameServer}.
	 */
	public void load()
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			Statement st = con.createStatement())
		{
			st.execute(CREATE_TABLE);
			
			// Tables created by an older version have no "sitting" column. Fails harmlessly if it already exists.
			try
			{
				st.execute(ADD_SITTING_COLUMN);
			}
			catch (Exception ignored)
			{
			}
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: could not create table character_ghost.", e);
			return;
		}
		
		if (!Config.GHOST_LOGOUT_ENABLE)
		{
			LOGGER.info("GhostLogoutManager: disabled.");
			return;
		}
		
		restoreGhosts();
		
		// Check expired ghosts every 5 minutes.
		ThreadPool.scheduleAtFixedRate(this::releaseExpired, 300000L, 300000L);
		
		LOGGER.info("GhostLogoutManager: enabled with " + Config.GHOST_POINTS.size() + " point(s), " + _ghosts.size() + " ghost(s) restored.");
	}
	
	/**
	 * @param player : The Player to check.
	 * @return true if this Player is a ghost (character left in the world with no client).
	 */
	public boolean isGhost(Player player)
	{
		return player != null && _ghosts.containsKey(player.getObjectId()) && player.getClient() != null && player.getClient().isDetached();
	}
	
	/**
	 * Called by the client disconnection task, after the offline shop check. If the Player can become a ghost, it is moved to the town and kept in the world.
	 * @param player : The Player whose client just disconnected (client already marked as detached).
	 * @param accountName : The account of the disconnected client, released here so the player can log in again.
	 * @return true if the Player became a ghost (the caller must NOT run the normal cleanup).
	 */
	public boolean tryCreateGhost(Player player, String accountName)
	{
		if (!Config.GHOST_LOGOUT_ENABLE || Config.GHOST_POINTS.isEmpty() || player == null || player instanceof FakePlayer)
			return false;
		
		if (_ghosts.containsKey(player.getObjectId()) || !canBecomeGhost(player))
			return false;
		
		try
		{
			final Location origin = new Location(player.getX(), player.getY(), player.getZ());
			
			// Same things the normal cleanup would do, but that must not be left to the ghost.
			if (player.getParty() != null)
				player.getParty().removePartyMember(player, MessageType.EXPELLED);
			
			if (player.getPet() != null)
				player.getPet().unSummon(player);
			
			player.cancelActiveTrade();
			MonthlyOnlineRewardManager.getInstance().stopOnlineSession(player);
			
			// Register first, so the position saved by the autosave can always be fixed at the next login.
			_ghosts.put(player.getObjectId(), new GhostData(origin, System.currentTimeMillis()));
			saveGhost(player.getObjectId(), origin, player.isSitting());
			
			player.setIsInvul(true);
			
			// The client is detached, so the teleport finishes immediately (see Creature.teleToLocation).
			final int[] point = Config.GHOST_POINTS.get(Rnd.get(Config.GHOST_POINTS.size()));
			player.teleToLocation(new Location(point[0], point[1], point[2]), Config.GHOST_RANDOM_OFFSET);
			
			// The posture (standing/sitting) is kept exactly as it was when the player logged out.
			ThreadPool.schedule(() ->
			{
				if (isGhost(player))
					player.store(); // saves the town position; the original one is already in character_ghost
			}, 2000L);
			
			// Release the account, otherwise the login server refuses the next login ("account in use").
			if (accountName != null)
				LoginServerThread.getInstance().sendLogout(accountName);
			
			return true;
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: could not create ghost for " + player.getName(), e);
			_ghosts.remove(player.getObjectId());
			deleteGhost(player.getObjectId());
			return false;
		}
	}
	
	/**
	 * Removes a ghost from the world, saving the character at its ORIGINAL position (not the town one).
	 * @param ghost : The ghost Player.
	 */
	public void release(Player ghost)
	{
		final GhostData data = _ghosts.remove(ghost.getObjectId());
		deleteGhost(ghost.getObjectId());
		
		// Same pattern used for observer mode: change the position without moving between regions, so deleteMe() still removes the ghost from the town and stores the original position.
		if (data != null)
			ghost.setXYZInvisible(data._origin);
		
		final L2GameClient oldClient = ghost.getClient();
		ghost.setClient(null);
		if (oldClient != null)
			oldClient.releaseGhostClient();
		
		ghost.deleteMe();
	}
	
	/**
	 * Safety net, called after a character is loaded from the database: if a row still exists for it (ghost lost on a crash, feature disabled...), the character is put back at the original position.
	 * @param player : The Player just restored from the database.
	 */
	public void onCharacterRestored(Player player)
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			PreparedStatement ps = con.prepareStatement(LOAD_GHOST))
		{
			ps.setInt(1, player.getObjectId());
			try (ResultSet rs = ps.executeQuery())
			{
				if (rs.next())
					player.setXYZInvisible(rs.getInt("orig_x"), rs.getInt("orig_y"), rs.getInt("orig_z"));
				else
					return;
			}
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: could not check ghost row of " + player.getName(), e);
			return;
		}
		
		deleteGhost(player.getObjectId());
	}
	
	private static boolean canBecomeGhost(Player p)
	{
		if (p.isInOlympiadMode() || p.isFestivalParticipant() || p.isInJail() || p.isInObserverMode() || p.isInDuel() || p.getVehicle() != null || p.isAlikeDead())
			return false;
		
		// A fighter or a flagged/PK player must not escape through the ghost (it is invulnerable).
		if (p.isInCombat() || p.getPvpFlag() != 0 || p.getKarma() > 0)
			return false;
		
		if (p.getInstanceId() != 0 || p.isInsideZone(ZoneId.NO_RESTART) || p.isInsideZone(ZoneId.SIEGE) || p.isInsideZone(ZoneId.JAIL))
			return false;
		
		if (p.isInDiceEvent() || p._inEventTvT || p._inEventCTF || p._inEventHG || p._inEventDomi || p._inEventDM || p._inEventKTB)
			return false;
		
		return true;
	}
	
	private void restoreGhosts()
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			Statement st = con.createStatement();
			ResultSet rs = st.executeQuery(LOAD_GHOSTS))
		{
			while (rs.next())
			{
				final int charId = rs.getInt("char_id");
				final Location origin = new Location(rs.getInt("orig_x"), rs.getInt("orig_y"), rs.getInt("orig_z"));
				final long time = rs.getLong("ghost_time");
				final boolean sitting = rs.getInt("sitting") == 1;
				
				// Expired while the server was down: just put the character back where it was.
				if (Config.GHOST_MAX_HOURS > 0 && time + Config.GHOST_MAX_HOURS * 3600000L <= System.currentTimeMillis())
				{
					moveCharacter(charId, origin);
					deleteGhost(charId);
					continue;
				}
				
				final Player player = Player.restore(charId);
				if (player == null)
				{
					deleteGhost(charId);
					continue;
				}
				
				// Same sequence used by OfflineStoresData for offline traders, but WITHOUT registering the account in the login server.
				if (sitting)
					player.sitDown();
				
				player.setOnlineStatus(true, false);
				World.getInstance().addPlayer(player);
				
				final L2GameClient client = new L2GameClient(null);
				client.setDetached(true);
				player.setClient(client);
				client.setActiveChar(player);
				client.setAccountName(player.getAccountNamePlayer());
				player.setOnlineStatus(true, true);
				client.setState(GameClientState.IN_GAME);
				player.setIsInvul(true);
				applyLoginAppearance(player);
				player.spawnMe();
				
				_ghosts.put(charId, new GhostData(origin, time));
			}
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: error while restoring ghosts.", e);
		}
	}
	
	/**
	 * A ghost restored at boot never goes through EnterWorld, which is where the visual state is set (it is not stored in the database): hero aura, VIP colors and the name/title color by PvP count. Same order as EnterWorld.
	 * @param p : The restored Player.
	 */
	private static void applyLoginAppearance(Player p)
	{
		if (Hero.getInstance().getHeroes() != null && Hero.getInstance().getHeroes().containsKey(p.getObjectId()))
			p.setHero(true);
		
		p.restoreItemHero();
		
		if (Config.ALLOW_VIP_NCOLOR && p.isVip())
			p.getAppearance().setNameColor(Config.VIP_NCOLOR);
		
		if (Config.ALLOW_VIP_TCOLOR && p.isVip())
			p.getAppearance().setTitleColor(Config.VIP_TCOLOR);
		
		p.setNameColorsDueToPVP();
	}
	
	private void releaseExpired()
	{
		if (Config.GHOST_MAX_HOURS <= 0)
			return;
		
		final long limit = System.currentTimeMillis() - Config.GHOST_MAX_HOURS * 3600000L;
		for (Map.Entry<Integer, GhostData> entry : _ghosts.entrySet())
		{
			if (entry.getValue()._time > limit)
				continue;
			
			final Player ghost = World.getInstance().getPlayer(entry.getKey());
			if (ghost != null && isGhost(ghost))
				release(ghost);
			else
			{
				_ghosts.remove(entry.getKey());
				deleteGhost(entry.getKey());
			}
		}
	}
	
	private static void saveGhost(int charId, Location origin, boolean sitting)
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			PreparedStatement ps = con.prepareStatement(SAVE_GHOST))
		{
			ps.setInt(1, charId);
			ps.setInt(2, origin.getX());
			ps.setInt(3, origin.getY());
			ps.setInt(4, origin.getZ());
			ps.setLong(5, System.currentTimeMillis());
			ps.setInt(6, sitting ? 1 : 0);
			ps.execute();
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: could not save ghost " + charId, e);
		}
	}
	
	private static void deleteGhost(int charId)
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			PreparedStatement ps = con.prepareStatement(DELETE_GHOST))
		{
			ps.setInt(1, charId);
			ps.execute();
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: could not delete ghost " + charId, e);
		}
	}
	
	private static void moveCharacter(int charId, Location loc)
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			PreparedStatement ps = con.prepareStatement(MOVE_CHARACTER))
		{
			ps.setInt(1, loc.getX());
			ps.setInt(2, loc.getY());
			ps.setInt(3, loc.getZ());
			ps.setInt(4, charId);
			ps.execute();
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "GhostLogoutManager: could not move character " + charId, e);
		}
	}
	
	public static GhostLogoutManager getInstance()
	{
		return SingletonHolder.INSTANCE;
	}
	
	private static class SingletonHolder
	{
		protected static final GhostLogoutManager INSTANCE = new GhostLogoutManager();
	}
}
