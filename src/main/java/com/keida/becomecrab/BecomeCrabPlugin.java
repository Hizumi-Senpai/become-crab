package com.keida.becomecrab;

import com.google.inject.Provides;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.*;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PartyChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.party.WSClient;
import net.runelite.client.party.events.UserJoin;
import net.runelite.client.party.events.UserPart;
import net.runelite.client.party.messages.PartyMessage;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Become Crab",
	description = "Fight the Gemstone Crab until you become one. Timer, damage share, live board and crab forms.",
	tags = {"gemstone", "crab", "afk", "timer", "dps", "transmog", "pet", "fun"}
)
public class BecomeCrabPlugin extends Plugin
{
	private static final String BURROW_MESSAGE = "The gemstone crab burrows away";
	private static final String CAN_MINE_MESSAGE = "You gained enough understanding of the crab to mine";
	private static final String MINED_MESSAGE = "You swing your pick at the crab shell";
	private static final String NOT_MINED_MESSAGE = "Your understanding of the gemstone crab is not great enough to mine";
	private static final String GEM_MESSAGE = "You mine an uncut ";
	/** One try at a shell can repeat its message, so it counts once in this time. */
	private static final int SAME_SHELL_TICKS = 160;
	private static final Pattern TOP_MESSAGE = Pattern.compile("^The top .*crab crushers? (?:was|were) (.+)$");
	/** The shell can be mined for 90 seconds. */
	private static final int WAY_OUT_TICKS = 150;
	/** The crab needs about 18 seconds to reach the next spot. */
	private static final int TRAVEL_TICKS = 30;
	/** This long after you walk away, the live board ends by itself. */
	private static final int AWAY_TICKS = 100;
	private static final int BOARD_TICKS = 3;
	private static final int BIG_CROWD = 20;
	private static final int LITTER_TILES = 12;
	private static final int LITTER_GP = 10_000;
	private static final int MANY_XP = 100_000;
	/** A crab this soon after the last one has only just climbed out. */
	private static final int FRESH_TICKS = 60;
	/** What all chant while the crab climbs out, two ticks apart. */
	private static final String[] SUMMONS = {"Crab!", "Crab! Crab!", "CRAB! CRAB! CRAB!"};
	/** How long the arms stay up. */
	private static final int CHEER_TICKS = 4;
	private static final int SUMMON_DISTANCE = 16 * Perspective.LOCAL_TILE_SIZE;
	private static final int REPLY_BEAT = 8;
	private static final int HAIL_BEAT = 11;
	/** Until then, players who arrive still join in. */
	private static final int LAST_BEAT = 30;
	private static final int ARMS_UP_TICKS = 2 * CHEER_TICKS;
	private static final int CHANT_TICKS = 5;
	private static final int ANSWER_TICKS = 4;
	private static final int MAX_LEVEL = 99;
	/** Four seconds. */
	private static final int SPEECH_CYCLES = 200;
	private static final String KILLS = "kills";
	private static final String TOP_FINISHES = "topFinishes";
	private static final String BIGGEST_HIT = "biggestHit";
	private static final String BOARD = "board";
	private static final String XP = "xp";
	private static final String SHELLS = "shells";
	private static final String FAILED_SHELLS = "failedShells";
	private static final String ALL_GEMS = "allGems";
	private static final String GEMS = "gems_";
	private static final String BROUGHT_OVER = "broughtOver";
	private static final String WELCOMED = "welcomed";
	/** The family that still has to hear the greetings, or DELIVERED. */
	private static final String GREETING = "greeting";
	private static final String DELIVERED = "DELIVERED";
	private static final String ERRANDS = "errands";
	private static final String SECRET = "secret_";
	private static final int ERRANDS_FOR_SECRET = 3;
	/** Nobody else really hit it, if this much of the damage was yours. */
	private static final double ALONE_SHARE = 0.99;
	private static final int RAVE_TICKS = 12;
	private static final int LOOK_FOR_CRABS_TICKS = 5;
	/** When the victory dance starts after a crab, and how long it waits for you to stand still. */
	private static final int DANCE_AFTER_TICKS = 2;
	private static final int DANCE_WAIT_TICKS = 15;
	private static final int DANCE_EVERY = 100;
	/** The countdown to a new form starts this close to it. */
	private static final int ALMOST = 5;
	private static final int CHATS_PER_CRAB = 2;
	/** One in this many times the crab wants to talk, it is a talk with you. */
	private static final int CHAT_CHANCE = 4;
	private static final int CHAT_LINE_TICKS = 5;
	private static final int AFTER_CHAT_TICKS = 40;
	/** XP comes in with every hit, so it is only saved this often. */
	private static final int SAVE_XP_TICKS = 100;
	private static final String STYLE_KILLS = "kills_";
	private static final String JOINED_BEFORE = "joinedBefore";

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ConfigManager configManager;
	@Inject
	private BecomeCrabConfig config;
	@Inject
	private Notifier notifier;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private ClientToolbar toolbar;
	@Inject
	private ItemManager itemManager;
	@Inject
	private ChatMessageManager chatMessages;
	@Inject
	private FightBox fightBox;
	@Inject
	private WayOutOverlay wayOut;
	@Inject
	private BoardBox boardBox;
	@Inject
	private PartyService party;
	@Inject
	private WSClient messages;
	@Inject
	private RenderCallbackManager drawing;

	private final BurrowClock clock = new BurrowClock();
	private final Random random = new Random();
	private final CrabTalk talk = new CrabTalk(random);
	private final CrabChats chats = new CrabChats(random);
	private final CrabCousins cousins = new CrabCousins();
	private final Map<Skill, Integer> lastXp = new EnumMap<>(Skill.class);
	private CrabRecords records = new CrabRecords();
	private CrabCrowd crowd;
	/** Hides the body under a Gemstone Crab, but keeps its health bar and hits. */
	private final RenderCallback hider = new RenderCallback()
	{
		@Override
		public boolean addEntity(Renderable thing, boolean ui)
		{
			return ui || !crowd.hides(thing);
		}
	};
	private CrabBoard live;
	private List<Crabmate> ranking = Collections.emptyList();
	private int lastNearTick;
	private boolean wasNear;
	private BecomeCrabScore lastScore;
	private CrabStyle lastStyle = CrabStyle.ATTACK;
	private CrabPanel panel;
	private NavigationButton button;

