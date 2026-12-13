package app.runeshare;

import app.runeshare.api.BankTabSync;
import app.runeshare.api.ConnectionStatus;
import app.runeshare.api.RuneShareApi;
import app.runeshare.api.RuneShareBankTab;
import app.runeshare.api.RuneShareConnection;
import app.runeshare.api.RuneShareTaskEvent;
import app.runeshare.ui.RuneSharePluginPanel;
import com.google.inject.Provides;
import javax.inject.Inject;
import javax.swing.*;

import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.TagManager;
import net.runelite.client.plugins.banktags.tabs.Layout;
import net.runelite.client.plugins.banktags.tabs.TabManager;
import net.runelite.client.plugins.banktags.tabs.TagTab;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

import javax.annotation.Nullable;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@PluginDescriptor(
	name = "RuneShare",
	description = "Share your bank tag tabs and layouts with other players on RuneShare",
	tags = { "gear", "inventory", "setups", "bank", "banktags", "bank tags", "tag", "tags", "tab", "tabs", "layout", "layouts", "loadout", "loadouts" }
)
@PluginDependency(BankTagsPlugin.class)
public class RuneSharePlugin extends Plugin
{
	private static final int NAVIGATION_PRIORITY = 100;
	private static final String PLUGIN_NAME = "RuneShare";
	private static final long TIME_BETWEEN_TASK_EVENTS_MS = 30 * 1000;
	private static final EnumSet<Skill> ALL_SKILLS = EnumSet.allOf(Skill.class);
	private static final EnumSet<MenuAction> GAME_OBJECT_OPTIONS = EnumSet.of(
			MenuAction.GAME_OBJECT_FIRST_OPTION,
			MenuAction.GAME_OBJECT_SECOND_OPTION,
			MenuAction.GAME_OBJECT_THIRD_OPTION,
			MenuAction.GAME_OBJECT_FOURTH_OPTION,
			MenuAction.GAME_OBJECT_FIFTH_OPTION);
	private static final EnumSet<MenuAction> NPC_OPTIONS = EnumSet.of(
			MenuAction.NPC_FIRST_OPTION,
			MenuAction.NPC_SECOND_OPTION,
			MenuAction.NPC_THIRD_OPTION,
			MenuAction.NPC_FOURTH_OPTION,
			MenuAction.NPC_FIFTH_OPTION);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private RuneShareConfig runeShareConfig;

	@Inject
	private TabManager tabManager;

	@Inject
	private TagManager tagManager;

	@Inject
	private BankTagsService bankTagsService;

	@Inject
	private RuneShareApi runeShareApi;

	@Inject
	private RuneShareConnection runeShareConnection;

	@Inject
	private ScheduledExecutorService scheduledExecutorService;

	private RuneSharePluginPanel panel;

	private NavigationButton navigationButton;

	private String activeTag = null;

	private Layout activeLayout = null;

	private List<Integer> activeItemIds = null;

	private RuneShareSessionTracker runeShareSessionTracker = null;

	private BankTabSync bankTabSync = null;

	private Long lastTaskEventSentAtMs = null;

	private final SkillingActivityDetector skillingActivityDetector = new SkillingActivityDetector();

	private SkillingActivityLookups skillingActivityLookups = null;

	@Nullable
	private EnumSet<WorldType> lastXpProfile = null;

	@Override
	protected void startUp() throws Exception
	{
		runeShareSessionTracker = new RuneShareSessionTracker(runeShareApi);
		skillingActivityLookups = new SkillingActivityLookups(runeShareApi::fetchSkillingActivity, System::currentTimeMillis);
		bankTabSync = new BankTabSync(
				runeShareApi::sendBankTab,
				(task, delayMs) -> scheduledExecutorService.schedule(task, delayMs, TimeUnit.MILLISECONDS));

		// startUp runs on the EDT when the plugin is toggled on, but reading the
		// account type varbit asserts it is on the client thread. Returning false
		// re-queues this for the next tick, so it retries until we are logged in
		// and the varbit and world type are actually meaningful.
		clientThread.invokeLater(() -> {
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				return false;
			}

			updateAccountAndWorld();
			readLoadoutFromClient();
			recordXpBaselines();
			return true;
		});

