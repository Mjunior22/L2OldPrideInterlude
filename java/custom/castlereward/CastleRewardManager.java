package custom.castlereward;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.sf.l2j.Config;
import net.sf.l2j.L2DatabaseFactory;
import net.sf.l2j.commons.concurrent.ThreadPool;
import net.sf.l2j.commons.random.Rnd;
import net.sf.l2j.gameserver.data.ItemTable;
import net.sf.l2j.gameserver.data.sql.ClanTable;
import net.sf.l2j.gameserver.instancemanager.CastleManager;
import net.sf.l2j.gameserver.model.entity.Castle;
import net.sf.l2j.gameserver.model.itemcontainer.ItemContainer;
import net.sf.l2j.gameserver.model.item.kind.Item;
import net.sf.l2j.gameserver.model.pledge.Clan;

/**
 * @author Junior
 *
 */
public class CastleRewardManager
{
private static final Logger LOGGER = Logger.getLogger(CastleRewardManager.class.getName());
	
	private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS castle_reward_log (id INT NOT NULL, last_reward BIGINT NOT NULL, PRIMARY KEY (id))";
	private static final String LOAD_LAST = "SELECT last_reward FROM castle_reward_log WHERE id=1";
	private static final String SAVE_LAST = "REPLACE INTO castle_reward_log (id,last_reward) VALUES (1,?)";
	
	protected CastleRewardManager()
	{
	}
	
	/**
	 * Called once by GameServer, after the castles and clans are loaded.
	 */
	public void load()
	{
		if (!Config.CASTLE_REWARD_ENABLE)
		{
			LOGGER.info("CastleRewardManager: disabled.");
			return;
		}
		
		final long interval = Math.max(1, Config.CASTLE_REWARD_INTERVAL_HOURS) * 3600000L;
		long last = 0;
		
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			Statement st = con.createStatement())
		{
			st.execute(CREATE_TABLE);
			
			try (ResultSet rs = st.executeQuery(LOAD_LAST))
			{
				if (rs.next())
					last = rs.getLong("last_reward");
			}
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "CastleRewardManager: could not load the last reward time.", e);
		}
		
		// First run: one interval from now. Otherwise: when the interval since the last reward ends (at least 1 minute after the boot, so the server is fully up).
		final long now = System.currentTimeMillis();

		// First run: store the starting point now, so a server restart before the first reward does not reset the 24h counter.
		if (last == 0)
		{
			saveLastRewardTime();
			last = now;
		}
		final long delay = Math.max(60000L, last + interval - now);
		
		ThreadPool.scheduleAtFixedRate(this::rewardAll, delay, interval);
		
		if (Config.CASTLE_REWARD_BASE.isEmpty() && Config.CASTLE_REWARD_BY_CASTLE.values().stream().allMatch(List::isEmpty))
			LOGGER.warning("CastleRewardManager: enabled, but no items are configured (CastleRewardBase / CastleReward1..9 in L2OldPride.ini).");
		
		LOGGER.info("CastleRewardManager: next reward in " + (delay / 60000L) + " minute(s), every " + Config.CASTLE_REWARD_INTERVAL_HOURS + " hour(s).");
	}
	
	/**
	 * Gives the reward to every clan that owns a castle right now.
	 */
	public void rewardAll()
	{
		try
		{
			int rewarded = 0;
			for (Castle castle : CastleManager.getInstance().getCastles())
			{
				if (castle.getOwnerId() <= 0)
					continue;
				
				final Clan clan = ClanTable.getInstance().getClan(castle.getOwnerId());
				if (clan != null && giveReward(clan, castle))
					rewarded++;
			}
			
			saveLastRewardTime();
			LOGGER.info("CastleRewardManager: " + rewarded + " clan(s) rewarded.");
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "CastleRewardManager: error while rewarding clans.", e);
		}
	}
	
	private static boolean giveReward(Clan clan, Castle castle)
	{
		final ItemContainer warehouse = clan.getWarehouse();
		if (warehouse == null)
			return false;
		
		// Items for all castles, then items only for this castle.
		giveList(warehouse, Config.CASTLE_REWARD_BASE);
		giveList(warehouse, Config.CASTLE_REWARD_BY_CASTLE.get(castle.getCastleId()));
		
		clan.broadcastToOnlineMembers("[Castle] " + castle.getName() + " daily reward was delivered to the clan warehouse.");
		return true;
	}
	
	/**
	 * @param warehouse : The clan warehouse.
	 * @param rewards : List of {itemId, count, chance%}. Can be null.
	 */
	private static void giveList(ItemContainer warehouse, List<int[]> rewards)
	{
		if (rewards == null)
			return;
		
		for (int[] reward : rewards)
		{
			final int itemId = reward[0];
			final int count = reward[1];
			final int chance = reward[2];
			
			if (chance < 100 && Rnd.get(100) >= chance)
				continue;
			
			final Item template = ItemTable.getInstance().getTemplate(itemId);
			if (template == null)
			{
				LOGGER.warning("CastleRewardManager: item " + itemId + " does not exist, skipped.");
				continue;
			}
			
			// ItemContainer.addItem creates a single non-stackable item when MULTIPLE_ITEM_DROP is off, so add them one by one.
			if (template.isStackable())
				warehouse.addItem("CastleReward", itemId, count, null, null);
			else
				for (int i = 0; i < count; i++)
					warehouse.addItem("CastleReward", itemId, 1, null, null);
		}
	}
	
	private static void saveLastRewardTime()
	{
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			PreparedStatement ps = con.prepareStatement(SAVE_LAST))
		{
			ps.setLong(1, System.currentTimeMillis());
			ps.execute();
		}
		catch (Exception e)
		{
			LOGGER.log(Level.WARNING, "CastleRewardManager: could not save the last reward time.", e);
		}
	}
	
	public static CastleRewardManager getInstance()
	{
		return SingletonHolder.INSTANCE;
	}
	
	private static class SingletonHolder
	{
		protected static final CastleRewardManager INSTANCE = new CastleRewardManager();
	}
}
