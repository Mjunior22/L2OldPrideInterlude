package net.sf.l2j.gameserver.communitybbs.Manager;

import java.util.ArrayList;
import java.util.List;

import net.sf.l2j.commons.lang.StringUtil;

import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.item.instance.ItemInstance;
import net.sf.l2j.gameserver.model.itemcontainer.Inventory;

/**
 * @author Junior
 */
public class OnlinePlayersBBS
{
	// 40 nomes cabem com folga no limite de HTML do Community Board.
	private static final int PAGE_SIZE = 40;
	private static final int PER_ROW = 4;
	// false: o level so aparece para o proprio player e para GMs.
	private static final boolean SHOW_LEVEL = false;
	private static final String HIDE_MEMO = "cbHideEquip";
	
	private static final String BUTTON = " width=75 height=21 back=\"L2UI_ch3.Btn1_normalOn\" fore=\"L2UI_ch3.Btn1_normal\">";
	private static final String LINE = "<img src=\"L2UI.SquareGray\" width=600 height=1>";
	
	private static final int[] SLOTS =
	{
		Inventory.PAPERDOLL_RHAND,
		Inventory.PAPERDOLL_LHAND,
		Inventory.PAPERDOLL_HEAD,
		Inventory.PAPERDOLL_CHEST,
		Inventory.PAPERDOLL_LEGS,
		Inventory.PAPERDOLL_GLOVES,
		Inventory.PAPERDOLL_FEET,
		Inventory.PAPERDOLL_NECK,
		Inventory.PAPERDOLL_REAR,
		Inventory.PAPERDOLL_LEAR,
		Inventory.PAPERDOLL_RFINGER,
		Inventory.PAPERDOLL_LFINGER,
		Inventory.PAPERDOLL_HAIR,
		Inventory.PAPERDOLL_FACE,
		Inventory.PAPERDOLL_UNDER,
		Inventory.PAPERDOLL_BACK
	};
	
	// Mesma ordem de SLOTS.
	private static final String[] SLOT_NAMES =
	{
		"Weapon",
		"Shield",
		"Helm",
		"Armor",
		"Leggings",
		"Gloves",
		"Boots",
		"Necklace",
		"R. Earring",
		"L. Earring",
		"R. Ring",
		"L. Ring",
		"Hair",
		"Face",
		"Underwear",
		"Back"
	};
	
	private OnlinePlayersBBS()
	{
	}
	
	public static void showList(Player viewer, int page)
	{
		final List<Player> players = new ArrayList<>();
		for (Player player : World.getInstance().getPlayers())
		{
			if (isVisibleTo(player, viewer))
				players.add(player);
		}
		players.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
		
		final int pages = Math.max(1, (players.size() + PAGE_SIZE - 1) / PAGE_SIZE);
		page = Math.max(1, Math.min(page, pages));
		
		final StringBuilder sb = new StringBuilder(6000);
		StringUtil.append(sb, "<html><body><br><center><table width=600><tr><td width=450>Players online: <font color=\"LEVEL\">", players.size(), "</font></td>");
		StringUtil.append(sb, "<td width=150 align=right><button value=\"Castles\" action=\"bypass _bbsloc;castles\"", BUTTON, "</td></tr></table>", LINE, "<br><table width=600>");
		
		final int start = (page - 1) * PAGE_SIZE;
		final int end = Math.min(start + PAGE_SIZE, players.size());
		for (int i = start; i < end; i++)
		{
			final Player player = players.get(i);
			if ((i - start) % PER_ROW == 0)
				sb.append("<tr>");
			
			StringUtil.append(sb, "<td width=150><a action=\"bypass _bbsloc;player;", player.getObjectId(), "\">");
			if (player.isGM())
				StringUtil.append(sb, "<font color=\"LEVEL\">", player.getName(), "</font>");
			else
				sb.append(player.getName());
			sb.append("</a></td>");
			
			if ((i - start) % PER_ROW == PER_ROW - 1 || i == end - 1)
				sb.append("</tr>");
		}
		
		StringUtil.append(sb, "</table><br>", LINE, "<table width=600><tr><td width=200 align=right>");
		if (page > 1)
			StringUtil.append(sb, "<button value=\"Prev\" action=\"bypass _bbsloc;page;", page - 1, "\"", BUTTON);
		StringUtil.append(sb, "</td><td width=200 align=center>Page ", page, " / ", pages, "</td><td width=200>");
		if (page < pages)
			StringUtil.append(sb, "<button value=\"Next\" action=\"bypass _bbsloc;page;", page + 1, "\"", BUTTON);
		sb.append("</td></tr></table></center></body></html>");
		
		BaseBBSManager.separateAndSend(sb.toString(), viewer);
	}
	
