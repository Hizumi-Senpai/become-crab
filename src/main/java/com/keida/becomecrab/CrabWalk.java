package com.keida.becomecrab;

/**
 * Makes the Gemstone Crab walk. The game has no walk for it, because the real
 * one never goes anywhere, so this moves the feet of an already posed crab.
 * Neighbouring legs take turns, and a foot on the ground stays where it is
 * while the body moves over it. Client thread only.
 */
final class CrabWalk
{
	/** How far a foot reaches ahead and how high it is lifted, as a share of half the crab's width. */
	private static final float STRIDE = 0.18f;
	private static final float LIFT = 0.14f;
	/** How much the body leans from side to side and stretches. */
	private static final float LEAN = 0.05f;
	private static final float STRETCH = 0.025f;
	/** Legs are about this far apart, seen from the middle of the crab. */
	private static final double LEG_ANGLE = Math.toRadians(19);
	/** Steps faster than this would only flicker. */
	private static final float MOST_PER_FRAME = 0.14f;
	private static final float START_AND_STOP = 0.12f;
	/** Further than this in one go is a teleport, not a walk. */
	private static final double JUMP = 200;

	private float turn;
	private float strength;
	private float wayX;
	private float wayZ;
	private float reach = 1;

	/** The crab moved this far over the ground, or not at all, while facing this way (a game angle). */
	void moved(int dx, int dy, int facing)
	{
		double far = Math.hypot(dx, dy);
		boolean walking = far > 0 && far < JUMP;
		strength = Math.max(0, Math.min(1, strength + (walking ? START_AND_STOP : -START_AND_STOP)));
		if (walking)
		{
			double angle = facing * Math.PI / 1024;
			wayX = (float) ((dx * Math.cos(angle) - dy * Math.sin(angle)) / far);
			wayZ = (float) ((dy * Math.cos(angle) + dx * Math.sin(angle)) / far);
			// A foot covers two strides on the ground in half a turn.
			turn += Math.min(MOST_PER_FRAME, (float) far / (4 * STRIDE * reach));
			turn -= (float) Math.floor(turn);
		}
	}

	/** Moves the points of a posed crab. Up is negative, the legs are left and right, the claws in front and the gems behind. */
	void bend(float[] x, float[] y, float[] z, int points)
	{
		float wide = 1;
		float tall = 1;
		for (int i = 0; i < points; i++)
		{
			wide = Math.max(wide, Math.abs(x[i]));
			tall = Math.max(tall, -y[i]);
		}
		reach = wide;
		if (strength == 0)
		{
			return;
		}
		float lean = LEAN * strength * (float) Math.sin(2 * Math.PI * turn);
		float stretch = 1 + STRETCH * strength * (float) Math.sin(4 * Math.PI * turn);
		for (int i = 0; i < points; i++)
		{
			float height = Math.max(0, -y[i]) / tall;
			double out = Math.hypot(x[i], z[i]);
			float leg = strength * (1 - ramp(height, 0.1f, 0.5f)) * ramp((float) out / wide, 0.35f, 0.7f)
				* ramp(out == 0 ? 0 : (float) (Math.abs(x[i]) / out), z[i] < 0 ? 0.8f : 0.7f, z[i] < 0 ? 0.92f : 0.88f);
			double which = Math.atan2(z[i], Math.abs(x[i])) / (2 * LEG_ANGLE) + (x[i] < 0 ? 0.5 : 0);
			x[i] -= y[i] * lean;
			y[i] *= stretch;
			if (leg > 0)
			{
				double at = turn + which;
				at -= Math.floor(at);
				float along = leg * wide * STRIDE * ahead(at);
				x[i] += wayX * along;
				z[i] += wayZ * along;
				y[i] -= leg * wide * LIFT * lifted(at);
			}
		}
	}

	/** Where a foot is, from 1 ahead to -1 behind. The first half of a turn it stands on the ground. */
	static float ahead(double at)
	{
		return (float) (at < 0.5 ? 1 - 4 * at : -Math.cos(2 * Math.PI * (at - 0.5)));
	}

	static float lifted(double at)
	{
		return at < 0.5 ? 0 : (float) Math.sin(2 * Math.PI * (at - 0.5));
	}

	/** Goes smoothly from 0 to 1 between two values. */
	private static float ramp(float value, float from, float to)
	{
		float t = Math.max(0, Math.min(1, (value - from) / (to - from)));
		return t * t * (3 - 2 * t);
	}
}
