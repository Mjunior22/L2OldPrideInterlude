package custom.teleportcancel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.network.serverpackets.ActionFailed;
import net.sf.l2j.gameserver.network.serverpackets.MagicSkillCanceld;

/**
 * Keeps the pending teleport (Gem / Gatekeeper escape animation) of each player, so that ESC can cancel it.
 */
public final class TeleportCancelManager
{
	private static final Map<Integer, ScheduledFuture<?>> PENDING = new ConcurrentHashMap<>();
	
	private TeleportCancelManager()
	{
	}
	
	/**
	 * Registers the scheduled teleport of the player.
	 * @param player : The teleporting player.
	 * @param task : The scheduled teleport task.
	 */
	public static void register(Player player, ScheduledFuture<?> task)
	{
		PENDING.put(player.getObjectId(), task);
	}
	
	/**
	 * Called when the teleport finishes by itself.
	 * @param player : The teleporting player.
	 */
	public static void clear(Player player)
	{
		PENDING.remove(player.getObjectId());
	}
	
	/**
	 * Cancels the pending teleport of the player, if any.
	 * @param player : The player who pressed ESC.
	 * @return true if a teleport was cancelled.
	 */
	public static boolean cancel(Player player)
	{
		final ScheduledFuture<?> task = PENDING.remove(player.getObjectId());
		if (task == null || task.isDone())
			return false;
		
		task.cancel(false);
		player.setSkillCast(null);
		player.enableAllSkills();
		player.setIsCastingNow(false);
		player.broadcastPacket(new MagicSkillCanceld(player.getObjectId()));
		player.sendMessage("Teleport cancelled.");
		player.sendPacket(ActionFailed.STATIC_PACKET);
		return true;
	}
}