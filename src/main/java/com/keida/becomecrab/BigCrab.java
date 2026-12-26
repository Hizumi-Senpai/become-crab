package com.keida.becomecrab;

import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;

/**
 * A whole crab drawn in place of a player: the Gemstone Crab in a size that
 * fits, or the full crab in a color you can see. Client thread only.
 */
final class BigCrab
{
	private static final int QUARTER = 512;
	/** Half the width of the real crab: two and a half tiles. */
	private static final int REAL_RADIUS = Perspective.LOCAL_TILE_SIZE * 5 / 2;

	private final Client client;
	private RuneLiteObject crab;
	private final CrabWalk walk = new CrabWalk();
	private CrabForm form;
	private int percent;
	/** The move it repeats, and whether a pinch comes first. */
	private int move;
	private boolean pinching;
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

	void show(Player player, CrabForm wanted, int wantedPercent, boolean walkSideways)
	{
		sideways = walkSideways;
		if (crab != null && form == wanted && percent == wantedPercent)
		{
			return;
		}
		Model model = CrabModels.load(client, wanted, PetColor.NORMAL);
		if (model == null)
		{
			return;
		}
		form = wanted;
		percent = wantedPercent;
		boolean isNew = crab == null;
		if (isNew)
		{
			crab = client.createRuneLiteObject();
		}
		crab.setModel(model);
		play(stand());
		// Draws the ground under all of the crab first, or it would cover parts of the crab.
		crab.setRadius(Math.max(Perspective.LOCAL_HALF_TILE_SIZE, (gemstone() ? REAL_RADIUS : Perspective.LOCAL_TILE_SIZE) * percent / 100));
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
			crab.setOrientation(CrabPet.turn(crab.getOrientation(), walking && sideways && gemstone() ? facing + QUARTER : facing));
			walk.moved(dx, dy, crab.getOrientation());
			// The Gemstone Crab has no walk in the game, so CrabWalk moves its feet. The full crab has one.
			int wanted = gemstone() || player.getPoseAnimation() == player.getIdlePoseAnimation() ? stand() : AnimationID.HORROR_CRAB_WALK;
			if (!pinching && move != wanted)
			{
				play(wanted);
			}
		}
	}

	/** One pinch, then back to standing. */
	void attack()
	{
		if (crab == null)
		{
			return;
		}
		CrabMoves pinch = moves(gemstone() ? AnimationID.CRAB_BOSS_ATTACK : AnimationID.HORROR_CRAB_ATTACK);
		pinch.setOnFinished(done ->
		{
			pinching = false;
			move = stand();
			done.setAnimation(client.loadAnimation(move));
			done.setOnFinished(AnimationController::loop);
		});
		pinching = true;
		crab.setAnimationController(pinch);
	}

	private boolean gemstone()
	{
		return form == CrabForm.GEMSTONE_CRAB;
	}

	private int stand()
	{
		return gemstone() ? AnimationID.CRAB_BOSS_IDLE : AnimationID.HORROR_CRAB_READY;
	}

	private void play(int animation)
	{
		pinching = false;
		move = animation;
		crab.setAnimationController(moves(animation));
	}

	private CrabMoves moves(int animation)
	{
		return new CrabMoves(client, form, percent, animation, gemstone() ? walk : null);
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
