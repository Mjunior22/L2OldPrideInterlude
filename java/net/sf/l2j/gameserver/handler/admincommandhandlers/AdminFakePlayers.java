package net.sf.l2j.gameserver.handler.admincommandhandlers;

import phantom.FakePlayer;
import phantom.FakePlayerManager;
import phantom.roster.FakeBotData;
import phantom.roster.FakeRoster;

import java.util.StringTokenizer;

import net.sf.l2j.gameserver.handler.IAdminCommandHandler;
import net.sf.l2j.gameserver.model.actor.instance.Player;

public class AdminFakePlayers implements IAdminCommandHandler
{
	private static final String[] ADMIN_COMMANDS =
	{
		"admin_robot",
		"admin_deleterobot",
		"admin_deleteAllrobots"
	};
	
	@Override
	public String[] getAdminCommandList()
	{
		return ADMIN_COMMANDS;
	}
	
	@Override
	public boolean useAdminCommand(String command, Player activeChar)
	{
		if (activeChar.getAccessLevel().getLevel() < 1)
			return false;
		
		final StringTokenizer st = new StringTokenizer(command, " ");
		final String cmd = st.nextToken();
		final FakeRoster roster = FakeRoster.getInstance();
		
		if (cmd.equals("admin_robot"))
		{
			final String sub = st.hasMoreTokens() ? st.nextToken().toLowerCase() : "status";
			switch (sub)
			{
				case "status":
					showStatus(activeChar);
					break;
				
				case "reload":
					roster.reload();
					activeChar.sendMessage("Fake players reloaded from the database.");
					showStatus(activeChar);
					break;
				
				case "spawn":
				{
					final int slot = parseSlot(st);
					if (slot < 1)
					{
						activeChar.sendMessage("Usage: //robot spawn <slot>");
						break;
					}
					
					final FakePlayer bot = roster.spawn(slot, activeChar.getX(), activeChar.getY(), activeChar.getZ());
					if (bot == null)
						activeChar.sendMessage("Slot " + slot + " does not exist, is disabled, or is already spawned.");
					else
					{
						// Behaves like a PvP bot (fights and revives) so it does not just stand there.
						bot.setFakePvp(true);
						bot.assignDefaultAI();
						activeChar.sendMessage("Spawned " + bot.getName() + " as a PvP bot.");
					}
					break;
				}
				
				case "despawn":
				{
					if (st.hasMoreTokens())
					{
						final String arg = st.nextToken();
						if (arg.equalsIgnoreCase("all"))
						{
							roster.despawnAll();
							activeChar.sendMessage("All fake players despawned.");
							break;
						}
						
						try
						{
							roster.despawn(Integer.parseInt(arg));
							activeChar.sendMessage("Slot " + arg + " despawned.");
							break;
						}
						catch (NumberFormatException e)
						{
						}
					}
					activeChar.sendMessage("Usage: //robot despawn <slot|all>");
					break;
				}
				
				case "info":
				{
					final int slot = parseSlot(st);
					final FakePlayer bot = slot < 1 ? null : roster.getActive(slot);
					if (bot == null)
					{
						activeChar.sendMessage("Usage: //robot info <slot> (the bot must be in the world).");
						break;
					}
					activeChar.sendMessage(bot.getName() + ": state=" + roster.getState(slot) + ", ai=" + (bot.getFakeAi() == null ? "NONE" : bot.getFakeAi().getClass().getSimpleName()) + ", busy=" + (bot.getFakeAi() != null && bot.getFakeAi().isBusyThinking()));
					activeChar.sendMessage("  tvt=" + bot._inEventTvT + " team=" + bot._teamNameTvT + " (TvT started=" + events.oldpride.TvT._started + "), dm=" + bot._inEventDM + ", ktb=" + bot.isFakeKTBEvent());
					activeChar.sendMessage("  target=" + (bot.getTarget() == null ? "none" : bot.getTarget().getName()) + ", intention=" + bot.getAI().getIntention() + ", moving=" + bot.isMoving() + ", paralyzed=" + bot.isParalyzed() + ", dead=" + bot.isDead() + ", peaceZone=" + bot.isInsideZone(net.sf.l2j.gameserver.model.zone.ZoneId.PEACE));
					break;
				}
				
				case "pvp":
				{
					final String arg = st.hasMoreTokens() ? st.nextToken().toLowerCase() : "";
					if (arg.equals("start"))
					{
						roster.startPvp(0);
						activeChar.sendMessage(roster.isPvpRunning() ? "PvP bots started." : "PvP bots are disabled (EnableFakePvP).");
					}
					else if (arg.equals("stop"))
					{
						roster.stopPvp();
						activeChar.sendMessage("PvP bots stopped and removed.");
					}
					else
						activeChar.sendMessage("Usage: //robot pvp <start|stop>");
					break;
				}
				
				default:
					activeChar.sendMessage("Usage: //robot [status|info <slot>|reload|spawn <slot>|despawn <slot|all>|pvp <start|stop>]");
					break;
			}
		}
		
		else if (cmd.equals("admin_deleterobot"))
		{
			if (activeChar.getTarget() instanceof FakePlayer)
			{
				final FakePlayer bot = (FakePlayer) activeChar.getTarget();
				final String name = bot.getName();
				bot.despawnPlayer();
				activeChar.sendMessage("Despawned " + name + ".");
			}
			else
				activeChar.sendMessage("Target a fake player first.");
		}
		else if (cmd.equals("admin_deleteAllrobots"))
		{
			int counter = 0;
			for (FakePlayer fakePlayer : FakePlayerManager.getFakePlayers())
			{
				counter++;
				fakePlayer.despawnPlayer();
			}
			activeChar.sendMessage("A total of " + counter + " fake players have been kicked.");
		}
		
		return true;
	}
	
	private static int parseSlot(StringTokenizer st)
	{
		try
		{
			return st.hasMoreTokens() ? Integer.parseInt(st.nextToken()) : 0;
		}
		
		catch (NumberFormatException e)
		{
			return 0;
		}
	}
	
	private static void showStatus(Player activeChar)
	{
		final FakeRoster roster = FakeRoster.getInstance();
		
		activeChar.sendMessage("Fake players: " + roster.getBots().size() + " in the roster, " + FakePlayerManager.getFakePlayersCount() + " in the world, PvP " + (roster.isPvpRunning() ? "ON" : "OFF") + ".");
		
		for (FakeBotData d : roster.getBots())
			activeChar.sendMessage("[" + d.slot + "] " + d.name + " - " + roster.getState(d.slot) + " (pvp=" + (d.pvp ? 1 : 0) + ", peace=" + (d.peace ? 1 : 0) + ", events=" + (d.events ? 1 : 0) + ", grade " + d.grade + ", enchant weapon/armor/jewel/tattoo +" + d.enchantFor("WEAPON") + "/" + d.enchantFor("ARMOR") + "/" + d.enchantFor("JEWEL") + "/" + d.enchantFor("TATTOO") + ")");
	}
}