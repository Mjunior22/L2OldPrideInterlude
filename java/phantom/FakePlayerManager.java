package phantom;

import java.util.List;
import java.util.stream.Collectors;

import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.pledge.Clan;
import net.sf.l2j.gameserver.network.SystemMessageId;
import net.sf.l2j.gameserver.network.serverpackets.PledgeShowMemberListUpdate;
import net.sf.l2j.gameserver.network.serverpackets.SystemMessage;

import phantom.ai.check.CheckFakeManager;
import phantom.roster.FakeRoster;

/**
 * Entry point of the fake player system. The bots themselves (max 20, always the same) live in {@link FakeRoster}.
 */
public enum FakePlayerManager
{
	INSTANCE;
	
	private FakePlayerManager()
	{
		
	}
	
	public static void initialise()
	{
		FakePlayerTaskManager.INSTANCE.initialise();
		CheckFakeManager.getInstance();
		
		// Load the fixed roster from the database and start keeping the PvP city populated.
		FakeRoster.getInstance().load();
		FakeRoster.getInstance().startPvp();
		FakeRoster.getInstance().startPeace();
	}
	
	/** Starts the PvP bots (no-op if already running or if EnableFakePvP is off). */
	public static void startPvPBots()
	{
		FakeRoster.getInstance().startPvp(0);
	}
	
	/**
	* Gives an event one of the roster's bots at the given position (same bots every time, by slot order).
	 * @param x 
	 * @param y 
	 * @param z 
	* @return the bot, or null when no bot is available: callers must handle null.
	*/
	public static FakePlayer spawnEventPlayer(int x, int y, int z)
	{
		return FakeRoster.getInstance().acquireForEvent(x, y, z);
	}
	
	/** The event did not accept this bot: despawns it and makes the next request pick a different one. 
	 * @param bot */
	public static void rejectEventPlayer(FakePlayer bot)
	{
		FakeRoster.getInstance().rejectForEvent(bot);
	}
	
	public static void despawnFakePlayer(int objectId)
	{
		Player player = World.getInstance().getPlayer(objectId);
		if (player instanceof FakePlayer)
		{
			FakePlayer fakePlayer = (FakePlayer) player;
			fakePlayer.despawnPlayer();
		}
	}
	
	public static void handlePlayerClanOnSpawn(FakePlayer activeChar)
	{
		final Clan clan = activeChar.getClan();
		if (clan != null)
		{
			clan.getClanMember(activeChar.getObjectId()).setPlayerInstance(activeChar);
			
			final SystemMessage msg = SystemMessage.getSystemMessage(SystemMessageId.CLAN_MEMBER_S1_LOGGED_IN).addCharName(activeChar);
			final PledgeShowMemberListUpdate update = new PledgeShowMemberListUpdate(activeChar);
			
			// Send packets to others members.
			for (Player member : clan.getOnlineMembers())
			{
				if (member == activeChar)
					continue;
				
				member.sendPacket(msg);
				member.sendPacket(update);
			}
		}
	}
	
	public static int getFakePlayersCount()
	{
		return getFakePlayers().size();
	}
	
	public static List<FakePlayer> getFakePlayers()
	{
		return World.getInstance().getPlayers().stream().filter(x -> x instanceof FakePlayer).map(x -> (FakePlayer) x).collect(Collectors.toList());
	}
}