package net.sf.l2j.gameserver.model.actor.instance;

import net.sf.l2j.gameserver.data.ItemTable;
import net.sf.l2j.gameserver.model.actor.template.NpcTemplate;
import net.sf.l2j.gameserver.network.serverpackets.ActionFailed;
import net.sf.l2j.gameserver.network.serverpackets.NpcHtmlMessage;

import events.oldpride.ktb.KTBConfig;
import events.oldpride.ktb.KTBEvent;

/**
 * @author Junior
 *
 */
public class EventManager extends Folk
{
	private static final String EVENT_NAME = "Kill The Boss";
	private static final String EVENT_DESCRIPTION = "Defeat the Raid Boss!";
	
	private static final String DECO = "<center><img src=\"L2UI_CH3.herotower_deco\" width=256 height=32></center><br1>";

	public EventManager(int objectId, NpcTemplate template)
	{
		super(objectId, template);
	}
	
	@Override
	public void onBypassFeedback(Player player, String command)
	{
		KTBEvent.onBypass(command, player);
	}

	@Override
	public void showChatWindow(Player player, int val)
	{
		if (player == null)
			return;
		
		// Same layout as the TvT registration window (see TvT.showEventHtml).
		final StringBuilder sb = new StringBuilder("<html><title>KTB</title><body>");
		sb.append(DECO);
		sb.append("<center><font color=\"LEVEL\">Current event:</font></center><br1>");
		sb.append("<center>Name: &nbsp;<font color=\"1E90FF\">" + EVENT_NAME + "</font></center><br1>");
		sb.append("<center>Description:&nbsp;<font color=\"1E90FF\">" + EVENT_DESCRIPTION + "</font></center><br>");
		
		if (KTBEvent.isParticipating())
			appendRegistration(sb, player);
		else if (KTBEvent.isStarting() || KTBEvent.isStarted())
		{
			sb.append("<center>" + EVENT_NAME + " match is in progress.</center>");
			sb.append("<center>Joined Players: <font color=\"1E90FF\">" + KTBEvent.getPlayerCounts() + "</font></center><br>");
		}
		else
			sb.append("<center>Wait till the admin/gm start the participation.</center>");
		
		sb.append("</body></html>");
		
		final NpcHtmlMessage html = new NpcHtmlMessage(getObjectId());
		html.setHtml(sb.toString());
		player.sendPacket(html);
		player.sendPacket(ActionFailed.STATIC_PACKET);
	}
	
	private void appendRegistration(StringBuilder sb, Player player)
	{
		final int minLevel = KTBConfig.KTB_EVENT_MIN_LVL;
		final int maxLevel = KTBConfig.KTB_EVENT_MAX_LVL;
		
		if (KTBEvent.isPlayerParticipant(player.getObjectId()))
		{
			sb.append("<center><font color=\"LEVEL\">You participated already!</font></center><br>");
			sb.append("<center>Joined Players: <font color=\"1E90FF\">" + KTBEvent.getPlayerCounts() + "</font></center><br>");
			appendButton(sb, "Remove", "ktb_event_remove_participation");
		}
		else if (player.isCursedWeaponEquipped())
			sb.append("<center><font color=\"1E90FF\">You can't participate to this event with a cursed Weapon.</font></center><br>");
		else if (player.getLevel() < minLevel || player.getLevel() > maxLevel)
		{
			sb.append("<center>Your level: <font color=\"1E90FF\">" + player.getLevel() + "</font></center><br1>");
			sb.append("<center>Min. level: <font color=\"1E90FF\">" + minLevel + "</font></center><br1>");
			sb.append("<center>Max. level: <font color=\"1E90FF\">" + maxLevel + "</font></center><br>");
			sb.append("<center><font color=\"1E90FF\">You can't participate to this event.</font></center><br>");
		}
		else
		{
			sb.append("<center><font color=\"LEVEL\">You want to participate in the event?</font></center><br>");
			sb.append("<center>Min. level: <font color=\"1E90FF\">" + minLevel + "</font></center><br1>");
			sb.append("<center>Max. level: <font color=\"1E90FF\">" + maxLevel + "</font></center><br>");
			
			final String fee = KTBEvent.getParticipationFee();
			if (!fee.equals("-"))
				sb.append("<center>Participation fee: <font color=\"LEVEL\">" + fee + "</font></center><br>");
			
			appendButton(sb, "Join Event", "ktb_event_participation");
			sb.append("<center>Joined Players: <font color=\"1E90FF\">" + KTBEvent.getPlayerCounts() + "</font></center><br>");
			
			final int rewardId = KTBConfig.KTB_EVENT_PARTICIPANT_REWARD_ID;
			final int rewardCount = KTBConfig.KTB_EVENT_PARTICIPANT_REWARD_COUNT;
			if (rewardId > 0 && rewardCount > 0 && ItemTable.getInstance().getTemplate(rewardId) != null)
				sb.append("<center>Reward: <font color=\"LEVEL\">" + rewardCount + " " + ItemTable.getInstance().getTemplate(rewardId).getName() + "</font></center>");
		}
		
		sb.append(DECO);
	}
	
	private void appendButton(StringBuilder sb, String label, String command)
	{
		sb.append("<center><button value=\"" + label + "\" action=\"bypass -h npc_" + getObjectId() + "_" + command + "\" width=134 height=21 back=\"L2UI_ch3.bigbutton3_over\" fore=\"L2UI_ch3.bigbutton3\"></center>");
	}
}
