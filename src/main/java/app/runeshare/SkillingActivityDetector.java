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
 * XP in a gathering skill goes up after it.
 * <p>
 * Only ever used from the client thread.
 */
public class SkillingActivityDetector {
    static final Set<Skill> GATHERING_SKILLS = EnumSet.of(Skill.WOODCUTTING, Skill.MINING, Skill.FISHING);

    private final Map<Skill, Integer> lastXpBySkill = new EnumMap<>(Skill.class);

    @Nullable
    private ClickedTarget lastClickedTarget = null;

    public void targetClicked(ClickedTarget clickedTarget) {
        this.lastClickedTarget = clickedTarget;
    }

    /**
     * Returns the activity the XP came from, or null when it didn't come from
     * gathering at the last clicked target.
     */
    @Nullable
    public SkillingActivity xpChanged(Skill skill, int xp) {
        final Integer previousXp = lastXpBySkill.put(skill, xp);
        final boolean xpWentUp = previousXp != null && xp > previousXp;
        if (!xpWentUp || !GATHERING_SKILLS.contains(skill) || lastClickedTarget == null) {
            return null;
        }

        return new SkillingActivity(lastClickedTarget, skill);
    }

    /**
     * For when the player leaves their character: the next XP seen may belong to
     * another account, so it can't be compared with what came before.
     */
    public void reset() {
        lastXpBySkill.clear();
        lastClickedTarget = null;
    }
}