	private NPC crab;
	private WorldPoint crabSpot;
	private NPC shell;
	private boolean canMine;
	private final WelcomeShow show = new WelcomeShow();
	private int danceFrom;
	/** Until then you may start to dance, or 0. */
	private int danceUntil;
	/** True when the dance came from this plugin and not from you. */
	private boolean ourDance;
	private int raveUntil;
	private int shellTick = -SAME_SHELL_TICKS;
	private boolean xpUnsaved;
	/** Something to tell you as soon as you are in the game. */
	private String news;
	private CrabFight fight;
	private boolean warned;
	private boolean risen;
	/** How far the summoning is, or 0 when there is none. */
	private int ritual;
	/** What is left of your talk with the crab, and when the next line comes. */
	private final Queue<CrabChats.Line> chat = new ArrayDeque<>();
	private int chatTick;
	/** The crab you talk with: the big one or another. */
	private NPC talker;
	/** Who the Gemstone Crab sent its greetings to last, or null. */
	private CrabCousins.Family relative;
	private int chatsLeft;
	/** At which tick of the summoning each player joined in. */
	private final Map<Player, Integer> joined = new HashMap<>();
	/** The crab greets its child once per visit. */
	private boolean metSon;
	private int burrowTick = -FRESH_TICKS;
	private String lastWinner;
	private long litter;
	/** Who still has to say what, and when. */
	private final List<Speaker> speakers = new ArrayList<>();
	private int attackers;
	private int wayOutUntil;
	private List<GameObject> caves = Collections.emptyList();
	private boolean cavesFound;

	@Provides
	BecomeCrabConfig config(ConfigManager manager)
	{
		return manager.getConfig(BecomeCrabConfig.class);
	}

	@Override
	protected void startUp()
	{
		crowd = new CrabCrowd(client);
		drawing.register(hider);
		live = new CrabBoard(partyLine(), new Random());
		messages.registerMessage(BecomeCrabCard.class);
		messages.registerMessage(BecomeCrabScore.class);
		panel = new CrabPanel(itemManager, this::joinBoard, () -> clientThread.invoke(this::leaveBoard));
		button = NavigationButton.builder().tooltip("Become Crab").priority(8).panel(panel)
			.icon(ImageUtil.loadImageResource(BecomeCrabPlugin.class, "icon.png")).build();
		toolbar.addNavigation(button);
		overlayManager.add(fightBox);
		overlayManager.add(wayOut);
		overlayManager.add(boardBox);
		clientThread.invoke(() ->
		{
			load();
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				for (Skill skill : Skill.values())
				{
					lastXp.put(skill, client.getSkillExperience(skill));
				}
				for (NPC npc : client.getTopLevelWorldView().npcs())
				{
					arrived(npc);
				}
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(fightBox);
		overlayManager.remove(wayOut);
		overlayManager.remove(boardBox);
		toolbar.removeNavigation(button);
		CrabCrowd old = crowd;
		clientThread.invoke(() ->
		{
			leaveBoard();
			messages.unregisterMessage(BecomeCrabCard.class);
			messages.unregisterMessage(BecomeCrabScore.class);
			old.clear();
			drawing.unregister(hider);
			forgetPlace();
		});
	}

	// What is happening

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		arrived(event.getNpc());
	}

	private void arrived(NPC npc)
	{
		if (npc.getId() == NpcID.GEMSTONE_CRAB)
		{
			int tick = client.getTickCount();
			crab = npc;
			clock.restart();
			chat.clear();
			// You may have walked away and come back to the same crab. It never burrows to the spot it left.
			if (fight == null || !fight.canStillBe(tick) || !npc.getWorldLocation().equals(crabSpot))
			{
				fight = new CrabFight(tick);
				warned = false;
				risen = false;
				metSon = false;
				chatsLeft = CHATS_PER_CRAB;
			}
			crabSpot = npc.getWorldLocation();
			talk.hush(client.getTickCount() + 20);
			if (npc.getAnimation() == AnimationID.CRAB_BOSS_SPAWN || client.getTickCount() - burrowTick < FRESH_TICKS)
			{
				rise();
			}
		}
		else if (npc.getId() == NpcID.GEMSTONE_CRAB_REMAINS)
		{
			shell = npc;
		}
	}

	/** The crab climbs out. With the faithful around that is a whole ritual, or else it just shouts. */
	private void rise()
	{
		if (risen)
		{
			return;
		}
		risen = true;
		if (config.chants())
		{
			summon();
		}
		else
		{
			say(Collections.singletonList(CrabTalk.Mood.RISING), 0);
		}
	}

	private void summon()
	{
		talk.hush(client.getTickCount() + 20);
		joined.clear();
		ritual = 1;
	}

	/** One tick of the ritual: all chant with their arms up, the crab answers, and all hail it. */
	private void ritual()
	{
		if (ritual == 0 || crab == null)
		{
			ritual = 0;
			return;
		}
		int beat = ritual++;
		if (beat % 2 == 1 && beat / 2 < SUMMONS.length)
		{
			for (Player player : faithful())
			{
				speak(player, SUMMONS[beat / 2]);
			}
		}
		else if (beat == REPLY_BEAT)
		{
			say(Collections.singletonList(CrabTalk.Mood.SUMMONED), 0);
		}
		else if (beat == HAIL_BEAT)
		{
			for (Player player : faithful())
			{
				speakers.add(new Speaker(player, CrabTalk.Mood.CHANT, client.getTickCount() + random.nextInt(CHANT_TICKS)));
			}
		}
		else if (beat == LAST_BEAT)
		{
			ritual = 0;
			joined.clear();
			return;
		}
		raiseArms(beat);
	}

	/**
	 * Keeps the arms up while all chant. Most players are already fighting by
	 * then, so this goes over their swings. Whoever comes out of the cave later
	 * still joins in. Your own swings are left alone.
	 */
	private void raiseArms(int beat)
	{
		Player me = client.getLocalPlayer();
		for (Player player : summoners())
		{
			int since = beat - joined.computeIfAbsent(player, p -> beat);
			if (since < ARMS_UP_TICKS)
			{
				crowd.cheer(player, since % CHEER_TICKS == 0, player != me);
			}
		}
	}

	/** Everyone who raises their arms: the faithful, and all others near the crab unless you turned that off. */
	private Collection<Player> summoners()
	{
		Set<Player> summoners = new LinkedHashSet<>(faithful());
		if (config.everyoneSummons() && crab != null)
		{
			for (Player player : client.getTopLevelWorldView().players())
			{
				if (player.getLocalLocation().distanceTo(crab.getLocalLocation()) <= SUMMON_DISTANCE)
				{
					summoners.add(player);
				}
			}
		}
		return summoners;
	}

	/** You and everyone here who is on the live board. Only they get words above their heads. */
	private List<Player> faithful()
	{
		Set<String> names = new HashSet<>();
		for (Crabmate mate : live.mates())
		{
			names.add(mate.name);
		}
		Player me = client.getLocalPlayer();
		List<Player> here = new ArrayList<>();
		for (Player player : client.getTopLevelWorldView().players())
		{
			if (player == me || names.contains(Names.clean(player.getName())))
			{
				here.add(player);
			}
		}
		return here;
	}

	/** Words above a player. Only on this screen, nothing is really said. */
	private static void speak(Player player, String words)
	{
		player.setOverheadText(words);
		player.setOverheadCycle(SPEECH_CYCLES);
	}

	/** When a player looks like a Gemstone Crab, the real one is their father. */
	private void greetSon()
	{
		int tick = client.getTickCount();
		if (metSon || !talk.ready(tick))
		{
			return;
		}
		Player son = crowd.gemstoneCrab(client.getLocalPlayer());
		if (son == null || !say(Collections.singletonList(CrabTalk.Mood.SON), 0))
		{
			return;
		}
		metSon = true;
		if (config.chants())
		{
			speakers.add(new Speaker(son, CrabTalk.Mood.CHILD, tick + ANSWER_TICKS));
		}
	}

	private void startChat(NPC with, String who)
	{
		if (CrabChats.THANKS.equals(who))
		{
			configManager.unsetRSProfileConfiguration(BecomeCrabConfig.GROUP, GREETING);
			save(ERRANDS, ++records.errands);
			if (records.errands >= ERRANDS_FOR_SECRET)
			{
				found(CrabSecret.MESSENGER);
			}
		}
		else if (CrabChats.HI.equals(who))
		{
			save(GREETING, DELIVERED);
		}
		talker = with;
		chat.clear();
		chat.addAll(chats.pick(who, records.kills));
		chatTick = client.getTickCount();
	}

	/** You found something nobody told you about. */
	private void found(CrabSecret secret)
	{
		if (!records.secrets.add(secret))
		{
			return;
		}
		save(SECRET + secret.name(), true);
		configManager.setConfiguration(BecomeCrabConfig.GROUP, "petColor", secret.color);
		chat("Crab secret found: " + secret.title + "! New color for your crab pet: " + secret.color.title.toLowerCase(Locale.ENGLISH)
			+ ". You can change it under Pet color in the settings.");
		showRecords();
	}

	/** You did the real crab dance for him, so everyone joins in. */
	private void rave()
	{
		if (crab == null || client.getTickCount() < raveUntil)
		{
			return;
		}
		raveUntil = client.getTickCount() + RAVE_TICKS;
		say(Collections.singletonList(CrabTalk.Mood.RAVE), 0);
		found(CrabSecret.DANCE);
	}

	private void raveOn(Player me)
	{
		if (crab == null || client.getTickCount() >= raveUntil)
		{
			return;
		}
		for (Player player : summoners())
		{
			if (player != me)
			{
				crowd.dance(player, true);
				CrabCostume.stopDance(player);
			}
		}
	}

	private boolean delivered()
	{
		return DELIVERED.equals(configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, GREETING));
	}

