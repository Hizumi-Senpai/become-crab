package com.keida.becomecrab;

import com.google.inject.Provides;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Become Crab",
	description = "Fight the Gemstone Crab until you become one. Timer, damage share, records and crab forms.",
	tags = {"gemstone", "crab", "afk", "timer", "dps", "transmog", "pet", "fun"}
)
public class BecomeCrabPlugin extends Plugin
{
	private static final String BURROW_MESSAGE = "The gemstone crab burrows away";
	private static final Pattern TOP_MESSAGE = Pattern.compile("^The top .*crab crushers? (?:was|were) (.+)$");
	/** The shell can be mined for 90 seconds. */
	private static final int WAY_OUT_TICKS = 150;
	/** The Gemstone Crab plugin by GIM Serenity and Pino keeps its count here. */
	private static final String OTHER_GROUP = "gemstonecrab";
	private static final String OTHER_KILLS = "crabCount";
	private static final String KILLS = "kills";
	private static final String TOP_FINISHES = "topFinishes";
	private static final String BIGGEST_HIT = "biggestHit";
	private static final String BOARD = "board";
	private static final String STYLE_KILLS = "kills_";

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
	private FightBox fightBox;
	@Inject
	private WayOutOverlay wayOut;

	private final BurrowClock clock = new BurrowClock();
	private final CrabCostume costume = new CrabCostume();
	private final CrabTalk talk = new CrabTalk(new Random());
	private final Map<Skill, Integer> lastXp = new EnumMap<>(Skill.class);
	private CrabRecords records = new CrabRecords();
	private CrabPet pet;
	private CrabPanel panel;
	private NavigationButton button;

	private NPC crab;
	private NPC shell;
	private CrabFight fight;
	private boolean warned;
	private int attackers;
	private int wayOutUntil;
	private List<GameObject> tunnels = Collections.emptyList();

	@Provides
	BecomeCrabConfig config(ConfigManager manager)
	{
		return manager.getConfig(BecomeCrabConfig.class);
	}

