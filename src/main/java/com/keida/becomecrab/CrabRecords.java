package com.keida.becomecrab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Everything saved for one character. */
final class CrabRecords
{
	static final int BOARD_SIZE = 10;

	int kills;
	int topFinishes;
	int biggestHit;
	/** Combat XP from all crabs, without Hitpoints. */
	long xp;
	/** Shells you could and could not mine. */
	int shells;
	int failedShells;
	int allGems;
	/** Greetings from the Gemstone Crab that you delivered. */
	int errands;
	final Set<CrabSecret> secrets = EnumSet.noneOf(CrabSecret.class);
	final int[] gems = new int[CrabGem.values().length];
	/** Crabs by the style you trained, counted by this plugin only. */
	final int[] styleKills = new int[CrabStyle.values().length];
	private final List<CrabRun> board = new ArrayList<>();

	List<CrabRun> board()
	{
		return Collections.unmodifiableList(board);
	}

	/** Adds a crab to the board. Returns its place from 1, or 0 if it did not make it. */
	int add(CrabRun run)
	{
		board.add(run);
		board.sort(Comparator.comparingDouble((CrabRun r) -> r.dps).reversed());
		int place = board.indexOf(run) + 1;
		if (board.size() > BOARD_SIZE)
		{
			board.remove(BOARD_SIZE);
		}
		return place > BOARD_SIZE ? 0 : place;
	}

	String saveBoard()
	{
		return board.stream().map(CrabRun::save).collect(Collectors.joining(";"));
	}

	void loadBoard(String saved)
	{
		board.clear();
		if (saved == null)
		{
			return;
		}
		for (String part : saved.split(";"))
		{
			CrabRun run = CrabRun.load(part);
			if (run != null)
			{
				add(run);
			}
		}
	}
}
