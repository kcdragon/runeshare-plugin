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
	private static final ClickedTarget YEW_TREE = ClickedTarget.gameObject(10822, "Chop down");
	private static final ClickedTarget FISHING_SPOT = ClickedTarget.npc(1522, "Cage");

	private SkillingActivityDetector detector;

	@Before
	public void setUp()
	{
		detector = new SkillingActivityDetector();
		detector.recordXp(Skill.WOODCUTTING, 1000);
	}

	@Test
	public void onlyRisingXpIsAGain()
	{
		assertTrue(detector.recordXp(Skill.WOODCUTTING, 1175));
		assertFalse(detector.recordXp(Skill.WOODCUTTING, 1175));
		assertFalse(detector.recordXp(Skill.WOODCUTTING, 100));
	}

	@Test
	public void theFirstXpSeenForASkillIsOnlyABaseline()
	{
		assertFalse(detector.recordXp(Skill.SAILING, 5000));
		assertTrue(detector.recordXp(Skill.SAILING, 5100));
	}

	@Test
	public void anyClickedTargetIsLookedUpWhateverItIs()
	{
		assertNull(detector.targetToLookUp());

		detector.targetClicked(YEW_TREE);
		assertEquals(YEW_TREE, detector.targetToLookUp());

		detector.targetClicked(FISHING_SPOT);
		assertEquals(FISHING_SPOT, detector.targetToLookUp());
	}

	@Test
	public void aFoundActivityStopsLookupsUntilTheNextClick()
	{
		detector.targetClicked(YEW_TREE);

		assertTrue(detector.activityFound(new SkillingActivity(YEW_TREE, "Woodcutting: Yew trees")));
		assertNull(detector.targetToLookUp());
		assertFalse(detector.activityFound(new SkillingActivity(YEW_TREE, "Firemaking: Yew logs")));

		detector.targetClicked(YEW_TREE);
		assertEquals(YEW_TREE, detector.targetToLookUp());
	}

	@Test
	public void anAnswerForAnEarlierClickIsIgnored()
	{
		detector.targetClicked(YEW_TREE);
		detector.targetClicked(FISHING_SPOT);

		assertFalse(detector.activityFound(new SkillingActivity(YEW_TREE, "Woodcutting: Yew trees")));
		assertEquals(FISHING_SPOT, detector.targetToLookUp());
	}

	@Test
	public void resetForgetsTheClickAndTheXp()
	{
		detector.targetClicked(YEW_TREE);
		detector.reset();

		assertNull(detector.targetToLookUp());
		assertFalse(detector.recordXp(Skill.WOODCUTTING, 2000));
	}
}
