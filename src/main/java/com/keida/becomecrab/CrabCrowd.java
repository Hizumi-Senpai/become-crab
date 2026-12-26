package com.keida.becomecrab;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.Player;

/** Everyone who looks like a crab on your screen, you included. Client thread only. */
final class CrabCrowd
{
	private static final class Crabby
	{
		final CrabCostume costume = new CrabCostume();
		final CrabPet pet;
		final BigCrab big;
		Player player;
		CrabLook look;

		Crabby(Client client)
		{
			pet = new CrabPet(client);
			big = new BigCrab(client);
		}
	}

	private final Client client;
	private final Map<String, Crabby> crowd = new HashMap<>();

	CrabCrowd(Client client)
	{
		this.client = client;
	}

	/** True for a player whose body is replaced by a crab. Asked many times per frame. */
	boolean hides(Object thing)
	{
		if (thing instanceof Player)
		{
			for (Crabby crabby : crowd.values())
			{
				if (crabby.player == thing)
				{
					return crabby.big.showing();
				}
			}
		}
		return false;
	}

	/** Someone who is a Gemstone Crab right now, you before others, or null. */
	Player gemstoneCrab(Player me)
	{
		Player found = null;
		for (Crabby crabby : crowd.values())
		{
			if (crabby.big.showing() && crabby.look.body == CrabForm.GEMSTONE_CRAB && (found == null || crabby.player == me))
			{
				found = crabby.player;
			}
		}
		return found;
	}

	/** Dresses the players that have a look and puts everyone else back. */
	void tick(Iterable<? extends Player> players, Map<String, CrabLook> looks, int petPercent, int bigPercent, boolean sideways)
	{
		Map<String, Player> here = new HashMap<>();
		for (Player player : players)
		{
			String name = player == null ? "" : Names.clean(player.getName());
			CrabLook look = looks.get(name);
			if (look != null && !look.human() && !name.isEmpty())
			{
				here.put(name, player);
				Crabby crabby = crowd.computeIfAbsent(name, n -> new Crabby(client));
				crabby.player = player;
				crabby.look = look;
				crabby.costume.wear(player, look);
				crabby.pet.follow(player, look.pet, look.petColor, petPercent);
				if (look.body != null && !CrabCostume.disguised(player))
				{
					crabby.big.show(player, look.body, look.body == CrabForm.GEMSTONE_CRAB ? bigPercent : 100, sideways);
				}
				else
				{
					crabby.big.leave();
				}
			}
		}
		for (Iterator<Map.Entry<String, Crabby>> each = crowd.entrySet().iterator(); each.hasNext(); )
		{
			Map.Entry<String, Crabby> entry = each.next();
			if (!here.containsKey(entry.getKey()))
			{
				undress(entry.getValue());
				each.remove();
			}
		}
	}

	void step()
	{
		for (Crabby crabby : crowd.values())
		{
			crabby.pet.step(crabby.player);
			crabby.big.step(crabby.player);
		}
	}

	/** The game sent this player's real look again. */
	void onChanged(Player player)
	{
		Crabby crabby = find(player);
		if (crabby != null)
		{
			crabby.costume.refreshed(player);
			crabby.costume.wear(player, crabby.look);
		}
	}

	void onAnimation(Player player)
	{
		Crabby crabby = find(player);
		if (crabby != null && player.getAnimation() != -1)
		{
			crabby.big.attack();
		}
	}

	/** Arms up for the crab. Only on this screen. Again starts it over, and over a swing also goes when busy. */
	void cheer(Player player, boolean again, boolean overSwing)
	{
		Crabby crabby = find(player);
		if (crabby != null && crabby.big.showing())
		{
			if (again)
			{
				crabby.big.attack();
			}
		}
		else
		{
			CrabCostume.cheer(player, again, overSwing);
		}
	}

	/** The crab dance, or a happy pinch for those who are a crab. Returns false if they have no time now. */
	boolean dance(Player player, boolean overSwing)
	{
		Crabby crabby = find(player);
		if (crabby == null || crabby.look.body == null)
		{
			return CrabCostume.dance(player, overSwing);
		}
		cheer(player, !overSwing, overSwing);
		return true;
	}

	/** The world is loading, so everything drawn in it must go. */
	void worldChanges()
	{
		for (Crabby crabby : crowd.values())
		{
			crabby.pet.leave();
			crabby.big.leave();
		}
	}

	void clear()
	{
		for (Crabby crabby : crowd.values())
		{
			undress(crabby);
		}
		crowd.clear();
	}

	private Crabby find(Player player)
	{
		for (Crabby crabby : crowd.values())
		{
			if (crabby.player == player)
			{
				return crabby;
			}
		}
		return null;
	}

	private static void undress(Crabby crabby)
	{
		crabby.pet.leave();
		crabby.big.leave();
		crabby.costume.wear(crabby.player, CrabLook.HUMAN);
	}
}