	public static void showPlayer(Player viewer, int objectId)
	{
		final Player target = World.getInstance().getPlayer(objectId);
		
		final StringBuilder sb = new StringBuilder(5000);
		sb.append("<html><body><br><center>");
		
		if (target == null || !isVisibleTo(target, viewer))
			sb.append("This player is no longer online.<br>");
		else
		{
			final boolean self = target == viewer;
			final boolean fullAccess = self || viewer.isGM();
			
			StringUtil.append(sb, "<font color=\"LEVEL\">", target.getName(), "</font> (", target.getAppearance().getSex(), " ", target.getTemplate().getClassName(), ")<br>");
			
			sb.append("<table width=500>");
			StringUtil.append(sb, "<tr><td width=250>Level: ", (SHOW_LEVEL || fullAccess) ? String.valueOf(target.getLevel()) : "-", "</td><td width=250>Clan: ", (target.getClan() != null) ? target.getClan().getName() : "-", "</td></tr>");
			StringUtil.append(sb, "<tr><td>PvP / PK: ", target.getPvpKills(), " / ", target.getPkKills(), "</td><td></td></tr>");
			StringUtil.append(sb, "</table><br>", LINE, "<br>");
			
			if (isHidingEquipment(target) && !fullAccess)
				sb.append("This player has hidden the equipment.<br>");
			else
				appendEquipment(sb, target.getInventory());
			
			if (self)
				StringUtil.append(sb, "<br><button value=\"", isHidingEquipment(target) ? "Show gear" : "Hide gear", "\" action=\"bypass _bbsloc;toggle\"", BUTTON);
		}
		
		StringUtil.append(sb, "<br><button value=\"Back\" action=\"bypass _bbsloc\"", BUTTON, "</center></body></html>");
		
		BaseBBSManager.separateAndSend(sb.toString(), viewer);
	}
	
	/** Liga/desliga a ocultacao do proprio equipamento. Fica salvo em character_memo. 
	 * @param player */
	public static void toggleHide(Player player)
	{
		player.getMemos().set(HIDE_MEMO, !isHidingEquipment(player));
		player.getMemos().storeMe();
		showPlayer(player, player.getObjectId());
	}
	
	private static boolean isHidingEquipment(Player player)
	{
		return player.getMemos().getBool(HIDE_MEMO, false);
	}
	
	/** GMs invisiveis (ou qualquer player invisivel) so aparecem para GMs. 
	 * @param target 
	 * @param viewer 
	 * @return */
	private static boolean isVisibleTo(Player target, Player viewer)
	{
		return target == viewer || viewer.isGM() || !target.getAppearance().getInvisible();
	}
	
	private static void appendEquipment(StringBuilder sb, Inventory inventory)
	{
		sb.append("<table width=600>");
		
		int column = 0;
		for (int i = 0; i < SLOTS.length; i++)
		{
			final ItemInstance item = inventory.getPaperdollItem(SLOTS[i]);
			
			if (column == 0)
				sb.append("<tr>");
			
			StringUtil.append(sb, "<td width=80 align=right><font color=\"LEVEL\">", SLOT_NAMES[i], "</font></td><td width=220>");
			if (item == null)
				sb.append("-");
			else
			{
				StringUtil.append(sb, "<font color=\"", gradeColor(item), "\">");
				// Acessorios de cabeca (Hair/Face) aparecem sem o enchant.
				final boolean headAccessory = SLOTS[i] == Inventory.PAPERDOLL_HAIR || SLOTS[i] == Inventory.PAPERDOLL_FACE;
				if (!headAccessory && item.getEnchantLevel() > 0)
					StringUtil.append(sb, "+", item.getEnchantLevel(), " ");
				sb.append(item.getItem().getName());
				if (item.isAugmented())
					sb.append(" (aug)");
				if (item.isShadowItem())
					sb.append(" (shadow)");
				sb.append("</font>");
			}
			sb.append("</td>");
			
			column++;
			if (column == 2)
			{
				sb.append("</tr>");
				column = 0;
			}
		}
		
		if (column != 0)
			sb.append("</tr>");
		
		sb.append("</table>");
	}
	
	private static String gradeColor(ItemInstance item)
	{
		return switch (item.getItem().getCrystalType())
		{
			case S -> "FF9933";
			case A -> "FFFF00";
			case B -> "00FF00";
			case C -> "00FFFF";
			default -> "FFFFFF";
		};
	}
}
