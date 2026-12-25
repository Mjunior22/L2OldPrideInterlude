package net.sf.l2j.gameserver.handler.itemhandlers;

import net.sf.l2j.commons.random.Rnd;

import net.sf.l2j.Config;
import net.sf.l2j.gameserver.handler.IItemHandler;
import net.sf.l2j.gameserver.model.actor.Playable;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.model.item.instance.ItemInstance;
import net.sf.l2j.gameserver.network.serverpackets.MagicSkillUse;

public class LuckyBox implements IItemHandler
{
	@Override
	public void useItem(Playable playable, ItemInstance item, boolean forceUse)
	{
		if (!(playable instanceof Player))
			return;
		
		Player activeChar = (Player) playable;
		
		if (activeChar.isOlympiadProtection())
		{
			activeChar.sendMessage("You can't do that.");
			return;
		}
		
		if (activeChar.getPvpFlag() != 0)
		{
			activeChar.sendMessage("You can't do that.");
			return;
		}
		
		if (activeChar.isInCombat())
		{
			activeChar.sendMessage("You can't do that.");
			return;
		}
		
		final int itemId = item.getItemId();
		final long itemCount = item.getCount();
		final double vipAmount = Config.VIP_DROP_RATE;
		if (itemCount > 0)
		{
			if (itemId == 9703)
			{
				playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
				if (activeChar.isVip())
				{
					activeChar.addItem("item", 6320, 7, activeChar, true);
					activeChar.addItem("item", 6321, 7, activeChar, true);
					activeChar.addItem("item", 9706, 6, activeChar, true);
					activeChar.addItem("item", 9780, 3, activeChar, true);
					activeChar.addItem("item", 1571, 1, activeChar, true);
				}
				else
				{
					activeChar.addItem("item", 6320, 5, activeChar, true);
					activeChar.addItem("item", 6321, 5, activeChar, true);
					activeChar.addItem("item", 9706, 3, activeChar, true);
					activeChar.addItem("item", 9780, 3, activeChar, true);
					activeChar.addItem("item", 1571, 1, activeChar, true);
				}
				MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
				activeChar.broadcastPacket(MSU);
			}
			
			if (itemId == 9704)
			{
				playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
				if (activeChar.isVip())
				{
					activeChar.addItem("item", 6320, 5, activeChar, true);
					activeChar.addItem("item", 6321, 5, activeChar, true);
					activeChar.addItem("item", 9706, 5, activeChar, true);
					activeChar.addItem("item", 9780, 2, activeChar, true);
				}
				else
				{
					activeChar.addItem("item", 6320, 3, activeChar, true);
					activeChar.addItem("item", 6321, 3, activeChar, true);
					activeChar.addItem("item", 9706, 3, activeChar, true);
					activeChar.addItem("item", 9780, 2, activeChar, true);
				}
				MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
				activeChar.broadcastPacket(MSU);
			}
			
			if (itemId == 9705)
			{
				playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
				if (activeChar.isVip())
				{
					activeChar.addItem("item", 6320, Rnd.get(2, 5), activeChar, true);
					activeChar.addItem("item", 6321, Rnd.get(2, 5), activeChar, true);
					activeChar.addItem("item", 9706, Rnd.get(2, 5), activeChar, true);
					activeChar.addItem("item", 9780, 2, activeChar, true);
				}
				else
				{
					activeChar.addItem("item", 6320, Rnd.get(1, 2), activeChar, true);
					activeChar.addItem("item", 6321, Rnd.get(1, 2), activeChar, true);
					activeChar.addItem("item", 9706, Rnd.get(1, 2), activeChar, true);
					activeChar.addItem("item", 9780, 2, activeChar, true);
				}
				MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
				activeChar.broadcastPacket(MSU);
			}
			
			if (itemId == 9710) // MASS REWARD
			{
				switch (Rnd.get(0, 2))
				{
					case 0:
						if (Rnd.get(1000000) < 1000000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6392, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 6321, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 3487, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 3 * vipAmount : 2), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 1:
						if (Rnd.get(1000000) < 50000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6392, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 6321, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 3487, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9757, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9759, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 2:
						if (Rnd.get(1000000) < 20000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6392, (int) (activeChar.isVip() ? 3 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 6321, (int) (activeChar.isVip() ? 20 * vipAmount : 20), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 3487, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9757, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9759, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 5011, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
				}
			}
			
			if (itemId == 9711) // LAST HIT REWARD
			{
				switch (Rnd.get(0, 4))
				{
					case 0:
						if (Rnd.get(1000000) < 1000000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6392, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 3 * vipAmount : 3), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 75 * vipAmount : 75), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 1:
						if (Rnd.get(1000000) < 350000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 3 * vipAmount : 3), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 75 * vipAmount : 75), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9774, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9740, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9741, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 2:
						if (Rnd.get(1000000) < 120000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9779, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 3:
						if (Rnd.get(1000000) < 75000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9755, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 5011, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 4:
						if (Rnd.get(1000000) < 50000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9779, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9755, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 5011, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
				}
			}
			
			if (itemId == 9712) // MOST DAMAGE REWARD
			{
				switch (Rnd.get(0, 4))
				{
					case 0:
						if (Rnd.get(1000000) < 1000000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 10 * vipAmount : 10), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 1:
						if (Rnd.get(1000000) < 350000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9774, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9740, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9741, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 2:
						if (Rnd.get(1000000) < 120000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9779, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 3:
						if (Rnd.get(1000000) < 100000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9779, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9755, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
					case 4:
						if (Rnd.get(1000000) < 75000)
						{
							playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
							activeChar.addItem("item", 6393, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 1571, (int) (activeChar.isVip() ? 5 * vipAmount : 5), activeChar, true);
							activeChar.addItem("item", 9771, (int) (activeChar.isVip() ? 2 * vipAmount : 2), activeChar, true);
							activeChar.addItem("item", 9707, (int) (activeChar.isVip() ? 50 * vipAmount : 50), activeChar, true);
							activeChar.addItem("item", 9794, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9795, (int) (activeChar.isVip() ? 15 * vipAmount : 15), activeChar, true);
							activeChar.addItem("item", 9779, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 9755, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							activeChar.addItem("item", 5011, (int) (activeChar.isVip() ? 1 * vipAmount : 1), activeChar, true);
							MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
							activeChar.broadcastPacket(MSU);
							break;
						}
				}
			}
			
			if (itemId == 9787) // STARTER PACK
			{
				playable.destroyItem("Consume", item.getObjectId(), 1, null, true);
				activeChar.addItem("item", 9790, 1, activeChar, true);
				activeChar.addItem("item", 9725, 2, activeChar, true);
				if (activeChar.isMageClass())
					activeChar.addItem("item", 9723, 25, activeChar, true);
				else
					activeChar.addItem("item", 9724, 25, activeChar, true);
				
				MagicSkillUse MSU = new MagicSkillUse(activeChar, activeChar, 2024, 1, 1, 0);
				activeChar.broadcastPacket(MSU);
			}
		}
	}
}