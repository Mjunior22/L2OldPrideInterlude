package net.sf.l2j.gameserver.communitybbs.Manager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.StringTokenizer;
import java.util.logging.Level;

import net.sf.l2j.commons.lang.StringUtil;

import net.sf.l2j.L2DatabaseFactory;
import net.sf.l2j.gameserver.data.sql.ClanTable;
import net.sf.l2j.gameserver.data.xml.PlayerData;
import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.pledge.Clan;

/**
 * @author Junior Top rankings no Community Board (aba Favorites, bypass _bbsgetfav).
 */
public class RankingBBSManager extends BaseBBSManager
{
	private static final int LIMIT = 20;
	private static final long CACHE_TIME = 5 * 60 * 1000;
	
	private static final String BUTTON = " width=75 height=21 back=\"L2UI_ch3.Btn1_normalOn\" fore=\"L2UI_ch3.Btn1_normal\">";
	private static final String LINE = "<img src=\"L2UI.SquareGray\" width=600 height=1>";
	
	private enum Ranking
	{
		PVP("PvP", "PvP Kills", "pvpkills"),
		PK("PK", "PK Kills", "pkkills"),
		ONLINE("Online", "Time Online", "onlinetime"),
		TASKS("Tasks", "Tasks Done", null);
		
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
		
		showRanking(activeChar, ranking);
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
