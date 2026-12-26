package com.keida.becomecrab;

import java.util.*;
import net.runelite.client.party.messages.PartyMessage;

/**
 * The live board for people at the crab on one world. It is a RuneLite party
 * with a shared name that you join by pressing a button, and leave when you
 * walk away. Client thread only.
 */
final class CrabBoard
{
	/** The part of RuneLite's party service this needs, so tests can play several players. */
	interface Line
	{
		String party();

		void change(String party);

		void send(PartyMessage message);

		/** Your own member number, or 0 while connecting. */
		long me();
	}

	private static final String NAME = "become-crab-board-1-world-";
	private static final int SCORE_TICKS = 5;
	private static final int CARD_TICKS = 5;
	private static final int MOST_MATES = 100;

	private final Line line;
	private final Random random;
	private final Map<Long, Crabmate> mates = new HashMap<>();
	private String party;
	private String partyBefore;
	private BecomeCrabCard sentCard;
	private BecomeCrabScore sentScore;
	private int nextCard;
	private int nextScore;

	CrabBoard(Line line, Random random)
	{
		this.line = line;
		this.random = random;
	}

	boolean joined()
	{
		return party != null;
	}

	void join(int world)
	{
		if (joined())
		{
			return;
		}
		forget();
		partyBefore = line.party();
		party = NAME + world;
		line.change(party);
	}

	/** Leaves the board and goes back to the party you were in. */
	void leave()
	{
		if (!joined())
		{
			return;
		}
		boolean stillThere = party.equals(line.party());
		party = null;
		forget();
		if (stillThere)
		{
			line.change(partyBefore);
		}
	}

	/** You picked another party yourself, so the board is over and yours stays. */
	void onPartyChanged(String now)
	{
		if (joined() && !party.equals(now))
		{
			party = null;
			forget();
		}
	}

	/** Someone new needs your card and score. Waits a little so not everyone answers at once. */
	void onJoin(int tick)
	{
		sentCard = null;
		sentScore = null;
		nextCard = Math.max(nextCard, tick + 1 + random.nextInt(CARD_TICKS));
	}

	void onPart(long id)
	{
		mates.remove(id);
	}

	void onCard(BecomeCrabCard card, int itemCount)
	{
		Crabmate mate = mate(card.getMemberId());
		if (mate != null)
		{
			mate.read(card, itemCount);
		}
	}

	void onScore(BecomeCrabScore score)
	{
		Crabmate mate = mate(score.getMemberId());
		if (mate != null)
		{
			mate.read(score);
		}
	}

	private Crabmate mate(long id)
	{
		if (!joined() || id == line.me() || !mates.containsKey(id) && mates.size() >= MOST_MATES)
		{
			return null;
		}
		return mates.computeIfAbsent(id, Crabmate::new);
	}

	void tick(int tick, BecomeCrabCard card, BecomeCrabScore score)
	{
		if (!joined() || line.me() == 0)
		{
			return;
		}
		if (tick >= nextCard && !card.same(sentCard))
		{
			line.send(card);
			sentCard = card;
			nextCard = tick + CARD_TICKS;
		}
		if (tick >= nextScore && score != null && !score.same(sentScore))
		{
			line.send(score);
			sentScore = score;
			nextScore = tick + Math.max(SCORE_TICKS, mates.size());
		}
	}

	/** Everyone else with a name. */
	List<Crabmate> mates()
	{
		List<Crabmate> named = new ArrayList<>();
		for (Crabmate mate : mates.values())
		{
			if (!mate.name.isEmpty())
			{
				named.add(mate);
			}
		}
		return named;
	}

	/** Copies of everyone, best DPS first, with you under number 0. */
	List<Crabmate> ranking(BecomeCrabCard myCard, BecomeCrabScore myScore)
	{
		List<Crabmate> all = new ArrayList<>();
		for (Crabmate mate : mates())
		{
			all.add(mate.copy());
		}
		Crabmate me = new Crabmate(0);
		me.read(myCard, Integer.MAX_VALUE);
		if (myScore != null)
		{
			me.read(myScore);
		}
		all.add(me);
		all.sort(Comparator.comparingDouble((Crabmate mate) -> mate.dps).reversed().thenComparing(mate -> mate.name));
		return all;
	}

	private void forget()
	{
		mates.clear();
		sentCard = null;
		sentScore = null;
		nextCard = 0;
		nextScore = 0;
	}
}
