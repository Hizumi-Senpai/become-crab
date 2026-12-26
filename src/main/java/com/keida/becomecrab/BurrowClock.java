package com.keida.becomecrab;

/**
 * Time left until the crab burrows. Its health bar drops with time instead of
 * damage, but only in a few big steps, so this learns how long one step takes
 * and counts down between them. Idea from AFK Companion by Jaka (BSD-2-Clause).
 */
final class BurrowClock
{
	private static final int USUAL_TICKS = 1000;
	private static final int SHORTEST_STEP = 5;
	private static final int LONGEST_STEP = 300;

	private int ratio = -1;
	private int sinceStep;
	private boolean sawStep;
	private int learnedTicks;
	private int learnedSteps;
	private int left = -1;

	/** A new crab. The learned step length stays, it is the same for every crab. */
	void restart()
	{
		ratio = -1;
		sinceStep = 0;
		sawStep = false;
		left = -1;
	}

	void tick(int newRatio, int scale)
	{
		if (newRatio < 0 || scale <= 0)
		{
			// The bar is hidden. Keep counting, but do not learn from the gap.
			left = left > 0 ? left - 1 : left;
			sawStep = false;
			sinceStep++;
			return;
		}
		if (newRatio == ratio)
		{
			sinceStep++;
		}
		else
		{
			boolean oneDown = newRatio == ratio - 1;
			if (oneDown && sawStep && sinceStep + 1 >= SHORTEST_STEP && sinceStep + 1 <= LONGEST_STEP)
			{
				learnedTicks += sinceStep + 1;
				learnedSteps++;
			}
			sawStep = oneDown;
			ratio = newRatio;
			sinceStep = 0;
		}
		double step = learnedSteps > 0 ? (double) learnedTicks / learnedSteps : USUAL_TICKS / (double) scale;
		left = Math.max(0, (int) Math.round(ratio * step) - sinceStep);
	}

	/** Seconds until the burrow, or -1 when unknown. */
	int secondsLeft()
	{
		return left < 0 ? -1 : (int) Math.round(left * 0.6);
	}

	/** False while the time is still a rough guess. */
	boolean exact()
	{
		return sawStep;
	}
}