	/** Other crabs know the big one. One of them may also be waiting for its greetings. */
	private void meetCousins(Player me)
	{
		int tick = client.getTickCount();
		if (!config.otherCrabs() || !config.chants() || crab != null || wayOutUntil > 0 || !chat.isEmpty() || tick % LOOK_FOR_CRABS_TICKS != 0)
		{
			return;
		}
		NPC cousin = cousins.talker(client.getTopLevelWorldView().npcs(), me, tick);
		if (cousin != null)
		{
			CrabCousins.Family family = CrabCousins.family(cousin.getName());
			boolean waiting = family.name().equals(configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, GREETING));
			startChat(cousin, waiting ? CrabChats.HI : family.name());
		}
	}

	/** The next line of your talk with a crab. */
	private void chatOn(Player me)
	{
		if (client.getTickCount() < chatTick || chat.isEmpty())
		{
			return;
		}
		if (talker == null || talker.isDead())
		{
			// You can not always wait for the end of a sentence.
			chat.clear();
			speak(me, "...Hello?");
			return;
		}
		CrabChats.Line line = chat.remove();
		String words = line.words.replace("{name}", Names.clean(me.getName()));
		chatTick = client.getTickCount() + CHAT_LINE_TICKS;
		if (line.crab)
		{
			crabSays(talker, words);
			return;
		}
		speak(me, words);
		if (config.talkInChat())
		{
			inChat("You", words);
		}
	}

	private void letPlayersSpeak()
	{
		int tick = client.getTickCount();
		speakers.removeIf(speaker ->
		{
			if (tick < speaker.tick)
			{
				return false;
			}
			speak(speaker.player, talk.playerLine(speaker.mood));
			return true;
		});
	}

	/** A player with something to say. It only shows on this screen. */
	private static final class Speaker
	{
		final Player player;
		final CrabTalk.Mood mood;
		final int tick;

		Speaker(Player player, CrabTalk.Mood mood, int tick)
		{
			this.player = player;
			this.mood = mood;
			this.tick = tick;
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (event.getNpc() == talker)
		{
			talker = null;
		}
		if (event.getNpc() == crab)
		{
			crab = null;
		}
		else if (event.getNpc() == shell)
		{
			shell = null;
		}
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (crab == null || event.getActor() != crab || fight == null)
		{
			return;
		}
		Hitsplat hit = event.getHitsplat();
		if (hit.isOthers())
		{
			fight.otherHit(hit.getAmount());
			return;
		}
		if (!hit.isMine())
		{
			return;
		}
		int before = fight.biggestHit();
		boolean record = hit.getAmount() > records.biggestHit && records.biggestHit > 0;
		fight.myHit(client.getTickCount(), hit.getAmount());
		if (hit.getAmount() > 0)
		{
			fight.wearing(worn());
		}
		if (hit.getAmount() > records.biggestHit)
		{
			records.biggestHit = hit.getAmount();
			save(BIGGEST_HIT, records.biggestHit);
			showRecords();
		}
		greetSon(); // Family comes before chatter.
		if (talk.ready(client.getTickCount()))
		{
			boolean special = record || hit.getAmount() == 0 || before > 0 && hit.getAmount() > before;
			if (!special && chatsLeft > 0 && config.trashTalk() && config.chants() && (delivered() || random.nextInt(CHAT_CHANCE) == 0))
			{
				chatsLeft--;
				startChat(crab, delivered() ? CrabChats.THANKS : CrabChats.BIG);
				talk.hush(chatTick + chat.size() * CHAT_LINE_TICKS + AFTER_CHAT_TICKS);
				return;
			}
			if (!special && random.nextInt(CHAT_CHANCE) == 0 && Arrays.stream(worn()).anyMatch(id -> id == ItemID.HUNDRED_PIRATE_CRAB_SHELL_HELM)
				&& say(Collections.singletonList(CrabTalk.Mood.GARY), 0))
			{
				found(CrabSecret.UNCLE_GARY);
				return;
			}
			say(record ? Collections.singletonList(CrabTalk.Mood.RECORD) : hit.getAmount() == 0 ? Collections.singletonList(CrabTalk.Mood.MISS)
				: before > 0 && hit.getAmount() > before ? Collections.singletonList(CrabTalk.Mood.BIG_HIT) : moods(), hit.getAmount());
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Integer before = lastXp.put(event.getSkill(), event.getXp());
		CrabStyle style = CrabStyle.of(event.getSkill());
		if (style != null && before != null && crab != null && fight != null && event.getXp() > before)
		{
			fight.gained(style, event.getXp() - before);
			records.xp += event.getXp() - before;
			xpUnsaved = true;
		}
	}

	private int[] worn()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		return worn == null ? new int[0] : Arrays.stream(worn.getItems()).mapToInt(Item::getId).filter(id -> id > 0).toArray();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		String message = Text.removeTags(event.getMessage()).replace('\u00A0', ' ').trim();
		if (message.startsWith(BURROW_MESSAGE))
		{
			burrowed();
			return;
		}
		if (mining(message))
		{
			return;
		}
		Matcher top = TOP_MESSAGE.matcher(message);
		if (!top.matches())
		{
			return;
		}
		List<String> winners = names(top.group(1));
		Player me = client.getLocalPlayer();
		String myName = me == null ? "" : Names.clean(me.getName());
		lastWinner = winners.isEmpty() || winners.get(0).equalsIgnoreCase(myName) ? null : winners.get(0);
		if (winners.stream().anyMatch(myName::equalsIgnoreCase))
		{
			records.topFinishes++;
			save(TOP_FINISHES, records.topFinishes);
			showRecords();
		}
	}

	/** Messages about the shell. */
	private boolean mining(String message)
	{
		int tick = client.getTickCount();
		boolean mined = message.startsWith(MINED_MESSAGE);
		if (message.startsWith(CAN_MINE_MESSAGE))
		{
			canMine = true;
		}
		else if (mined || message.startsWith(NOT_MINED_MESSAGE))
		{
			if (tick - shellTick < SAME_SHELL_TICKS)
			{
				return true;
			}
			shellTick = tick;
			if (mined)
			{
				save(SHELLS, ++records.shells);
			}
			else
			{
				save(FAILED_SHELLS, ++records.failedShells);
			}
			showRecords();
		}
		else if (message.startsWith(GEM_MESSAGE) && tick - shellTick < SAME_SHELL_TICKS)
		{
			save(ALL_GEMS, ++records.allGems);
			CrabGem gem = CrabGem.in(message);
			if (gem != null)
			{
				save(GEMS + gem.key, ++records.gems[gem.ordinal()]);
			}
			showRecords();
		}
		else
		{
			return false;
		}
		return true;
	}

	/** Splits "A, B, &amp; C!" into names, best first. */
	static List<String> names(String list)
	{
		List<String> names = new ArrayList<>();
		for (String name : list.split("[,&!]|\\band\\b"))
		{
			String clean = Names.clean(name);
			if (!clean.isEmpty())
			{
				names.add(clean);
			}
		}
		return names;
	}

	private void burrowed()
	{
		CrabFight done = fight;
		boolean counts = done != null && done.countsAsKill();
		boolean first = counts && configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, WELCOMED) == null;
		CrabForm form = counts ? CrabForm.reachedAt(records.kills + 1) : null;
		chat.clear();
		say(Collections.singletonList(first ? CrabTalk.Mood.WELCOME : form != null ? CrabTalk.Mood.PINCH : CrabTalk.Mood.LEAVING), 0);
		String lastWords = crab == null ? null : crab.getOverheadText();
		if (relative != null && lastWords != null && lastWords.contains(relative.title) && !delivered())
		{
			save(GREETING, relative.name());
		}
		notifier.notify(config.burrowed(), "The Gemstone Crab has burrowed!");
		burrowTick = client.getTickCount();
		wayOutUntil = burrowTick + WAY_OUT_TICKS;
		canMine = false;
		saveXp();
		if (done != null && done.started())
		{
			lastScore = BecomeCrabScore.of(done, client.getTickCount());
		}
		fight = null;
		if (!counts)
		{
			showRecords();
			return;
		}
		records.kills++;
		save(KILLS, records.kills);
		CrabStyle style = done.style() == null ? CrabStyle.ATTACK : done.style();
		int styleKills = ++records.styleKills[style.ordinal()];
		save(STYLE_KILLS + style.name(), styleKills);
		CrabRun run = new CrabRun(done.dps(client.getTickCount()), done.damage(), done.share(), done.biggestHit(), LocalDate.now(),
			style, client.getRealSkillLevel(style.skill()), done.gear());
		int place = records.add(run);
		save(BOARD, records.saveBoard());
		if (run.share >= ALONE_SHARE)
		{
			found(CrabSecret.ALONE);
		}
		if (config.summary())
		{
			chat(String.format("Crab %,d: %,d damage, %s of the crab, %.1f DPS%s", records.kills, run.damage,
				FightBox.percent(run.share), run.dps, place == 1 && records.board().size() > 1 ? ". New best!" : ".") + (first ? "" : almost()));
		}
		if (form != null)
		{
			chat("New crab form: " + form.title + "! " + form.story + " Click it in the side panel to read its story.");
		}
		if (first)
		{
			save(WELCOMED, true);
			show.start();
		}
		else if (form != null)
		{
			if (config.chants())
			{
				speakers.add(new Speaker(client.getLocalPlayer(), CrabTalk.Mood.OUCH, client.getTickCount() + ANSWER_TICKS));
			}
			danceSoon();
		}
		else if (records.kills % DANCE_EVERY == 0)
		{
			danceSoon();
		}
		showRecords();
	}

	/** Like " 9 more until your baby crab pet.", or nothing when you have it all. */
	private String toGo()
	{
		CrabForm next = CrabForm.next(records.kills);
		return next == null ? "" : String.format(" %,d more until your %s.", next.kills - records.kills, inSentence(next));
	}

	/** The same, but only when you are very close. */
	private String almost()
	{
		CrabForm next = CrabForm.next(records.kills);
		return next == null || next.kills - records.kills > ALMOST ? "" : toGo();
	}

	private static String inSentence(CrabForm form)
	{
		return form == CrabForm.GEMSTONE_CRAB ? form.title + " form" : form.title.toLowerCase(Locale.ENGLISH);
	}

	private void danceSoon()
	{
		danceFrom = client.getTickCount() + DANCE_AFTER_TICKS;
		danceUntil = config.dance() ? danceFrom + DANCE_WAIT_TICKS : 0;
	}

	private void perform(Player me)
	{
		boolean over = show.advance();
		if (show.words() != null && config.chants())
		{
			speak(me, show.words());
		}
		if (show.hurts())
		{
			CrabCostume.flinch(me);
		}
		if (over)
		{
			show.stop();
			danceSoon();
			chat("That was a taste of what you can become." + toGo() + " Every form and its story is in the side panel.");
		}
		int tick = client.getTickCount();
		if (tick >= danceFrom && tick < danceUntil)
		{
			ourDance = true;
			if (crowd.dance(me, false))
			{
				danceUntil = 0;
			}
			else
			{
				ourDance = false;
			}
		}
		CrabCostume.stopDance(me);
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		Player me = client.getLocalPlayer();
		if (me == null)
		{
			return;
		}
		if (news != null)
		{
			chat(news);
			news = null;
		}
		if (xpUnsaved && client.getTickCount() % SAVE_XP_TICKS == 0)
		{
			saveXp();
			showRecords();
		}
		if (crab != null)
		{
			watchCrab();
		}
		else if (wayOutUntil > 0 && client.getTickCount() > wayOutUntil)
		{
			endWayOut();
		}
		findCaves();
		updateBoard(me);
		if (crab != null)
		{
			greetSon();
		}
		ritual();
		letPlayersSpeak();
		meetCousins(me);
		chatOn(me);
		perform(me);
		raveOn(me);
		crowd.tick(client.getTopLevelWorldView().players(), looks(me), config.petSize(), config.gemstoneSize(), config.sideways());
	}

	private void watchCrab()
	{
		clock.tick(crab.getHealthRatio(), crab.getHealthScale());
		int count = 0;
		for (Player player : client.getTopLevelWorldView().players())
		{
			count += player.getInteracting() == crab ? 1 : 0;
		}
		attackers = count;
		int seconds = clock.secondsLeft();
		if (!warned && fight != null && fight.started() && seconds >= 0 && seconds <= config.burrowSeconds())
		{
			warned = true;
			notifier.notify(config.burrowSoon(), "The Gemstone Crab burrows in " + seconds + " seconds!");
		}
		if (fight != null && wayOutUntil > 0)
		{
			endWayOut();
		}
	}

	private void endWayOut()
	{
		wayOutUntil = 0;
	}

	/** Looks for the cave once, when its box is about to show. */
	private void findCaves()
	{
		int seconds = crab == null ? -1 : clock.secondsLeft();
		boolean wanted = wayOutUntil > 0 || seconds >= 0 && seconds <= config.caveSeconds();
		if (wanted != cavesFound)
		{
			caves = wanted ? searchCaves() : Collections.emptyList();
			cavesFound = wanted;
		}
	}

	// How you look

	private CrabLook look()
	{
		if (show.form() != null)
		{
			return CrabLook.at(show.form().kills, config.showPet(), config.showParts(), config.showBody());
		}
		if (config.where() == BecomeCrabConfig.Where.AT_THE_CRAB && crab == null && wayOutUntil == 0)
		{
			return CrabLook.HUMAN;
		}
		CrabForm trying = config.tryOn().look();
		return CrabLook.at(trying == null ? records.kills : trying.kills, config.showPet(), config.showParts(), config.showBody()).with(petColor());
	}

	/** The color you chose, if you found its secret. */
	private PetColor petColor()
	{
		PetColor color = config.petColor();
		return color.secret() == null || records.secrets.contains(color.secret()) ? color : PetColor.NORMAL;
	}

	/** Who looks like what: you, and the others on the board. */
	private Map<String, CrabLook> looks(Player me)
	{
		Map<String, CrabLook> looks = new HashMap<>();
		if (config.showOthers())
		{
			for (Crabmate mate : live.mates())
			{
				looks.put(mate.name, mate.look);
			}
		}
		looks.put(Names.clean(me.getName()), look());
		return looks;
	}

	@Subscribe
	public void onClientTick(ClientTick tick)
	{
		crowd.step();
	}

	@Subscribe
	public void onPlayerChanged(PlayerChanged event)
	{
		crowd.onChanged(event.getPlayer());
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		if (event.getActor() instanceof Player)
		{
			if (event.getActor() == client.getLocalPlayer())
			{
				int now = event.getActor().getAnimation();
				boolean dance = now == AnimationID.HUMAN_EMOTE_CRABDANCE || now == AnimationID.HUMAN_EMOTE_CRABDANCE_LOOP;
				if (dance && !ourDance)
				{
					rave();
				}
				ourDance &= dance;
			}
			crowd.onAnimation((Player) event.getActor());
		}
		else if (crab != null && event.getActor() == crab && crab.getAnimation() == AnimationID.CRAB_BOSS_SPAWN)
		{
			rise();
		}
	}

	// The live board

	private CrabBoard.Line partyLine()
	{
		return new CrabBoard.Line()
		{
			@Override
			public String party()
			{
				return party.getPartyPassphrase();
			}

			@Override
			public void change(String name)
			{
				party.changeParty(name);
			}

			@Override
			public void send(PartyMessage message)
			{
				party.send(message);
			}

			@Override
			public long me()
			{
				PartyMember me = party.getLocalMember();
				return me == null ? 0 : me.getMemberId();
			}
		};
	}

	/** Called by the button, so on the Swing thread. */
	private void joinBoard()
	{
		if (configManager.getConfiguration(BecomeCrabConfig.GROUP, JOINED_BEFORE) == null)
		{
			if (!panel.confirmJoin())
			{
				return;
			}
			configManager.setConfiguration(BecomeCrabConfig.GROUP, JOINED_BEFORE, true);
		}
		clientThread.invoke(() ->
		{
			if (atTheCrab() && client.getGameState() == GameState.LOGGED_IN)
			{
				live.join(client.getWorld());
				showLive();
			}
		});
	}

	private void leaveBoard()
	{
		live.leave();
		ranking = Collections.emptyList();
		showLive();
	}

	private boolean atTheCrab()
	{
		return crab != null || wayOutUntil > 0;
	}

	private void updateBoard(Player me)
	{
		int tick = client.getTickCount();
		boolean near = atTheCrab();
		lastNearTick = near ? tick : lastNearTick;
		if (live.joined() && tick - lastNearTick > AWAY_TICKS)
		{
			leaveBoard();
			chat("You left the crab board, because you walked away from the crab.");
			return;
		}
		if (live.joined())
		{
			if (fight != null)
			{
				lastScore = BecomeCrabScore.of(fight, tick);
			}
			BecomeCrabCard card = card(me);
			live.tick(tick, card, lastScore);
			if (tick % BOARD_TICKS == 0)
			{
				ranking = live.ranking(card, lastScore);
				showLive();
			}
		}
		else if (near != wasNear)
		{
			showLive();
		}
		wasNear = near;
	}

	private BecomeCrabCard card(Player me)
	{
		BecomeCrabCard card = new BecomeCrabCard();
		card.name = Names.clean(me.getName());
		card.kills = records.kills;
		// Your real form, never one you are only trying on.
		card.look = CrabLook.at(records.kills, config.showPet(), config.showParts(), config.showBody()).code();
		CrabStyle style = fight == null || fight.style() == null ? lastStyle : fight.style();
		lastStyle = style;
		card.style = style.ordinal();
		card.level = client.getRealSkillLevel(style.skill());
		card.gear = worn();
		return card;
	}

	private void showLive()
	{
		CrabPanel.LiveView view = new CrabPanel.LiveView(atTheCrab(), live.joined(), client.getWorld(), ranking,
			id -> itemManager.getItemComposition(id).getName());
		CrabPanel target = panel;
		SwingUtilities.invokeLater(() -> target.showLive(view));
	}

	// These come from RuneLite's party connection, not from the client thread.

	@Subscribe
	public void onBecomeCrabCard(BecomeCrabCard card)
	{
		clientThread.invoke(() -> live.onCard(card, client.getItemCount()));
	}

	@Subscribe
	public void onBecomeCrabScore(BecomeCrabScore score)
	{
		clientThread.invoke(() -> live.onScore(score));
	}

	@Subscribe
	public void onUserJoin(UserJoin event)
	{
		clientThread.invoke(() -> live.onJoin(client.getTickCount()));
	}

	@Subscribe
	public void onUserPart(UserPart event)
	{
		clientThread.invoke(() -> live.onPart(event.getMemberId()));
	}

	@Subscribe
	public void onPartyChanged(PartyChanged event)
	{
		String now = event.getPassphrase();
		clientThread.invoke(() ->
		{
			boolean before = live.joined();
			live.onPartyChanged(now);
			if (before && !live.joined())
			{
				ranking = Collections.emptyList();
				showLive();
			}
		});
	}

	// Coming and going

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOADING:
				crowd.worldChanges();
				caves = Collections.emptyList();
				cavesFound = false;
				break;
			case LOGIN_SCREEN:
			case HOPPING:
			case CONNECTION_LOST:
				crowd.clear();
				forgetPlace();
				leaveBoard();
				lastXp.clear();
				break;
			default:
				break;
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(this::load);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!BecomeCrabConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("importKills".equals(event.getKey()))
		{
			clientThread.invoke(this::load);
		}
		else if ("tryOn".equals(event.getKey()))
		{
			clientThread.invoke(() ->
			{
				if (config.tryOn() == BecomeCrabConfig.TryOn.PINCH)
				{
					say(Collections.singletonList(CrabTalk.Mood.WELCOME), 0);
					show.start();
				}
				else
				{
					show.stop();
				}
			});
		}
		else if ("everyoneSummons".equals(event.getKey()) && config.everyoneSummons() && config.chants())
		{
			clientThread.invoke(this::summon); // Shows right away what it does.
		}
	}

	private void forgetPlace()
	{
		saveXp();
		canMine = false;
		show.stop();
		danceUntil = 0;
		raveUntil = 0;
		crab = null;
		shell = null;
		fight = null;
		attackers = 0;
		clock.restart();
		endWayOut();
		caves = Collections.emptyList();
		cavesFound = false;
		lastScore = null;
		speakers.clear();
		ritual = 0;
		joined.clear();
		chat.clear();
		talker = null;
	}

	private List<GameObject> searchCaves()
	{
		WorldView world = client.getTopLevelWorldView();
		Set<GameObject> found = new LinkedHashSet<>();
		for (Tile[] row : world.getScene().getTiles()[world.getPlane()])
		{
			for (Tile tile : row)
			{
				for (GameObject object : tile == null ? new GameObject[0] : tile.getGameObjects())
				{
					if (object != null && object.getId() == ObjectID.CAVE_ROCK02_ENTRANCE01_GEMSTONE)
					{
						found.add(object);
					}
				}
			}
		}
		return new ArrayList<>(found);
	}

	// Saving

	private void load()
	{
		CrabRecords loaded = new CrabRecords();
		loaded.kills = (int) saved(BecomeCrabConfig.GROUP, KILLS);
		loaded.topFinishes = (int) saved(BecomeCrabConfig.GROUP, TOP_FINISHES);
		loaded.biggestHit = (int) saved(BecomeCrabConfig.GROUP, BIGGEST_HIT);
		for (CrabStyle style : CrabStyle.values())
		{
			loaded.styleKills[style.ordinal()] = (int) saved(BecomeCrabConfig.GROUP, STYLE_KILLS + style.name());
		}
		loaded.xp = saved(BecomeCrabConfig.GROUP, XP);
		loaded.shells = (int) saved(BecomeCrabConfig.GROUP, SHELLS);
		loaded.failedShells = (int) saved(BecomeCrabConfig.GROUP, FAILED_SHELLS);
		loaded.allGems = (int) saved(BecomeCrabConfig.GROUP, ALL_GEMS);
		for (CrabGem gem : CrabGem.values())
		{
			loaded.gems[gem.ordinal()] = (int) saved(BecomeCrabConfig.GROUP, GEMS + gem.key);
		}
		loaded.errands = (int) saved(BecomeCrabConfig.GROUP, ERRANDS);
		for (CrabSecret secret : CrabSecret.values())
		{
			if (configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, SECRET + secret.name()) != null)
			{
				loaded.secrets.add(secret);
			}
		}
		loaded.loadBoard(configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, BOARD));
		// Only here, never after a kill, or one crab could count twice.
		boolean broughtOver = config.importKills() && OldCounts.bringOver(loaded, this::saved);
		records = loaded;
		xpUnsaved = false;
		if (broughtOver)
		{
			saveCounts();
		}
		showRecords();
	}

	/** Keeps what came from another plugin, so it stays when that plugin's own numbers are gone. */
	private void saveCounts()
	{
		save(KILLS, records.kills);
		save(TOP_FINISHES, records.topFinishes);
		save(XP, records.xp);
		save(SHELLS, records.shells);
		save(FAILED_SHELLS, records.failedShells);
		save(ALL_GEMS, records.allGems);
		for (CrabGem gem : CrabGem.values())
		{
			save(GEMS + gem.key, records.gems[gem.ordinal()]);
		}
		if (configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, BROUGHT_OVER) == null)
		{
			save(BROUGHT_OVER, true);
			news = "Become Crab brought over your old counts: " + OldCounts.inWords(records) + ".";
		}
	}

	private void saveXp()
	{
		if (xpUnsaved)
		{
			save(XP, records.xp);
			xpUnsaved = false;
		}
	}

	private long saved(String group, String key)
	{
		String text = configManager.getRSProfileConfiguration(group, key);
		try
		{
			return text == null ? 0 : Math.max(0, Long.parseLong(text));
		}
		catch (NumberFormatException e)
		{
			return 0;
		}
	}

	private <T> void save(String key, T value)
	{
		configManager.setRSProfileConfiguration(BecomeCrabConfig.GROUP, key, value);
	}

	private void showRecords()
	{
		CrabPanel.View view = new CrabPanel.View(records, id -> itemManager.getItemComposition(id).getName());
		CrabPanel target = panel;
		SwingUtilities.invokeLater(() -> target.show(view));
	}

	/** What the crab could talk about right now. */
	private List<CrabTalk.Mood> moods()
	{
		List<CrabTalk.Mood> moods = new ArrayList<>(Arrays.asList(CrabTalk.Mood.CHAT, CrabTalk.Mood.CHAT, CrabTalk.Mood.WEAPON, CrabTalk.Mood.LEVEL));
		CrabStyle style = fight.style();
		moods.add(style == CrabStyle.RANGED ? CrabTalk.Mood.RANGED : style == CrabStyle.MAGIC ? CrabTalk.Mood.MAGIC : CrabTalk.Mood.MELEE);
		if (attackers <= 1 || attackers >= BIG_CROWD)
		{
			moods.add(attackers <= 1 ? CrabTalk.Mood.ALONE : CrabTalk.Mood.CROWD);
		}
		if (!ranking.isEmpty() && ranking.get(0).id != 0)
		{
			moods.add(CrabTalk.Mood.TOP_PLAYER);
			moods.add(CrabTalk.Mood.TOP_PLAYER);
		}
		else if (ranking.size() > 1)
		{
			moods.add(CrabTalk.Mood.TOP_IS_YOU);
		}
		if (lastWinner != null)
		{
			moods.add(CrabTalk.Mood.LAST_WINNER);
		}
		litter = litter();
		if (litter >= LITTER_GP)
		{
			moods.add(CrabTalk.Mood.RICH);
			moods.add(CrabTalk.Mood.RICH);
		}
		int hour = LocalTime.now().getHour();
		if (hour >= 2 && hour < 5)
		{
			moods.add(CrabTalk.Mood.NIGHT);
		}
		LocalDate today = LocalDate.now();
		if (today.getMonth() == Month.DECEMBER && today.getDayOfMonth() >= 20)
		{
			moods.add(CrabTalk.Mood.CRABMAS);
		}
		if (crowd.gemstoneCrab(client.getLocalPlayer()) != null)
		{
			moods.add(CrabTalk.Mood.SON);
		}
		else if (look().body != null)
		{
			moods.add(CrabTalk.Mood.FULL_CRAB);
		}
		else if (CrabForm.CLAW.unlockedAt(records.kills))
		{
			moods.add(CrabTalk.Mood.HALF_CRAB);
		}
		return moods;
	}

	/** What all the arrows and other things on the ground around the crab are worth. */
	private long litter()
	{
		WorldView world = client.getTopLevelWorldView();
		Tile[][] tiles = world.getScene().getTiles()[world.getPlane()];
		int centerX = crab.getLocalLocation().getSceneX();
		int centerY = crab.getLocalLocation().getSceneY();
		long total = 0;
		for (int x = Math.max(0, centerX - LITTER_TILES); x < Math.min(tiles.length, centerX + LITTER_TILES + 1); x++)
		{
			for (int y = Math.max(0, centerY - LITTER_TILES); y < Math.min(tiles[x].length, centerY + LITTER_TILES + 1); y++)
			{
				List<TileItem> items = tiles[x][y] == null ? null : tiles[x][y].getGroundItems();
				for (TileItem item : items == null ? Collections.<TileItem>emptyList() : items)
				{
					total += (long) itemManager.getItemPrice(item.getId()) * item.getQuantity();
				}
			}
		}
		return total;
	}

	/** How often you beat the crab, in words. */
	static String visits(int kills)
	{
		return kills == 0 ? "First time" : kills == 1 ? "1 time" : String.format("%,d times", kills);
	}

	/** Like 850 gp, 34k gp or 1.2m gp. */
	static String gp(long amount)
	{
		return amount >= 1_000_000 ? String.format("%.1fm gp", Math.floor(amount / 100_000.0) / 10)
			: amount >= 1_000 ? amount / 1_000 + "k gp" : amount + " gp";
	}

	private Map<String, String> facts(int hit)
	{
		Map<String, String> facts = new HashMap<>();
		facts.put("players", String.valueOf(attackers));
		facts.put("kills", String.format("%,d", records.kills));
		facts.put(records.kills == 0 ? "first" : "visits", visits(records.kills));
		facts.put("hit", String.valueOf(hit));
		facts.put("gp", gp(litter));
		CrabForm next = CrabForm.next(records.kills);
		if (records.kills > 0 && next != null && next.kills - records.kills <= ALMOST)
		{
			facts.put("togo", String.format("%,d", next.kills - records.kills));
			facts.put("next", inSentence(next));
		}
		facts.put("time", LocalTime.now().format(DateTimeFormatter.ofPattern("H:mm")));
		if (records.xp >= MANY_XP)
		{
			facts.put("xp", String.format("%,d", records.xp));
		}
		if (records.allGems > 1)
		{
			facts.put("gems", String.format("%,d", records.allGems));
		}
		CrabCousins.Family[] families = Arrays.stream(CrabCousins.Family.values()).filter(family -> family.title != null).toArray(CrabCousins.Family[]::new);
		relative = families[random.nextInt(families.length)];
		facts.put("relatives", relative.title);
		Player son = crowd.gemstoneCrab(client.getLocalPlayer());
		if (son != null && son.getName() != null)
		{
			facts.put("son", Names.clean(son.getName()));
		}
		int summoners = summoners().size();
		if (summoners > 1)
		{
			facts.put("summoners", String.valueOf(summoners));
		}
		if (lastWinner != null)
		{
			facts.put("winner", lastWinner);
		}
		Player me = client.getLocalPlayer();
		if (me != null && me.getName() != null)
		{
			facts.put("name", Names.clean(me.getName()));
		}
		CrabStyle style = fight == null ? null : fight.style();
		if (style != null)
		{
			int level = client.getRealSkillLevel(style.skill());
			facts.put("style", style.title);
			facts.put("level", String.valueOf(level));
			if (level < MAX_LEVEL)
			{
				facts.put("left", String.valueOf(MAX_LEVEL - level));
			}
		}
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		Item weapon = worn == null ? null : worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
		if (weapon != null && weapon.getId() > 0)
		{
			facts.put("weapon", itemManager.getItemComposition(weapon.getId()).getName());
		}
		if (!ranking.isEmpty())
		{
			facts.put("top", ranking.get(0).name);
		}
		return facts;
	}

	/** Returns false when the crab stays quiet. */
	private boolean say(List<CrabTalk.Mood> moods, int hit)
	{
		String line = crab == null || !config.trashTalk() ? null : talk.say(client.getTickCount(), moods, facts(hit));
		if (line != null)
		{
			crabSays(crab, line);
		}
		return line != null;
	}

	private void crabSays(NPC who, String line)
	{
		who.setOverheadText(line);
		who.setOverheadCycle(SPEECH_CYCLES);
		if (config.talkInChat())
		{
			inChat(who.getName(), line);
		}
	}

	/** A line in your chat box. Only you see it. */
	private void inChat(String who, String line)
	{
		chatMessages.queue(QueuedMessage.builder().type(ChatMessageType.CONSOLE).runeLiteFormattedMessage(new ChatMessageBuilder()
			.append(ChatColorType.HIGHLIGHT).append(who + ": ").append(ChatColorType.NORMAL).append(line).build()).build());
	}

	private void chat(String text)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", text, null);
	}

	// For the overlays, which draw on the client thread

	CrabFight fight()
	{
		return fight;
	}

	boolean crabHere()
	{
		return crab != null;
	}

	BurrowClock clock()
	{
		return clock;
	}

	CrabRecords records()
	{
		return records;
	}

	int attackers()
	{
		return attackers;
	}

	int tick()
	{
		return client.getTickCount();
	}

	/** The shell, if you did enough damage to mine it. */
	NPC shell()
	{
		return wayOutUntil > 0 && canMine ? shell : null;
	}

	int shellSeconds()
	{
		return seconds(wayOutUntil - client.getTickCount());
	}

	List<GameObject> caves()
	{
		return caves;
	}

	String caveText()
	{
		if (wayOutUntil == 0)
		{
			return "Burrows in " + FightBox.time(Math.max(0, clock.secondsLeft()));
		}
		int travel = seconds(wayOutUntil - WAY_OUT_TICKS + TRAVEL_TICKS - client.getTickCount());
		return travel > 0 ? "Next crab in " + FightBox.time(travel) : "Go!";
	}

	private static int seconds(int ticks)
	{
		return Math.max(0, (int) Math.round(ticks * 0.6));
	}

	/** The live board, or an empty list when you are not on it. */
	List<Crabmate> ranking()
	{
		return ranking;
	}
}
