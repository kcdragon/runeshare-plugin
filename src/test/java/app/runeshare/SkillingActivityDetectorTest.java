package app.runeshare;

import net.runelite.api.Skill;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class SkillingActivityDetectorTest
{
	private static final ClickedTarget YEW_TREE = ClickedTarget.gameObject(10822, "Chop down", "Yew tree");
	private static final ClickedTarget FISHING_SPOT = ClickedTarget.npc(1522, "Cage", "Fishing spot");

	private SkillingActivityDetector detector;

	@Before
	public void setUp()
	{
		detector = new SkillingActivityDetector();
		detector.xpChanged(Skill.WOODCUTTING, 1000);
		detector.xpChanged(Skill.FISHING, 2000);
		detector.xpChanged(Skill.FIREMAKING, 3000);
	}

	@Test
	public void gatheringXpAfterAClickIsAnActivityAtThatTarget()
	{
		detector.targetClicked(YEW_TREE);

		assertEquals(new SkillingActivity(YEW_TREE, Skill.WOODCUTTING), detector.xpChanged(Skill.WOODCUTTING, 1175));
	}

	@Test
	public void theSkillComesFromTheXpNotTheTarget()
	{
		detector.targetClicked(FISHING_SPOT);

		assertEquals(Skill.FISHING, detector.xpChanged(Skill.FISHING, 2090).getSkill());
	}

	@Test
	public void theLatestClickWins()
	{
		detector.targetClicked(YEW_TREE);
		detector.targetClicked(FISHING_SPOT);

		assertEquals(FISHING_SPOT, detector.xpChanged(Skill.FISHING, 2090).getTarget());
	}

	@Test
	public void aClickWithoutXpIsNotAnActivity()
	{
		detector.targetClicked(ClickedTarget.gameObject(10355, "Bank", "Bank booth"));

		assertNull(detector.xpChanged(Skill.WOODCUTTING, 1000));
	}

	@Test
	public void xpWithoutAClickIsNotAnActivity()
	{
		assertNull(detector.xpChanged(Skill.WOODCUTTING, 1175));
	}

	@Test
	public void xpInOtherSkillsIsNotAnActivity()
	{
		detector.targetClicked(YEW_TREE);

		assertNull(detector.xpChanged(Skill.FIREMAKING, 3200));
	}

	@Test
	public void theFirstXpSeenForASkillIsOnlyABaseline()
	{
		detector.targetClicked(YEW_TREE);

		assertNull(detector.xpChanged(Skill.MINING, 500));
		assertEquals(Skill.MINING, detector.xpChanged(Skill.MINING, 535).getSkill());
	}

	@Test
	public void resetForgetsTheClickAndTheXp()
	{
		detector.targetClicked(YEW_TREE);
		detector.reset();

		assertNull(detector.xpChanged(Skill.WOODCUTTING, 5000));
		detector.targetClicked(YEW_TREE);
		assertNull(detector.xpChanged(Skill.WOODCUTTING, 5000));
	}
}
