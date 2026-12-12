package net.sf.l2j.gameserver.network.clientpackets;

import net.sf.l2j.commons.math.MathUtil;

import net.sf.l2j.Config;
import net.sf.l2j.gameserver.model.BlockList;
import net.sf.l2j.gameserver.model.World;
import net.sf.l2j.gameserver.model.actor.Npc;
import net.sf.l2j.gameserver.model.actor.instance.Player;
import net.sf.l2j.gameserver.network.SystemMessageId;
import net.sf.l2j.gameserver.network.serverpackets.SendTradeRequest;
import net.sf.l2j.gameserver.network.serverpackets.SystemMessage;

import events.oldpride.CTF;
import events.oldpride.DM;
import events.oldpride.Domination;
import events.oldpride.HuntingGround;
import events.oldpride.TvT;

public final class TradeRequest extends L2GameClientPacket
{
	private int _objectId;

	@Override
	protected void readImpl()
	{
		_objectId = readD();
	}

	@Override
	protected void runImpl()
	{
		final Player player = getClient().getActiveChar();
		if (player == null)
			return;

		if (!player.getAccessLevel().allowTransaction())
		{
			player.sendPacket(SystemMessageId.YOU_ARE_NOT_AUTHORIZED_TO_DO_THAT);
			return;
		}
		
		if (!player.isVisible())
		{
			player.sendMessage("Go visible");
			return;
		}
		
		if (!player.isGM() && !player.canTrade())
		{
			player.sendMessage("You need to wait " + Config.NEW_CHAR_TRADE_LIMIT_HOURS + " hours after making a character to use trade");
			return;
		}

		final Player target = World.getInstance().getPlayer(_objectId);
		if (target == null || !player.getKnownType(Player.class).contains(target) || target.equals(player))
		{
			player.sendPacket(SystemMessageId.TARGET_IS_INCORRECT);
			return;
		}
		
		if (player.isDisguised() || target.isDisguised())
		{
			player.sendMessage("Can't trade when either you or your target is disguised");
			return;
		}
		
		if (target.getPvpFlag() != 0 || player.getPvpFlag() != 0)
		{
			player.sendMessage("You cannot start trade in PvP mode");
			return;
		}

		if (target.isInOlympiadMode() || player.isInOlympiadMode())
		{
			player.sendMessage("You or your target cannot trade during Olympiad.");
			return;
		}
		
		if (target.isInDuel() || player.isInDuel() || !player.isVisible())
		{
			player.sendMessage("You or your target cant request trade in dueling mode");
			return;
		}
		
		if (!target.isVisible())
		{
			player.sendMessage("Cannot see target");
			return;
		}
		
		if (!player.isGM() && !target.canTrade())
		{
			player.sendMessage("Target's character is too new to do trade (" + Config.NEW_CHAR_TRADE_LIMIT_HOURS + " hrs)");
			return;
		}

		// Alt game - Karma punishment
		if (!Config.KARMA_PLAYER_CAN_TRADE && (player.getKarma() > 0 || target.getKarma() > 0))
		{
			player.sendMessage("You cannot trade in a chaotic state.");
			return;
		}

		if (player.isInStoreMode() || target.isInStoreMode())
		{
			player.sendPacket(SystemMessageId.CANNOT_TRADE_DISCARD_DROP_ITEM_WHILE_IN_SHOPMODE);
			return;
		}

		if (player.isProcessingTransaction())
		{
			player.sendPacket(SystemMessageId.ALREADY_TRADING);
			return;
		}

		if (target.isProcessingRequest() || target.isProcessingTransaction())
		{
			SystemMessage sm = SystemMessage.getSystemMessage(SystemMessageId.S1_IS_BUSY_TRY_LATER).addCharName(target);
			player.sendPacket(sm);
			return;
		}

		if (target.getTradeRefusal())
		{
			player.sendMessage("Your target is in trade refusal mode.");
			return;
		}

		if ((target._inEventTvT && TvT.is_started() || target._inEventCTF && CTF.is_started() || target._inEventHG && HuntingGround.is_started() || target._inEventDomi && Domination.is_started() || target._inEventDM && DM.is_started()) && !player.isGM())
		{
			player.sendMessage("You or your target cannot trade during Event.");
			return;
		}

		if (BlockList.isBlocked(target, player))
		{
			SystemMessage sm = SystemMessage.getSystemMessage(SystemMessageId.S1_HAS_ADDED_YOU_TO_IGNORE_LIST).addCharName(target);
			player.sendPacket(sm);
			return;
		}

		if (MathUtil.calculateDistance(player, target, true) > Npc.INTERACTION_DISTANCE)
		{
			player.sendPacket(SystemMessageId.TARGET_TOO_FAR);
			return;
		}

		player.onTransactionRequest(target);
		target.sendPacket(new SendTradeRequest(player.getObjectId()));
		player.sendPacket(SystemMessage.getSystemMessage(SystemMessageId.REQUEST_S1_FOR_TRADE).addCharName(target));
	}
}