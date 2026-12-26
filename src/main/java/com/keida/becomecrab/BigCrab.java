package com.keida.becomecrab;

import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;

/**
 * A Gemstone Crab drawn in place of a player. The game can only turn a player
 * into the full five tile crab, and then cuts parts of it off, so this draws
 * its own in a size that fits. Client thread only.
 */
final class BigCrab
{
	private static final int QUARTER = 512;
	/** Half the width of the real crab: two and a half tiles. */
	private static final int REAL_RADIUS = Perspective.LOCAL_TILE_SIZE * 5 / 2;

	private final Client client;
	private RuneLiteObject crab;
	private final CrabWalk walk = new CrabWalk();
	private int percent;
	private boolean sideways;
	private LocalPoint last;

	BigCrab(Client client)
	{
		this.client = client;
	}

	/** True while the crab is there, so the player under it should be hidden. */
	boolean showing()
	{
		return crab != null;
	}

	void show(Player player, int wantedPercent, boolean walkSideways)
	{
		sideways = walkSideways;
		if (crab != null && percent == wantedPercent)
		{
			return;
		}
		Model model = CrabModels.load(client, CrabForm.GEMSTONE_CRAB, PetColor.NORMAL);
		if (model == null)
		{
			return;
		}
		percent = wantedPercent;
		boolean isNew = crab == null;
		if (isNew)
		{
			crab = client.createRuneLiteObject();
		}
		crab.setModel(model);
		crab.setAnimationController(moves(AnimationID.CRAB_BOSS_IDLE));
		// Draws the ground under all of the crab first, or it would cover parts of the crab.
		crab.setRadius(Math.max(Perspective.LOCAL_HALF_TILE_SIZE, REAL_RADIUS * percent / 100));
		if (isNew)
		{
			last = null;
			crab.setOrientation(player.getCurrentOrientation());
			step(player);
			crab.setActive(true);
		}
	}

	/** Many times per tick: goes where the player goes. */
	void step(Player player)
	{
		if (crab != null)
		{
			LocalPoint now = player.getLocalLocation();
			int dx = last == null ? 0 : now.getX() - last.getX();
			int dy = last == null ? 0 : now.getY() - last.getY();
			last = now;
			int facing = player.getCurrentOrientation();
			boolean walking = dx != 0 || dy != 0;
			crab.setLocation(now, player.getWorldLocation().getPlane());
			crab.setOrientation(CrabPet.turn(crab.getOrientation(), walking && sideways ? facing + QUARTER : facing));
			walk.moved(dx, dy, crab.getOrientation());
		}
	}

	/** One pinch, then back to standing. */
	void attack()
	{
		if (crab == null)
		{
			return;
		}
		CrabMoves pinch = moves(AnimationID.CRAB_BOSS_ATTACK);
		pinch.setOnFinished(done ->
		{
			done.setAnimation(client.loadAnimation(AnimationID.CRAB_BOSS_IDLE));
			done.setOnFinished(AnimationController::loop);
		});
		crab.setAnimationController(pinch);
	}

	private CrabMoves moves(int animation)
	{
		return new CrabMoves(client, CrabForm.GEMSTONE_CRAB, percent, animation, walk);
	}

	void leave()
	{
		if (crab != null)
		{
			crab.setActive(false);
		}
		crab = null;
	}
}
