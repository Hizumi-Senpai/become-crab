package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.*;
import net.runelite.client.party.messages.PartyMessage;
import org.junit.Before;
import org.junit.Test;

/** Several players on a pretend party server. */
public class CrabBoardTest
{
	private static final int ITEMS = 30_000;

	private final class Friend implements CrabBoard.Line
	{
		final long id;
		final String name;
		final CrabBoard board;
		String party;
		int sent;
		int damage;
		int[] gear = {4151, 11665};

		Friend(long id, String name)
		{
			this.id = id;
			this.name = name;
			this.board = new CrabBoard(this, new Random(id));
			friends.add(this);
		}

		@Override
		public String party()
		{
			return party;
		}

		@Override
		public void change(String next)
		{
			String before = party;
			party = next;
			for (Friend other : friends)
			{
				if (other != this && before != null && before.equals(other.party))
				{
					other.board.onPart(id);
				}
				if (next != null && next.equals(other.party))
				{
					other.board.onJoin(tick);
				}
			}
			board.onPartyChanged(next);
		}

		@Override
		public void send(PartyMessage message)
		{
			sent++;
			for (Friend other : friends)
			{
				if (party.equals(other.party)) // The server also sends it back to you.
				{
					other.receive(message, id);
				}
			}
		}

		void receive(PartyMessage message, long from)
		{
			if (message instanceof BecomeCrabCard)
			{
				((BecomeCrabCard) message).setMemberId(from);
				board.onCard((BecomeCrabCard) message, ITEMS);
			}
			else
			{
				((BecomeCrabScore) message).setMemberId(from);
				board.onScore((BecomeCrabScore) message);
			}
		}

		@Override
		public long me()
		{
			return party == null ? 0 : id;
		}

		BecomeCrabCard card()
		{
			BecomeCrabCard card = new BecomeCrabCard();
			card.name = name;
			card.kills = 100;
			card.look = CrabLook.at(100, true, true, true).code();
			card.style = CrabStyle.MAGIC.ordinal();
			card.level = 80 + (int) id;
			card.gear = gear;
			return card;
		}

		BecomeCrabScore score()
		{
			BecomeCrabScore score = new BecomeCrabScore();
			score.damage = damage;
			score.dps = damage;
			score.biggestHit = 40;
			score.share = 1_000;
			return score;
		}

		List<String> names()
		{
			List<String> names = new ArrayList<>();
			for (Crabmate mate : board.ranking(card(), score()))
			{
				names.add(mate.name);
			}
			return names;
		}
	}

	private final List<Friend> friends = new ArrayList<>();
	private int tick = 1000;
	private Friend ann;
	private Friend bob;
	private Friend cat;

	@Before
	public void meet()
	{
		ann = new Friend(1, "Ann");
		bob = new Friend(2, "Bob");
		cat = new Friend(3, "Cat");
	}

	private void play(int ticks)
	{
		for (int i = 0; i < ticks; i++)
		{
			tick++;
			for (Friend friend : friends)
			{
				friend.damage += friend.party == null ? 0 : (int) friend.id;
				friend.board.tick(tick, friend.card(), friend.score());
			}
		}
	}

	@Test
	public void everyoneSeesEveryoneBestFirst()
	{
		ann.board.join(420);
		play(20);
		bob.board.join(420);
		play(3);
		cat.board.join(420);
		play(400);
		for (Friend friend : friends)
		{
			assertEquals(Arrays.asList("Cat", "Bob", "Ann"), friend.names());
		}
		Crabmate seen = ann.board.ranking(ann.card(), ann.score()).get(0);
		assertEquals(CrabStyle.MAGIC, seen.style);
		assertEquals(83, seen.level);
		assertEquals(100, seen.kills);
		assertArrayEquals(new int[]{4151, 11665}, seen.gear);
		assertTrue(seen.look.claw && seen.look.helmet && seen.look.pet == CrabForm.BABY_CRAB);
		assertEquals("you are number 0 on your own board", 0, ann.board.ranking(ann.card(), ann.score()).get(2).id);
	}

