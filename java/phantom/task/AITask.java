package phantom.task;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import phantom.FakePlayer;
import phantom.FakePlayerManager;

public class AITask implements Runnable
{
	private int _from;
	private int _to;
	
	public AITask(int from, int to)
	{
		_from = from;
		_to = to;
	}
	
	@Override
	public void run()
	{
		List<FakePlayer> allFakes = FakePlayerManager.getFakePlayers();
		int total = allFakes.size();
		
		if (_from >= total)
			return;
		
		int safeTo = Math.min(_to, total);
		List<FakePlayer> fakePlayers = allFakes.subList(_from, safeTo);
		
		try
		{
			for (FakePlayer fp : fakePlayers)
			{
				if (!fp.isDespawned() && fp.getFakeAi() != null && !fp.getFakeAi().isBusyThinking())
				{
					// One bot failing must not stop the others of this batch, nor leave itself "busy" forever (it would never think again).
					try
					{
						fp.getFakeAi().thinkAndAct();
					}
					catch (Exception e)
					{
						fp.getFakeAi().setBusyThinking(false);
						Logger.getLogger("FakePlayerAI").log(Level.WARNING, "Phantom " + fp.getName() + " failed to think:", e);
					}
				}
			}
		}
		catch (Exception ex)
		{
			ex.printStackTrace();
		}
	}
}