	@Override
	protected void startUp()
	{
		pet = new CrabPet(client);
		panel = new CrabPanel(itemManager);
		button = NavigationButton.builder().tooltip("Become Crab").priority(8).panel(panel)
			.icon(ImageUtil.loadImageResource(BecomeCrabPlugin.class, "icon.png")).build();
		toolbar.addNavigation(button);
		overlayManager.add(fightBox);
		overlayManager.add(wayOut);
		clientThread.invoke(() ->
		{
			load();
			if (client.getGameState() == GameState.LOGGED_IN)
			{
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
		toolbar.removeNavigation(button);
		clientThread.invoke(() ->
		{
			pet.leave();
			Player me = client.getLocalPlayer();
			if (me != null)
			{
				costume.wear(me, CrabLook.HUMAN);
			}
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
			crab = npc;
			fight = new CrabFight(client.getTickCount());
			clock.restart();
			warned = false;
			talk.hush(client.getTickCount() + 20);
		}
		else if (npc.getId() == NpcID.GEMSTONE_CRAB_REMAINS)
		{
			shell = npc;
		}
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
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
		say(hit.getAmount() == 0 ? CrabTalk.Mood.MISS : before > 0 && hit.getAmount() > before ? CrabTalk.Mood.BIG_HIT : CrabTalk.Mood.CHAT);
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		Integer before = lastXp.put(event.getSkill(), event.getXp());
		CrabStyle style = CrabStyle.of(event.getSkill());
		if (style != null && before != null && fight != null && event.getXp() > before)
		{
			fight.gained(style, event.getXp() - before);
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
		Matcher top = TOP_MESSAGE.matcher(message);
		Player me = client.getLocalPlayer();
		if (top.matches() && me != null && me.getName() != null && names(top.group(1)).contains(Text.standardize(me.getName())))
		{
			records.topFinishes++;
			save(TOP_FINISHES, records.topFinishes);
			showRecords();
		}
	}

	/** Splits "A, B, &amp; C!" into names. */
	static Set<String> names(String list)
	{
		Set<String> names = new HashSet<>();
		for (String name : list.split("[,&!]|\\band\\b"))
		{
			names.add(Text.standardize(name.trim()));
		}
		return names;
	}

	private void burrowed()
	{
		say(CrabTalk.Mood.LEAVING);
		notifier.notify(config.burrowed(), "The Gemstone Crab has burrowed!");
		wayOutUntil = client.getTickCount() + WAY_OUT_TICKS;
		tunnels = findTunnels();
		CrabFight done = fight;
		fight = null;
		if (done == null || !done.countsAsKill())
		{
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
		if (config.summary())
		{
			chat(String.format("Crab %,d: %,d damage, %s of the crab, %.1f DPS%s", records.kills, run.damage,
				FightBox.percent(run.share), run.dps, place == 1 && records.board().size() > 1 ? ". New best!" : "."));
		}
		CrabForm form = CrabForm.reachedAt(records.kills);
		if (form != null)
		{
			chat("New crab form: " + form.title + "! " + form.story);
		}
		showRecords();
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		Player me = client.getLocalPlayer();
		if (me == null)
		{
			return;
		}
		if (crab != null)
		{
			watchCrab();
		}
		else if (wayOutUntil > 0 && client.getTickCount() > wayOutUntil)
		{
			endWayOut();
		}
		CrabLook look = look();
		costume.wear(me, look);
		pet.follow(me, look.pet);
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
		tunnels = Collections.emptyList();
	}

	// How you look

	private CrabLook look()
	{
		if (config.where() == BecomeCrabConfig.Where.AT_THE_CRAB && crab == null && wayOutUntil == 0)
		{
			return CrabLook.HUMAN;
		}
		CrabForm trying = config.tryOn().form;
		return CrabLook.at(trying == null ? records.kills : trying.kills, config.showPet(), config.showParts(), config.showBody());
	}

	@Subscribe
	public void onClientTick(ClientTick tick)
	{
		Player me = client.getLocalPlayer();
		if (me != null)
		{
			pet.step(me);
		}
	}

	@Subscribe
	public void onPlayerChanged(PlayerChanged event)
	{
		Player me = client.getLocalPlayer();
		if (me != null && event.getPlayer() == me)
		{
			costume.refreshed(me);
			costume.wear(me, look());
		}
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		Player me = client.getLocalPlayer();
		if (me != null && event.getActor() == me)
		{
			costume.onAnimation(me);
		}
	}

	// Coming and going

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOADING:
				pet.leave();
				tunnels = Collections.emptyList();
				break;
			case LOGGED_IN:
				tunnels = wayOutUntil > 0 ? findTunnels() : tunnels;
				break;
			case LOGIN_SCREEN:
			case HOPPING:
			case CONNECTION_LOST:
				pet.leave();
				forgetPlace();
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
		if (BecomeCrabConfig.GROUP.equals(event.getGroup()) && "importKills".equals(event.getKey()))
		{
			clientThread.invoke(this::load);
		}
	}

	private void forgetPlace()
	{
		crab = null;
		shell = null;
		fight = null;
		attackers = 0;
		clock.restart();
		endWayOut();
	}

	private List<GameObject> findTunnels()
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
		loaded.kills = saved(BecomeCrabConfig.GROUP, KILLS);
		if (config.importKills())
		{
			// Only here, never after a kill, or one crab could count twice.
			loaded.kills = Math.max(loaded.kills, saved(OTHER_GROUP, OTHER_KILLS));
		}
		loaded.topFinishes = saved(BecomeCrabConfig.GROUP, TOP_FINISHES);
		loaded.biggestHit = saved(BecomeCrabConfig.GROUP, BIGGEST_HIT);
		for (CrabStyle style : CrabStyle.values())
		{
			loaded.styleKills[style.ordinal()] = saved(BecomeCrabConfig.GROUP, STYLE_KILLS + style.name());
		}
		loaded.loadBoard(configManager.getRSProfileConfiguration(BecomeCrabConfig.GROUP, BOARD));
		records = loaded;
		showRecords();
	}

	private int saved(String group, String key)
	{
		String text = configManager.getRSProfileConfiguration(group, key);
		try
		{
			return text == null ? 0 : Math.max(0, Integer.parseInt(text));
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

	private void say(CrabTalk.Mood mood)
	{
		String line = crab == null || !config.trashTalk() ? null : talk.say(client.getTickCount(), mood);
		if (line != null)
		{
			crab.setOverheadText(line);
			crab.setOverheadCycle(200);
		}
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

	NPC shell()
	{
		return wayOutUntil > 0 ? shell : null;
	}

	List<GameObject> tunnels()
	{
		return tunnels;
	}
}
