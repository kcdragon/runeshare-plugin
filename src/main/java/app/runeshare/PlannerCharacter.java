package app.runeshare;

import net.runelite.api.Skill;
import net.runelite.api.WorldType;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * What the Unlock Planner sync sends for the logged in character, worked out from
 * values read off the client so it can be tested without one.
 */
public class PlannerCharacter
{
	private static final int MIN_LEVEL = 1;
	private static final int MAX_LEVEL = 99;

	private static final EnumSet<WorldType> WORLDS_WITH_THEIR_OWN_STATS = EnumSet.of(
			WorldType.DEADMAN,
			WorldType.BETA_WORLD,
			WorldType.TOURNAMENT_WORLD,
			WorldType.FRESH_START_WORLD,
			WorldType.QUEST_SPEEDRUNNING,
			WorldType.NOSAVE_MODE,
			WorldType.PVP_ARENA,
			WorldType.LAST_MAN_STANDING);

	private static final int[] ROMAN_VALUES = { 1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1 };
	private static final String[] ROMAN_SYMBOLS = { "M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I" };

	/**
	 * Leagues worlds are synced too, each league to its own planner. Worlds whose
	 * characters don't keep the account's real progress are not.
	 */
	static boolean syncsRealProgress(@Nullable final EnumSet<WorldType> worldTypes)
	{
		if (worldTypes == null)
		{
			return false;
		}

		return worldTypes.stream().noneMatch(WORLDS_WITH_THEIR_OWN_STATS::contains);
	}

	/**
	 * Names the league the way RuneShare does, "Leagues VI" for the sixth, from the
	 * league type varbit. Returns null when it doesn't name one.
	 */
	@Nullable
	static String leagueName(final int leagueTypeVarbitValue)
	{
		if (leagueTypeVarbitValue <= 0)
		{
			return null;
		}

		return "Leagues " + romanNumeral(leagueTypeVarbitValue);
	}

	static Map<String, Integer> levelsBySkillName(final ToIntFunction<Skill> realLevel)
	{
		final Map<String, Integer> levels = new LinkedHashMap<>();
		for (final Skill skill : Skill.values())
		{
			if (skill == Skill.OVERALL)
			{
				continue;
			}

			final int level = Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, realLevel.applyAsInt(skill)));
			levels.put(skill.getName(), level);
		}
		return levels;
	}

	private static String romanNumeral(final int number)
	{
		final StringBuilder numeral = new StringBuilder();
		int remainder = number;
		for (int i = 0; i < ROMAN_VALUES.length; i++)
		{
			while (remainder >= ROMAN_VALUES[i])
			{
				numeral.append(ROMAN_SYMBOLS[i]);
				remainder -= ROMAN_VALUES[i];
			}
		}
		return numeral.toString();
	}
}
