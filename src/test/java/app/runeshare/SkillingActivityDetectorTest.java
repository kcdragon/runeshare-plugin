package app.runeshare;

import net.runelite.api.Skill;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SkillingActivityDetectorTest
{
	private static final ClickedTarget YEW_TREE = ClickedTarget.gameObject(10822, "Chop down", "Yew tree");
	private static final ClickedTarget IRON_ROCKS = ClickedTarget.gameObject(11364, "Mine", "Iron rocks");
	private static final ClickedTarget FISHING_SPOT = ClickedTarget.npc(1522, "Cage", "Fishing spot");
	private static final ClickedTarget BANK_BOOTH = ClickedTarget.gameObject(10355, "Bank", "Bank booth");

	private SkillingActivityDetector detector;

	@Before
	public void setUp()
	{
		detector = new SkillingActivityDetector();
		detector.recordXp(Skill.WOODCUTTING, 1000);
		detector.recordXp(Skill.MINING, 500);
		detector.recordXp(Skill.FISHING, 2000);
	}

	@Test
	public void gatheringXpAfterAClickIsAnActivityAtThatTarget()
	{
		detector.targetClicked(YEW_TREE);

		assertTrue(detector.recordXp(Skill.WOODCUTTING, 1175));
		assertEquals(new SkillingActivity(YEW_TREE, Skill.WOODCUTTING), detector.activityForGainIn(Skill.WOODCUTTING));
	}

	@Test
	public void fishingSpotsGiveFishing()
	{
		detector.targetClicked(FISHING_SPOT);

		assertEquals(new SkillingActivity(FISHING_SPOT, Skill.FISHING), detector.activityForGainIn(Skill.FISHING));
	}

	@Test
	public void theLatestClickWins()
	{
		detector.targetClicked(YEW_TREE);
		detector.targetClicked(FISHING_SPOT);

		assertEquals(FISHING_SPOT, detector.activityForGainIn(Skill.FISHING).getTarget());
	}

	@Test
	public void onlyRisingXpIsAGain()
	{
		assertFalse(detector.recordXp(Skill.WOODCUTTING, 1000));
		assertFalse(detector.recordXp(Skill.WOODCUTTING, 900));
		assertTrue(detector.recordXp(Skill.WOODCUTTING, 1100));
	}

	@Test
	public void theFirstXpSeenForASkillIsOnlyABaseline()
	{
		detector.reset();

		assertFalse(detector.recordXp(Skill.WOODCUTTING, 5000));
		assertTrue(detector.recordXp(Skill.WOODCUTTING, 5175));
	}

	@Test
	public void xpWithoutAClickIsNotAnActivity()
	{
		assertNull(detector.activityForGainIn(Skill.WOODCUTTING));
	}

	@Test
	public void aClickedObjectCanNeverGiveFishing()
	{
		detector.targetClicked(YEW_TREE);

		assertNull(detector.activityForGainIn(Skill.FISHING));
	}

	@Test
	public void aFishingSpotCanNeverGiveWoodcuttingOrMining()
	{
		detector.targetClicked(FISHING_SPOT);
		detector.activityForGainIn(Skill.FISHING);

		assertNull(detector.activityForGainIn(Skill.WOODCUTTING));
		assertNull(detector.activityForGainIn(Skill.MINING));
	}

	@Test
	public void aConfirmedTargetKeepsItsSkill()
	{
		detector.targetClicked(IRON_ROCKS);
		assertEquals(Skill.MINING, detector.activityForGainIn(Skill.MINING).getSkill());

		assertNull(detector.activityForGainIn(Skill.WOODCUTTING));
		assertEquals(Skill.MINING, detector.activityForGainIn(Skill.MINING).getSkill());
	}

	@Test
	public void aNewClickCanBeConfirmedForAnotherSkill()
	{
		detector.targetClicked(IRON_ROCKS);
		detector.activityForGainIn(Skill.MINING);
		detector.targetClicked(YEW_TREE);

		assertEquals(new SkillingActivity(YEW_TREE, Skill.WOODCUTTING), detector.activityForGainIn(Skill.WOODCUTTING));
	}

	@Test
	public void resetForgetsTheClickAndTheXp()
	{
		detector.targetClicked(YEW_TREE);
		detector.reset();

		assertFalse(detector.recordXp(Skill.WOODCUTTING, 5000));
		assertNull(detector.activityForGainIn(Skill.WOODCUTTING));
	}
}
