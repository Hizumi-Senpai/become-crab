package com.keida.becomecrab;

import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.AnimationID;

/** The crab that follows you. It is drawn on your screen only. Client thread only. */
final class CrabPet
{
	private static final int TILE = Perspective.LOCAL_TILE_SIZE;
	private static final int WALK = 5;
	private static final int RUN = 10;
	private static final int TOO_FAR = TILE * 10;
	private static final int TURN = 64;
	private static final int FULL_CIRCLE = 2048;

	private final Client client;
	private RuneLiteObject crab;
	private CrabForm kind;
	private PetColor color;
	private int percent;
	private boolean walking;
	private LocalPoint myTile;
	private LocalPoint goal;

	CrabPet(Client client)
	{
		this.client = client;
	}

	/** Once per game tick: go to the tile you just left. */
	void follow(Player me, CrabForm wanted, PetColor wantedColor, int sizePercent)
	{
		LocalPoint tile = LocalPoint.fromWorld(client, me.getWorldLocation());
		if (wanted == null || tile == null || !me.getWorldView().isTopLevel())
		{
			leave();
			return;
		}
		int wantedPercent = size(wanted) * sizePercent / 100;
		Model model = null;
		if (crab == null || kind != wanted || color != wantedColor || percent != wantedPercent)
		{
			model = CrabModels.load(client, wanted, wantedColor);
			if (model == null)
			{
				return; // Not loaded yet, try again next tick.
			}
			kind = wanted;
			color = wantedColor;
			percent = wantedPercent;
		}
		if (crab != null && model != null)
		{
			crab.setModel(model);
			move();
			crab.setRadius(radius());
		}
		if (crab == null)
		{
			crab = client.createRuneLiteObject();
			crab.setModel(model);
			crab.setRadius(radius());
			goal = new LocalPoint(tile.getX() - TILE, tile.getY(), tile.getWorldView());
			crab.setLocation(goal, client.getTopLevelWorldView().getPlane());
			move();
			crab.setActive(true);
		}
		else if (!tile.equals(myTile))
		{
			goal = myTile;
		}
		myTile = tile;
	}

	/** Many times per tick: take one small step. */
	void step(Player me)
	{
		if (crab == null || goal == null)
		{
			return;
		}
		LocalPoint at = crab.getLocation();
		int dx = goal.getX() - at.getX();
		int dy = goal.getY() - at.getY();
		int far = Math.max(Math.abs(dx), Math.abs(dy));
		boolean moving = far > 0;
		if (moving)
		{
			int speed = far > TOO_FAR ? far : far > TILE * 3 / 2 ? RUN : WALK;
			crab.setLocation(new LocalPoint(at.getX() + clamp(dx, speed), at.getY() + clamp(dy, speed), at.getWorldView()),
				client.getTopLevelWorldView().getPlane());
			turnTo(dx, dy);
		}
		else
		{
			LocalPoint you = me.getLocalLocation();
			turnTo(you.getX() - at.getX(), you.getY() - at.getY());
		}
		if (moving != walking)
		{
			walking = moving;
			move();
		}
	}

	void leave()
	{
		if (crab != null)
		{
			crab.setActive(false);
		}
		crab = null;
		kind = null;
		goal = null;
		myTile = null;
		walking = false;
	}

	private void move()
	{
		crab.setAnimationController(new CrabMoves(client, kind, percent, walking ? AnimationID.HUNTING_CRAB_WALK : AnimationID.HUNTING_CRAB_READY, null));
	}

	private int radius()
	{
		return Math.max(TILE / 2, TILE / 2 * percent / 100);
	}

	private void turnTo(int dx, int dy)
	{
		if (dx != 0 || dy != 0)
		{
			crab.setOrientation(turn(crab.getOrientation(), angle(dx, dy)));
		}
	}

	/** Game angle for a direction: south is 0, west 512, north 1024, east 1536. */
	static int angle(int dx, int dy)
	{
		return (int) Math.round(Math.atan2(-dx, -dy) * FULL_CIRCLE / (2 * Math.PI)) & (FULL_CIRCLE - 1);
	}

	/** Turns a little towards the wanted angle, the short way round. */
	static int turn(int from, int to)
	{
		int way = (to - from) & (FULL_CIRCLE - 1);
		if (way > FULL_CIRCLE / 2)
		{
			way -= FULL_CIRCLE;
		}
		return (from + clamp(way, TURN)) & (FULL_CIRCLE - 1);
	}

	private static int clamp(int value, int most)
	{
		return Math.max(-most, Math.min(most, value));
	}

	/** How big each pet is, in percent of the game's own crab. */
	private static int size(CrabForm form)
	{
		return form == CrabForm.RAINBOW_CRAB ? 180 : form == CrabForm.BLUE_CRAB ? 150 : 120;
	}
}
