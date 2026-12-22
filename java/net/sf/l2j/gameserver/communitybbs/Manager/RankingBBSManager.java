package net.sf.l2j.gameserver.communitybbs.Manager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.StringTokenizer;
import java.util.logging.Level;

import net.sf.l2j.commons.lang.StringUtil;

import custom.raidlist.RaidRotationManager;
import net.sf.l2j.L2DatabaseFactory;
import net.sf.l2j.gameserver.data.NpcTable;
import net.sf.l2j.gameserver.data.sql.ClanTable;
import net.sf.l2j.gameserver.data.xml.PlayerData;
import net.sf.l2j.gameserver.instancemanager.RaidBossSpawnManager;
import net.sf.l2j.gameserver.instancemanager.RaidBossSpawnManager.StatusEnum;
import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.actor.template.NpcTemplate;
import net.sf.l2j.gameserver.model.pledge.Clan;

/**
 * @author Junior Top rankings no Community Board (aba Favorites, bypass _bbsgetfav).
 */
public class RankingBBSManager extends BaseBBSManager
{
	private static final int LIMIT = 20;
	private static final int BOSSES_PER_PAGE = 12;
	private static final long CACHE_TIME = 5 * 60 * 1000;
	
	private static final String BUTTON = " width=75 height=21 back=\"L2UI_ch3.Btn1_normalOn\" fore=\"L2UI_ch3.Btn1_normal\">";
	private static final String LINE = "<img src=\"L2UI.SquareGray\" width=600 height=1>";
	
	private enum Ranking
	{
		PVP("PvP", "PvP Kills", "pvpkills"),
		PK("PK", "PK Kills", "pkkills"),
		ONLINE("Online", "Time Online", "onlinetime"),
		TASKS("Tasks", "Tasks Done", null),
		BOSSES("Bosses", "", ""); // Raid boss status, not a database ranking.
		
		private final String _tab;
		private final String _column;
		private final String _query;
		
		private Ranking(String tab, String column, String field)
		{
			_tab = tab;
			_column = column;
			
			// accesslevel = 0: deixa GMs e banidos fora do ranking.
			if (field == null)
				_query = "SELECT c.obj_Id, c.char_name, c.base_class, c.clanid, d.tasks_completed AS total FROM daily_tasks d INNER JOIN characters c ON c.obj_Id = d.player_id WHERE c.accesslevel = 0 AND d.tasks_completed > 0 ORDER BY total DESC, c.char_name LIMIT " + LIMIT;
			else if (field.isEmpty())
				_query = null;
			else
				_query = "SELECT obj_Id, char_name, base_class, clanid, " + field + " AS total FROM characters WHERE accesslevel = 0 AND " + field + " > 0 ORDER BY total DESC, char_name LIMIT " + LIMIT;
		}
	}
	
	private static final class Entry
	{
		private final int _objectId;
		private final String _name;
		private final int _classId;
		private final int _clanId;
		private final long _total;
		
		private Entry(ResultSet rs) throws SQLException
		{
			_objectId = rs.getInt("obj_Id");
			_name = rs.getString("char_name");
			_classId = rs.getInt("base_class");
			_clanId = rs.getInt("clanid");
			_total = rs.getLong("total");
		}
	}
	
	private final List<List<Entry>> _cache = new ArrayList<>();
	private final long[] _loadedAt = new long[Ranking.values().length];
	
	protected RankingBBSManager()
	{
		for (int i = 0; i < Ranking.values().length; i++)
			_cache.add(new ArrayList<>());
	}
	
	public static RankingBBSManager getInstance()
	{
		return SingletonHolder._instance;
	}
	
	@Override
	public void parseCmd(String command, Player activeChar)
	{
		final StringTokenizer st = new StringTokenizer(command, ";");
		st.nextToken();
		
		Ranking ranking = Ranking.PVP;
		if (st.hasMoreTokens())
		{
			final String tab = st.nextToken();
			for (Ranking value : Ranking.values())
			{
				if (value.name().equalsIgnoreCase(tab))
					ranking = value;
			}
		}
		
		if (ranking == Ranking.BOSSES)
		{
			int page = 1;
			if (st.hasMoreTokens())
			{
				try
				{
					page = Integer.parseInt(st.nextToken());
				}
				catch (NumberFormatException e)
				{
				}
			}
			showBosses(activeChar, page);
			return;
		}
		
		showRanking(activeChar, ranking);
	}
	