	@Test
	public void newGearShowsUpAndMessagesStayFew()
	{
		ann.board.join(420);
		bob.board.join(420);
		play(20);
		int before = bob.sent;
		bob.gear = new int[]{22981};
		play(100);
		assertArrayEquals(new int[]{22981}, ann.board.mates().get(0).gear);
		assertTrue("sent " + (bob.sent - before) + " in a minute", bob.sent - before <= 22);
		int quiet = ann.sent;
		int damage = ann.damage;
		for (int i = 0; i < 100; i++)
		{
			ann.damage = damage;
			ann.board.tick(++tick, ann.card(), ann.score());
		}
		assertTrue("nothing to say when nothing changes", ann.sent - quiet <= 1);
	}

	@Test
	public void otherWorldsHaveTheirOwnBoard()
	{
		ann.board.join(420);
		bob.board.join(421);
		play(50);
		assertEquals(Collections.singletonList("Ann"), ann.names());
	}

	@Test
	public void leavingPutsYouBackInYourParty()
	{
		ann.party = "my-friends";
		ann.board.join(420);
		bob.board.join(420);
		play(20);
		assertEquals(2, bob.names().size());
		ann.board.leave();
		assertEquals("my-friends", ann.party);
		assertFalse(ann.board.joined());
		play(20);
		assertEquals(Collections.singletonList("Bob"), bob.names());
		assertTrue(ann.board.mates().isEmpty());
		bob.board.leave();
		assertNull(bob.party);
	}

	@Test
	public void choosingAnotherPartyEndsTheBoard()
	{
		ann.party = "my-friends";
		ann.board.join(420);
		play(10);
		ann.change("raid-night");
		assertFalse(ann.board.joined());
		ann.board.leave();
		assertEquals("raid-night", ann.party);
		int sent = ann.sent;
		play(50);
		assertEquals("nothing is shared after that", sent, ann.sent);
	}

	@Test
	public void junkFromOthersIsCleaned()
	{
		ann.board.join(420);
		BecomeCrabCard card = new BecomeCrabCard();
		card.setMemberId(9);
		card.name = "<html><img src=x>\u00A0Very Long Name";
		card.kills = -5;
		card.look = -1;
		card.style = 99;
		card.level = Integer.MAX_VALUE;
		card.gear = new int[]{-1, 0, 4151, Integer.MAX_VALUE, ITEMS};
		ann.board.onCard(card, ITEMS);
		BecomeCrabScore score = new BecomeCrabScore();
		score.setMemberId(9);
		score.damage = score.dps = score.share = score.biggestHit = Integer.MAX_VALUE;
		ann.board.onScore(score);
		Crabmate mate = ann.board.mates().get(0);
		assertTrue(mate.name, mate.name.matches("[A-Za-z0-9 _-]{1,12}"));
		assertEquals(0, mate.kills);
		assertEquals(126, mate.level);
		assertArrayEquals(new int[]{4151}, mate.gear);
		assertTrue(mate.dps <= 1_000 && mate.share <= 1 && mate.biggestHit <= 1_000);
		assertNull(mate.look.pet);
		assertNull(mate.look.body);

		ann.board.onCard(new BecomeCrabCard(), ITEMS);
		card = new BecomeCrabCard();
		card.setMemberId(10);
		ann.board.onCard(card, ITEMS);
		assertEquals("no name, no place", 1, ann.board.mates().size());
		for (int i = 0; i < 1_000; i++)
		{
			card = bob.card();
			card.setMemberId(100 + i);
			ann.board.onCard(card, ITEMS);
		}
		assertTrue(ann.board.mates().size() <= 100);
	}

	@Test
	public void lateMessagesAfterLeavingAreIgnored()
	{
		ann.board.join(420);
		ann.board.leave();
		ann.receive(bob.card(), 2);
		ann.receive(bob.score(), 2);
		assertTrue(ann.board.mates().isEmpty());
	}
}
