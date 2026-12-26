package com.keida.becomecrab;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Supplier;
import net.runelite.api.Player;

/** Everyone who looks like a crab on your screen, you included. Client thread only. */
final class CrabCrowd
{
	private static final class Crabby
	{
		final CrabCostume costume = new CrabCostume();
		final CrabPet pet;
		Player player;
		CrabLook look;

		Crabby(CrabPet pet)
		{
			this.pet = pet;
		}
	}

	private final Supplier<CrabPet> pets;
	private final Map<String, Crabby> crowd = new HashMap<>();

	CrabCrowd(Supplier<CrabPet> pets)
	{
		this.pets = pets;
	}

	/** Dresses the players that have a look and puts everyone else back. */
	void tick(Iterable<? extends Player> players, Map<String, CrabLook> looks)
	{
		Map<String, Player> here = new HashMap<>();
		for (Player player : players)
		{
			String name = player == null ? "" : Crabmate.cleanName(player.getName());
			CrabLook look = looks.get(name);
			if (look != null && !look.human())
			{
				here.put(name, player);
				Crabby crabby = crowd.computeIfAbsent(name, n -> new Crabby(pets.get()));
				crabby.player = player;
				crabby.look = look;
				crabby.costume.wear(player, look);
				crabby.pet.follow(player, look.pet);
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
		if (crabby != null)
		{
			crabby.costume.onAnimation(player);
		}
	}

	/** The world is loading, so everything drawn in it must go. */
	void petsLeave()
	{
		for (Crabby crabby : crowd.values())
		{
			crabby.pet.leave();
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
		crabby.costume.wear(crabby.player, CrabLook.HUMAN);
	}
}
