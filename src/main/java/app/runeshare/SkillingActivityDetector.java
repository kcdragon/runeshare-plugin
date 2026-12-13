package app.runeshare;

import net.runelite.api.Skill;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Works out what the player is gathering from the last game object or NPC they
 * clicked and the XP that follows. A click alone proves nothing, since it could
 * be a bank booth or a shopkeeper, so a target only becomes an activity once
 * XP goes up in a gathering skill that target can give: Woodcutting or Mining
 * for a game object, Fishing for an NPC (fishing spots are NPCs). The first
 * skill confirmed for a click sticks, so a late XP drop from something else
 * can't relabel it.
 * <p>
 * Only ever used from the client thread.
 */
public class SkillingActivityDetector {
    private static final Set<Skill> GAME_OBJECT_SKILLS = EnumSet.of(Skill.WOODCUTTING, Skill.MINING);

    private static final Set<Skill> NPC_SKILLS = EnumSet.of(Skill.FISHING);

    private final Map<Skill, Integer> lastXpBySkill = new EnumMap<>(Skill.class);

    @Nullable
    private ClickedTarget lastClickedTarget = null;

    @Nullable
    private Skill confirmedSkill = null;

    public void targetClicked(ClickedTarget clickedTarget) {
        this.lastClickedTarget = clickedTarget;
        this.confirmedSkill = null;
    }

    /**
     * Returns whether the XP went up. The first total seen for a skill is only a
     * baseline, so it never counts as a gain.
     */
    public boolean recordXp(Skill skill, int xp) {
        final Integer previousXp = lastXpBySkill.put(skill, xp);
        return previousXp != null && xp > previousXp;
    }

    /**
     * The activity a gain in this skill came from, or null when it didn't come
     * from gathering at the last clicked target.
     */
    @Nullable
    public SkillingActivity activityForGainIn(Skill skill) {
        if (lastClickedTarget == null || !skillsGivenBy(lastClickedTarget).contains(skill)) {
            return null;
        }

        final boolean confirmedForAnotherSkill = confirmedSkill != null && confirmedSkill != skill;
        if (confirmedForAnotherSkill) {
            return null;
        }

        confirmedSkill = skill;
        return new SkillingActivity(lastClickedTarget, skill);
    }

    /**
     * For when the player leaves their character: the next XP seen may belong to
     * another account, so it can't be compared with what came before.
     */
    public void reset() {
        lastXpBySkill.clear();
        lastClickedTarget = null;
        confirmedSkill = null;
    }

    public static Set<Skill> gatheringSkills() {
        final Set<Skill> gatheringSkills = EnumSet.copyOf(GAME_OBJECT_SKILLS);
        gatheringSkills.addAll(NPC_SKILLS);
        return gatheringSkills;
    }

    private static Set<Skill> skillsGivenBy(ClickedTarget clickedTarget) {
        return clickedTarget.getNpcRunescapeId() != null ? NPC_SKILLS : GAME_OBJECT_SKILLS;
    }
}
