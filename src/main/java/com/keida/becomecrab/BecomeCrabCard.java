package com.keida.becomecrab;

import java.util.Arrays;
import net.runelite.client.party.messages.PartyMemberMessage;

/** Who you are on the board. Sent when it changes or when someone joins. */
class BecomeCrabCard extends PartyMemberMessage
{
	String name;
	int kills;
	int look;
	int style;
	int level;
	int[] gear;

	boolean same(BecomeCrabCard other)
	{
		return other != null && name.equals(other.name) && kills == other.kills && look == other.look && style == other.style
			&& level == other.level && Arrays.equals(gear, other.gear);
	}
}