	private static final class BossRow
	{
		private final String _name;
		private final int _level;
		private final boolean _alive;
		private final long _respawnTime; // 0 = unknown
		
		private BossRow(String name, int level, boolean alive, long respawnTime)
		{
			_name = name;
			_level = level;
			_alive = alive;
			_respawnTime = respawnTime;
		}
	}
	
	/** Alive raid bosses first, then the dead ones by the nearest respawn. 
	 * @return */
	private static List<BossRow> loadBossRows()
	{
		final List<BossRow> rows = new ArrayList<>();
		final RaidBossSpawnManager manager = RaidBossSpawnManager.getInstance();
		
		for (int bossId : manager.getSpawns().keySet())
		{
			final NpcTemplate template = NpcTable.getInstance().getTemplate(bossId);
			if (template == null)
				continue;
			
			final StatusEnum status = manager.getRaidBossStatusId(bossId);
			rows.add(new BossRow(template.getName(), template.getLevel(), status == StatusEnum.ALIVE, (status == StatusEnum.ALIVE) ? 0 : manager.getRespawnTime(bossId)));
		}
		
		// Wanted boss of the rotation system.
		final RaidRotationManager rotation = RaidRotationManager.getInstance();
		if (rotation.isActive())
		{
			if (rotation.isBossAlive())
			{
				final NpcTemplate template = NpcTable.getInstance().getTemplate(rotation.getCurrentBossId());
				if (template != null)
					rows.add(new BossRow(template.getName() + " (Wanted)", template.getLevel(), true, 0));
			}
			else
				rows.add(new BossRow("Wanted Boss (rotation)", 0, false, rotation.getNextSpawnTime()));
		}
		
		rows.sort(Comparator.comparing((BossRow row) -> !row._alive).thenComparingLong(row -> row._respawnTime == 0 ? Long.MAX_VALUE : row._respawnTime).thenComparing(row -> row._name));
		return rows;
	}
	
	private static String formatRemaining(long respawnTime)
	{
		if (respawnTime <= 0)
			return "Unknown";
		
		final long seconds = (respawnTime - System.currentTimeMillis()) / 1000;
		if (seconds <= 0)
			return "Spawning...";
		
		return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m";
	}
	
	private void showBosses(Player activeChar, int page)
	{
		final List<BossRow> rows = loadBossRows();
		final int pages = Math.max(1, (rows.size() + BOSSES_PER_PAGE - 1) / BOSSES_PER_PAGE);
		page = Math.max(1, Math.min(page, pages));
		
		final StringBuilder sb = new StringBuilder(7000);
		sb.append("<html><body><br><center><table><tr>");
		for (Ranking value : Ranking.values())
			StringUtil.append(sb, "<td><button value=\"", value._tab, "\" action=\"bypass _bbsgetfav;", value.name(), "\"", BUTTON, "</td>");
		
		StringUtil.append(sb, "</tr></table><br><font color=\"LEVEL\">Raid Bosses</font><br>", LINE);
		sb.append("<table width=600><tr><td width=300>Boss</td><td width=60>Level</td><td width=240>Status</td></tr>");
		
		for (int i = (page - 1) * BOSSES_PER_PAGE; i < Math.min(rows.size(), page * BOSSES_PER_PAGE); i++)
		{
			final BossRow row = rows.get(i);
			StringUtil.append(sb, "<tr><td>", row._name, "</td><td>", (row._level > 0) ? String.valueOf(row._level) : "-", "</td><td>");
			if (row._alive)
				sb.append("<font color=\"00FF00\">Alive</font>");
			else
				StringUtil.append(sb, "<font color=\"FF6666\">Dead</font> - respawn in ", formatRemaining(row._respawnTime));
			sb.append("</td></tr>");
		}
		sb.append("</table>");
		
		if (rows.isEmpty())
			sb.append("<br>No raid bosses found.");
		
		if (pages > 1)
		{
			sb.append("<br><table><tr>");
			if (page > 1)
				StringUtil.append(sb, "<td><button value=\"Prev\" action=\"bypass _bbsgetfav;BOSSES;", page - 1, "\"", BUTTON, "</td>");
			StringUtil.append(sb, "<td>Page ", page, " / ", pages, "</td>");
			if (page < pages)
				StringUtil.append(sb, "<td><button value=\"Next\" action=\"bypass _bbsgetfav;BOSSES;", page + 1, "\"", BUTTON, "</td>");
			sb.append("</tr></table>");
		}
		
		StringUtil.append(sb, "<br>", LINE, "<br>Click the Bosses button again to refresh.</center></body></html>");
		
		separateAndSend(sb.toString(), activeChar);
	}
	