		this.panel = new RuneSharePluginPanel(runeShareConfig, runeShareApi, runeShareConnection, runeShareSessionTracker, bankTabSync);

		checkApiToken();

		final BufferedImage icon = ImageUtil.loadImageResource(getClass(), "/icon.png");

		this.navigationButton = NavigationButton.builder()
				.tooltip(PLUGIN_NAME)
				.icon(icon)
				.priority(NAVIGATION_PRIORITY)
				.panel(this.panel)
				.build();

		clientToolbar.addNavigation(navigationButton);
	}

	@Override
	protected void shutDown() throws Exception
	{
		runeShareConnection.setListener(() -> {});
		runeShareApi.cancelRetries();
		if (bankTabSync != null)
		{
			bankTabSync.cancel();
		}

		// shutDown still runs if startUp threw before the button was built.
		if (navigationButton != null)
		{
			clientToolbar.removeNavigation(navigationButton);
			navigationButton = null;
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (event.getGroup().equals(RuneShareConfig.CONFIG_GROUP)) {
			if (event.getKey().equals(RuneShareConfig.API_TOKEN_CONFIG_KEY)) {
				checkApiToken();
			}

			// ConfigChanged is posted on the thread that changed the setting, the EDT for
			// the settings panel, so reading containers has to hop to the client thread.
			if (runeShareSessionTracker != null) {
				if (runeShareConfig.shareLoadout()) {
					clientThread.invokeLater(this::readLoadoutFromClient);
				} else {
					clearLoadout();
				}
			}

			final boolean shareLocation = runeShareConfig.shareLocation();
			SwingUtilities.invokeLater(() -> {
				// Coordinates are only refreshed on the next hit, so drop any that
				// were cached before the player opted out.
				if (!shareLocation) {
					this.panel.clearLocation();
				}
				this.panel.redraw();
			});
		}
	}

	@Subscribe
	public void onWorldChanged(WorldChanged event)
	{
		if (runeShareSessionTracker != null) {
			updateAccountAndWorld();
		}
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied hitsplatApplied)
	{
		Actor actor = hitsplatApplied.getActor();
		if (!(actor instanceof NPC))
		{
			return;
		}

		final Hitsplat hitsplat = hitsplatApplied.getHitsplat();
		final NPC npc = (NPC) actor;

		boolean weAreAttacking = hitsplat.isMine();
		if (weAreAttacking)
		{
			log.debug("You are attacking {}", npc.getName());

			// The ID is read here, on the client thread, because NPC.getId() turns
			// to -1 once the NPC dies or despawns, long before Start Session is clicked.
			final int npcId = npc.getId();
			final boolean npcHasNoDefinition = npcId == -1;

			if (!npcHasNoDefinition)
			{
				this.panel.updateNpc(npcId, readPlayerWorldMapLocation());
			}

			final boolean combatSessionRunning = runeShareSessionTracker.isRunning() && !runeShareSessionTracker.isSkillingSession();
			if (combatSessionRunning)
			{
				sendTaskEventIfDue(false);
			}
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked menuOptionClicked)
	{
		final MenuAction menuAction = menuOptionClicked.getMenuAction();
		final String menuOption = Text.removeTags(menuOptionClicked.getMenuOption());

		if (GAME_OBJECT_OPTIONS.contains(menuAction))
		{
			targetClicked(ClickedTarget.gameObject(resolveObjectId(menuOptionClicked.getId()), menuOption));
		}
		else if (NPC_OPTIONS.contains(menuAction))
		{
			final NPC npc = menuOptionClicked.getMenuEntry().getNpc();
			if (npc != null && npc.getId() != -1)
			{
				targetClicked(ClickedTarget.npc(npc.getId(), menuOption));
			}
		}
	}

	/**
	 * Must run on the client thread. Asks RuneShare straight away, rather than
	 * after the first XP drop, so Start shows as soon as the player clicks a
	 * tree, rock or fishing spot RuneShare knows, even a slow one like a yew.
	 */
	private void targetClicked(ClickedTarget clickedTarget) {
		skillingActivityDetector.targetClicked(clickedTarget);
		if (skillingActivityLookups == null || panel == null || !apiTokenUsable())
		{
			return;
		}

		final long clickNumber = skillingActivityDetector.getClickNumber();
		skillingActivityLookups.lookUp(clickedTarget, skillingActivity -> clientThread.invokeLater(() -> {
			if (skillingActivityDetector.activityFound(skillingActivity, clickNumber))
			{
				this.panel.updateSkillingActivity(skillingActivity, readPlayerWorldMapLocation());
			}
		}));
	}

	@Subscribe
	public void onStatChanged(StatChanged statChanged)
	{
		if (runeShareSessionTracker == null || panel == null)
		{
			return;
		}

		final boolean xpGained = skillingActivityDetector.recordXp(statChanged.getSkill(), statChanged.getXp());
		if (!xpGained)
		{
			return;
		}

		final boolean skillingSessionRunning = runeShareSessionTracker.isRunning() && runeShareSessionTracker.isSkillingSession();
		if (skillingSessionRunning)
		{
			sendTaskEventIfDue(true);
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged itemContainerChanged)
	{
		if (runeShareSessionTracker == null || !runeShareConfig.shareLoadout())
		{
			return;
		}

		final int containerId = itemContainerChanged.getContainerId();
		final Item[] items = itemContainerChanged.getItemContainer().getItems();

		if (containerId == InventoryID.INV)
		{
			runeShareSessionTracker.setBackpackRunescapeItemIds(Loadout.backpackItemIds(items));
		}
		else if (containerId == InventoryID.WORN)
		{
			runeShareSessionTracker.setEquipmentRunescapeItemIds(Loadout.equipmentItemIds(items));
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		if (runeShareSessionTracker == null)
		{
			return;
		}

		final GameState gameState = gameStateChanged.getGameState();
		final boolean leavingCharacter = gameState == GameState.LOGIN_SCREEN || gameState == GameState.HOPPING;
		if (leavingCharacter)
		{
			clearLoadout();
		}

		final boolean characterMayChange = gameState == GameState.LOGIN_SCREEN;
		if (characterMayChange)
		{
			skillingActivityDetector.reset();
			runeShareSessionTracker.setAccountHash(-1);
			if (panel != null)
			{
				panel.clearTarget();
			}
		}

		if (gameState == GameState.LOGGED_IN)
		{
			runeShareSessionTracker.setAccountHash(client.getAccountHash());
		}
	}

	@Subscribe
	public void onGameTick(GameTick gameTick)
	{
		String tag = bankTagsService.getActiveTag();

		if (tag == null) {
			if (this.activeTag != null) {
				this.activeTag = null;
				this.activeItemIds = null;
				this.activeLayout = null;

				log.debug("There is no longer an active tag");

				SwingUtilities.invokeLater(() -> {
					this.panel.updateActiveTag(null, null, null, null);
				});
			}
			return;
		}

		List<Integer> itemIds = tagManager.getItemsForTag(tag);
		Layout layout = bankTagsService.getActiveLayout();

		boolean hasTagChanged = !tag.equals(this.activeTag);
		boolean hasItemIdsChanged = activeItemIds != null && !itemIds.isEmpty() && !itemIds.equals(activeItemIds);
		boolean hasLayoutChanged = (layout != null && activeLayout == null) || (layout == null && activeLayout != null) || (layout != null && activeLayout != null && !Arrays.equals(layout.getLayout(), activeLayout.getLayout()));

		if (hasTagChanged || hasItemIdsChanged || hasLayoutChanged) {
			this.activeTag = tag;
			this.activeItemIds = new ArrayList<>(itemIds);

			if (layout != null) {
				this.activeLayout = new Layout(layout);
			} else {
				this.activeLayout = null;
			}

			log.debug("Active tag has changed to \"{}\"", this.activeTag);

			// The bank is open whenever a tag is active, so the player is logged in and
			// the account type varbit has been loaded.
			final PlayerAccount playerAccount = readPlayerAccountFromClient();

			TagTab activeTagTab = tabManager.find(this.activeTag);
			final List<Integer> itemIdsCopy = this.activeItemIds;
			final Layout layoutCopy = this.activeLayout;

			SwingUtilities.invokeLater(() -> {
				final String apiToken = runeShareConfig.apiToken();
				final boolean apiTokenUsable = apiToken != null && !apiToken.isEmpty() && runeShareConnection.getStatus() != ConnectionStatus.INVALID_TOKEN;
				if (activeTagTab != null && apiTokenUsable && runeShareConfig.autoSave()) {
					log.info("Automatically saving bank tab to RuneShare.");
					bankTabSync.sync(RuneShareBankTab.from(activeTagTab, itemIdsCopy, layoutCopy, playerAccount));
				}

				this.panel.updateActiveTag(activeTagTab, itemIdsCopy, layoutCopy, playerAccount);
			});
		}
	}

	@Provides
	RuneShareConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(RuneShareConfig.class);
	}

	private void checkApiToken() {
		runeShareConnection.reset();

		final String apiToken = runeShareConfig.apiToken();
		if (apiToken != null && !apiToken.isEmpty()) {
			runeShareApi.fetchCurrentUser();
		}
	}

	/**
	 * Must run on the client thread.
	 */
	private void readLoadoutFromClient() {
		if (!runeShareConfig.shareLoadout()) {
			clearLoadout();
			return;
		}

		final ItemContainer backpack = client.getItemContainer(InventoryID.INV);
		final ItemContainer equipment = client.getItemContainer(InventoryID.WORN);

		runeShareSessionTracker.setBackpackRunescapeItemIds(backpack == null ? null : Loadout.backpackItemIds(backpack.getItems()));
		runeShareSessionTracker.setEquipmentRunescapeItemIds(equipment == null ? null : Loadout.equipmentItemIds(equipment.getItems()));
	}

	/**
	 * Must run on the client thread. The location is best effort: the player, or
	 * their location, can be absent, and a session is still worth tracking without
	 * coordinates. Players can also opt out of sharing it entirely, in which case
	 * it is never read in the first place.
	 */
	@Nullable
	private WorldMapLocation readPlayerWorldMapLocation() {
		if (!runeShareConfig.shareLocation())
		{
			return null;
		}

		final Player localPlayer = client.getLocalPlayer();
		// getWorldLocation() is in instance space inside an instance, which
		// doesn't correspond to anywhere on the real map.
		final WorldPoint playerLocation = localPlayer == null ? null : WorldPoint.fromLocalInstance(client, localPlayer.getLocalLocation());
		final WorldPoint localWorld = playerLocation == null ? null : WorldPoint.getMirrorPoint(playerLocation, true);
		return localWorld == null ? null : new WorldMapLocation(localWorld.getX(), localWorld.getY(), localWorld.getPlane());
	}

	/**
	 * Must run on the client thread. Some objects, such as those that change with
	 * a quest or a varbit, are clicked through a parent id; RuneShare knows them by
	 * the id of the object the player actually sees.
	 */
	private int resolveObjectId(int clickedObjectId) {
		final ObjectComposition objectDefinition = client.getObjectDefinition(clickedObjectId);
		final ObjectComposition visibleObject = objectDefinition == null || objectDefinition.getImpostorIds() == null ? null : objectDefinition.getImpostor();
		return visibleObject == null ? clickedObjectId : visibleObject.getId();
	}

	/**
	 * Must run on the client thread. Each event carries total XP, so sending at
	 * most one every {@link #TIME_BETWEEN_TASK_EVENTS_MS} loses nothing. A
	 * skilling session sends every skill's total, since one activity can train
	 * several, such as Fishing, Agility and Strength from barbarian fishing.
	 */
	private void sendTaskEventIfDue(boolean skillingSession) {
		final boolean sessionBelongsToAnotherCharacter = client.getAccountHash() != runeShareSessionTracker.getSessionAccountHash();
		final boolean sessionBelongsToAnotherProgression = !PlayerAccount.xpProfile(client.getWorldType()).equals(runeShareSessionTracker.getSessionXpProfile());
		if (sessionBelongsToAnotherCharacter || sessionBelongsToAnotherProgression)
		{
			return;
		}

		final long currentTimeInMs = System.currentTimeMillis();
		final boolean taskEventDue = lastTaskEventSentAtMs == null || lastTaskEventSentAtMs + TIME_BETWEEN_TASK_EVENTS_MS < currentTimeInMs;
		if (!taskEventDue)
		{
			return;
		}

		final RuneShareTaskEvent.RuneShareTaskEventBuilder xpSnapshot = skillingSession ? readSkillsXp() : readCombatXp();
		SwingUtilities.invokeLater(() -> runeShareSessionTracker.sendXp(xpSnapshot));

		lastTaskEventSentAtMs = currentTimeInMs;
	}

	private void clearLoadout() {
		runeShareSessionTracker.setBackpackRunescapeItemIds(null);
		runeShareSessionTracker.setEquipmentRunescapeItemIds(null);
	}

	/**
	 * Must run on the client thread. Login sends every skill's total through
	 * StatChanged, which sets the baselines; enabling the plugin while already
	 * logged in sends nothing, so without this the first gain would be missed.
	 */
	private void recordXpBaselines() {
		for (final Skill skill : ALL_SKILLS)
		{
			skillingActivityDetector.recordXp(skill, client.getSkillExperience(skill));
		}
	}

	/**
	 * Without a working token every lookup would be refused, and a refusal
	 * would mark the connection as broken.
	 */
	private boolean apiTokenUsable() {
		final String apiToken = runeShareConfig.apiToken();
		final ConnectionStatus connectionStatus = runeShareConnection.getStatus();
		return apiToken != null && !apiToken.isEmpty() && connectionStatus != ConnectionStatus.INVALID_TOKEN && connectionStatus != ConnectionStatus.API_DISABLED;
	}

	/**
	 * Must run on the client thread.
	 */
	private RuneShareTaskEvent.RuneShareTaskEventBuilder readCombatXp() {
		return RuneShareTaskEvent.builder()
				.attackXp(client.getSkillExperience(Skill.ATTACK))
				.strengthXp(client.getSkillExperience(Skill.STRENGTH))
				.defenceXp(client.getSkillExperience(Skill.DEFENCE))
				.rangedXp(client.getSkillExperience(Skill.RANGED))
				.magicXp(client.getSkillExperience(Skill.MAGIC))
				.hitpointsXp(client.getSkillExperience(Skill.HITPOINTS))
				.slayerXp(client.getSkillExperience(Skill.SLAYER));
	}

	/**
	 * Must run on the client thread.
	 */
	private RuneShareTaskEvent.RuneShareTaskEventBuilder readSkillsXp() {
		final Map<String, Integer> xpBySkillName = new LinkedHashMap<>();
		for (final Skill skill : ALL_SKILLS)
		{
			xpBySkillName.put(skill.getName(), client.getSkillExperience(skill));
		}
		return RuneShareTaskEvent.builder().skillsXp(xpBySkillName);
	}

	/**
	 * Must run on the client thread. Moving to a world with its own XP, such as
	 * Leagues, makes every total jump or drop, so the XP baselines start again.
	 */
	private void updateAccountAndWorld() {
		final EnumSet<WorldType> xpProfile = PlayerAccount.xpProfile(client.getWorldType());
		if (lastXpProfile != null && !lastXpProfile.equals(xpProfile))
		{
			skillingActivityDetector.reset();
		}
		lastXpProfile = xpProfile;

		runeShareSessionTracker.setAccountHash(client.getAccountHash());
		runeShareSessionTracker.setAccountType(getAccountType());
		runeShareSessionTracker.setWorldTypes(client.getWorldType());
	}

	private String getAccountType() {
		return PlayerAccount.accountType(client.getVarbitValue(Varbits.ACCOUNT_TYPE));
	}

	/**
	 * Must run on the client thread.
	 */
	private PlayerAccount readPlayerAccountFromClient() {
		return PlayerAccount.from(client.getVarbitValue(Varbits.ACCOUNT_TYPE), client.getWorldType());
	}
}
