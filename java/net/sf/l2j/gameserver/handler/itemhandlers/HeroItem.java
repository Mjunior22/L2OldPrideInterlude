package net.sf.l2j.gameserver.handler.itemhandlers;

import java.util.concurrent.TimeUnit;

import net.sf.l2j.gameserver.handler.IItemHandler;
import net.sf.l2j.gameserver.model.actor.Playable;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.item.instance.ItemInstance;
import net.sf.l2j.gameserver.network.serverpackets.SocialAction;

/**
 * @author Junior
 */
public class HeroItem implements IItemHandler
{
	/** Duration of the Hero status granted by this item. */
	private static final int DURATION_DAYS = 7;
	
	@Override
	public void useItem(Playable playable, ItemInstance item, boolean forceUse)
	{
		if (!(playable instanceof Player))
			return;
		
		Player activeChar = (Player) playable;
		
		if (activeChar.isHero())
		{
			activeChar.sendMessage("You are already Hero!");
			return;
		}
		
		if (!activeChar.destroyItem("Consume", item, 1, activeChar, true))
			return;
		
		activeChar.broadcastPacket(new SocialAction(activeChar, 16));
		activeChar.startItemHero(TimeUnit.DAYS.toMillis(DURATION_DAYS));
		activeChar.sendMessage("You are now a Hero for " + DURATION_DAYS + " days. You are granted with Hero status and Hero skills.");
	}
}