	/** Consulta o banco no maximo uma vez a cada CACHE_TIME por aba. 
	 * @param ranking 
	 * @return */
	private synchronized List<Entry> getEntries(Ranking ranking)
	{
		final int index = ranking.ordinal();
		if (System.currentTimeMillis() - _loadedAt[index] < CACHE_TIME)
			return _cache.get(index);
		
		final List<Entry> entries = new ArrayList<>(LIMIT);
		try (Connection con = L2DatabaseFactory.getInstance().getConnection();
			PreparedStatement ps = con.prepareStatement(ranking._query);
			ResultSet rs = ps.executeQuery())
		{
			while (rs.next())
				entries.add(new Entry(rs));
			
			_cache.set(index, entries);
		}
		catch (SQLException e)
		{
			_log.log(Level.WARNING, "RankingBBSManager: could not load " + ranking, e);
		}
		
		// Marca mesmo em caso de erro, para nao repetir a consulta a cada clique.
		_loadedAt[index] = System.currentTimeMillis();
		return _cache.get(index);
	}
	
	private void showRanking(Player activeChar, Ranking ranking)
	{
		final StringBuilder sb = new StringBuilder(7000);
		sb.append("<html><body><br><center><table><tr>");
		for (Ranking value : Ranking.values())
			StringUtil.append(sb, "<td><button value=\"", value._tab, "\" action=\"bypass _bbsgetfav;", value.name(), "\"", BUTTON, "</td>");
		
		StringUtil.append(sb, "</tr></table><br><font color=\"LEVEL\">Top ", LIMIT, " - ", ranking._tab, "</font><br>", LINE);
		sb.append("<table width=600><tr><td width=40>#</td><td width=160>Player</td><td width=170>Class</td><td width=140>Clan</td>");
		StringUtil.append(sb, "<td width=90>", ranking._column, "</td></tr>");
		
		final List<Entry> entries = getEntries(ranking);
		int position = 1;
		for (Entry entry : entries)
		{
			final Clan clan = (entry._clanId > 0) ? ClanTable.getInstance().getClan(entry._clanId) : null;
			final Player online = World.getInstance().getPlayer(entry._objectId);
			
			StringUtil.append(sb, "<tr><td>", position++, "</td><td>");
			if (online != null && !online.getAppearance().getInvisible())
				StringUtil.append(sb, "<a action=\"bypass _bbsloc;player;", entry._objectId, "\">", entry._name, "</a>");
			else
				sb.append(entry._name);
			
			StringUtil.append(sb, "</td><td>", PlayerData.getInstance().getClassNameById(entry._classId), "</td><td>", (clan != null) ? clan.getName() : "-", "</td><td>");
			if (ranking == Ranking.ONLINE)
				StringUtil.append(sb, entry._total / 3600, "h ", (entry._total % 3600) / 60, "m");
			else
				sb.append(entry._total);
			
			sb.append("</td></tr>");
		}
		sb.append("</table>");
		
		if (entries.isEmpty())
			sb.append("<br>No records yet.");
		
		StringUtil.append(sb, "<br>", LINE, "<br>Updated every 5 minutes.</center></body></html>");
		
		separateAndSend(sb.toString(), activeChar);
	}
	
	private static class SingletonHolder
	{
		protected static final RankingBBSManager _instance = new RankingBBSManager();
	}
}