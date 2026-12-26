package com.keida.becomecrab;

import static org.junit.Assert.*;
import org.junit.Test;

public class CrabWalkTest
{
	/** Four feet at the sides, a top, a gem hanging low behind, a claw in front and the middle of the belly. */
	private static final float[][] CRAB = {{100, 0, 25}, {100, 0, -12}, {-100, 0, 25}, {-100, 0, -12}, {0, -120, 0}, {40, -10, 90}, {60, -5, -80}, {5, -5, 0}};
	private static final int FEET = 4;

	private static float[][] bent(CrabWalk walk)
	{
		float[][] ways = new float[3][CRAB.length];
		for (int i = 0; i < CRAB.length; i++)
		{
			for (int way = 0; way < 3; way++)
			{
				ways[way][i] = CRAB[i][way];
			}
		}
		walk.bend(ways[0], ways[1], ways[2], CRAB.length);
		return ways;
	}

	/** Where a point is on the map, the way the game turns a model. */
	private static double[] onMap(float[][] ways, int point, double x, double y, int facing)
	{
		double angle = facing * Math.PI / 1024;
		return new double[]{x + ways[0][point] * Math.cos(angle) + ways[2][point] * Math.sin(angle),
			y + ways[2][point] * Math.cos(angle) - ways[0][point] * Math.sin(angle)};
	}

	@Test
	public void standsStillWhenThePlayerDoes()
	{
		CrabWalk walk = new CrabWalk();
		walk.moved(0, 0, 0);
		assertArrayEquals(new float[]{100, 100, -100, -100, 0, 40, 60, 5}, bent(walk)[0], 0);
		for (int i = 0; i < 50; i++)
		{
			walk.moved(5, 0, 512);
		}
		for (int i = 0; i < 50; i++)
		{
			walk.moved(0, 0, 512);
		}
		assertArrayEquals("all feet back", new float[]{25, -12, 25, -12, 0, 90, -80, 0}, bent(walk)[2], 0);
	}

	@Test
	public void feetOnTheGroundDoNotSlide()
	{
		for (int facing : new int[]{0, 300, 512, 1024, 1700})
		{
			CrabWalk walk = new CrabWalk();
			bent(walk);
			double x = 0;
			double y = 0;
			int planted = 0;
			int lifted = 0;
			double[][] before = new double[FEET][];
			for (int step = 0; step < 400; step++)
			{
				walk.moved(3, 4, facing);
				x += 3;
				y += 4;
				float[][] now = bent(walk);
				int up = 0;
				for (int foot = 0; foot < FEET; foot++)
				{
					assertTrue("never under the ground", now[1][foot] <= 0);
					double[] at = onMap(now, foot, x, y, facing);
					if (now[1][foot] < 0)
					{
						up++;
						lifted++;
						before[foot] = null;
						continue;
					}
					if (before[foot] != null && step > 20)
					{
						planted++;
						assertEquals("foot slides", 0, Math.hypot(at[0] - before[foot][0], at[1] - before[foot][1]), 0.3);
					}
					before[foot] = at;
				}
				assertTrue("legs take turns", up < FEET);
			}
			assertTrue("feet stand and step", planted > 400 && lifted > 400);
		}
	}

	@Test
	public void theBodyKeepsItsShape()
	{
		CrabWalk walk = new CrabWalk();
		for (int step = 0; step < 200; step++)
		{
			walk.moved(8, 0, 0);
			float[][] now = bent(walk);
			for (int point = 0; point < CRAB.length; point++)
			{
				double far = Math.hypot(Math.hypot(now[0][point] - CRAB[point][0], now[1][point] - CRAB[point][1]), now[2][point] - CRAB[point][2]);
				assertTrue("moved " + far, far < (point < FEET ? 24 : 7));
			}
		}
	}

	@Test
	public void aTeleportIsNotAStep()
	{
		CrabWalk walk = new CrabWalk();
		walk.moved(5_000, 0, 0);
		assertArrayEquals(new float[]{0, 0, 0, 0, -120, -10, -5, -5}, bent(walk)[1], 0);
	}
}
