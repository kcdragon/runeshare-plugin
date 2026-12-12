package app.runeshare;

import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import org.junit.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlannerCharacterTest
{
	@Test
	public void namesTheLeagueFromTheLeagueTypeVarbit()
	{
		assertEquals("Leagues I", PlannerCharacter.leagueName(1));
		assertEquals("Leagues IV", PlannerCharacter.leagueName(4));
		assertEquals("Leagues V", PlannerCharacter.leagueName(5));
		assertEquals("Leagues VI", PlannerCharacter.leagueName(6));
		assertEquals("Leagues IX", PlannerCharacter.leagueName(9));
		assertEquals("Leagues XIV", PlannerCharacter.leagueName(14));
	}

	@Test
	public void namesNoLeagueWhenTheVarbitIsUnset()
	{
		assertNull(PlannerCharacter.leagueName(0));
		assertNull(PlannerCharacter.leagueName(-1));
	}

	@Test
	public void syncsOrdinaryMembersAndLeaguesWorlds()
	{
		assertTrue(PlannerCharacter.syncsRealProgress(EnumSet.noneOf(WorldType.class)));
		assertTrue(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.MEMBERS, WorldType.SKILL_TOTAL)));
		assertTrue(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.MEMBERS, WorldType.SEASONAL)));
	}

	@Test
	public void skipsWorldsWhereTheCharacterHasOtherStats()
	{
		assertFalse(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.SEASONAL, WorldType.DEADMAN)));
		assertFalse(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.MEMBERS, WorldType.BETA_WORLD)));
		assertFalse(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.TOURNAMENT_WORLD)));
		assertFalse(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.FRESH_START_WORLD)));
		assertFalse(PlannerCharacter.syncsRealProgress(EnumSet.of(WorldType.QUEST_SPEEDRUNNING)));
		assertFalse(PlannerCharacter.syncsRealProgress(null));
	}

	@Test
	public void sendsEverySkillButOverallByName()
	{
		final Map<String, Integer> levels = PlannerCharacter.levelsBySkillName(skill -> skill == Skill.FISHING ? 52 : 70);

		assertEquals(Integer.valueOf(52), levels.get("Fishing"));
		assertEquals(Integer.valueOf(70), levels.get("Attack"));
		assertFalse(levels.containsKey("Overall"));
		assertEquals(Arrays.stream(Skill.values()).filter(skill -> skill != Skill.OVERALL).count(), levels.size());
	}

	@Test
	public void keepsLevelsWithinWhatRuneShareAccepts()
	{
		final Map<String, Integer> levels = PlannerCharacter.levelsBySkillName(skill -> skill == Skill.ATTACK ? 0 : 126);

		assertEquals(Integer.valueOf(1), levels.get("Attack"));
		assertEquals(Integer.valueOf(99), levels.get("Strength"));
	}
}
