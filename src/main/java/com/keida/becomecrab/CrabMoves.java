package com.keida.becomecrab;

import net.runelite.api.*;

/**
 * Plays the game's own crab moves in another size. Those moves are made for the
 * full size crab, so each frame is posed first and resized after. The other way
 * around, every leg and gem would move too far and the crab falls apart.
 */
final class CrabMoves extends AnimationController
{
	private final int wide;
	private final int high;
	/** Null for crabs that have a walk of their own. */
	private final CrabWalk walk;

	CrabMoves(Client client, CrabForm form, int percent, int animation, CrabWalk walk)
	{
		super(client, animation);
		this.walk = walk;
		NPCComposition crab = client.getNpcDefinition(CrabModels.npc(form));
		wide = crab.getWidthScale() * percent / 100;
		high = crab.getHeightScale() * percent / 100;
	}

	@Override
	public Model animate(Model model, AnimationController other)
	{
		Model posed = super.animate(model, other);
		// Only ever resize the posed copy, never the model it came from.
		if (posed == null || posed == model)
		{
			return posed;
		}
		posed = posed.scale(wide, high, wide);
		if (walk != null)
		{
			walk.bend(posed.getVerticesX(), posed.getVerticesY(), posed.getVerticesZ(), posed.getVerticesCount());
		}
		return posed;
	}
}
