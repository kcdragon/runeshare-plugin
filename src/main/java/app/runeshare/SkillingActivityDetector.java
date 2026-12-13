package app.runeshare;

import net.runelite.api.Skill;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * Pairs the last game object or NPC the player clicked with the XP that
 * follows. It knows nothing about which targets or skills make up an activity:
 * a click followed by XP in any skill is only a candidate, and RuneShare says
 * whether it's an activity it tracks. Once RuneShare has named an activity for
 * a click, later XP can't replace it until the player clicks again. Each click
 * gets its own number, so an answer that arrives late is only ever shown for
 * the click it was asked for, even when the player clicks the same target again
 * or logs out in between.
 * <p>
 * Only ever used from the client thread.
 */
public class SkillingActivityDetector {
    private final Map<Skill, Integer> lastXpBySkill = new EnumMap<>(Skill.class);

    @Nullable
    private ClickedTarget lastClickedTarget = null;

    private boolean activityFoundForLastClick = false;

    private long clickNumber = 0;

    public void targetClicked(ClickedTarget clickedTarget) {
        this.lastClickedTarget = clickedTarget;
        this.activityFoundForLastClick = false;
        this.clickNumber++;
    }

    /**
     * Identifies the last click, to hand back to {@link #activityFound} with the
     * answer to a lookup made for it.
     */
    public long getClickNumber() {
        return clickNumber;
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
     * The target to ask RuneShare about after an XP gain, or null when nothing
     * was clicked or RuneShare already named the activity for this click.
     */
    @Nullable
    public ClickedTarget targetToLookUp() {
        return activityFoundForLastClick ? null : lastClickedTarget;
    }

    /**
     * Returns whether the activity should be shown: false when the player has
     * clicked again or logged out since the lookup started, or an activity was
     * already found for this click.
     */
    public boolean activityFound(SkillingActivity skillingActivity, long lookedUpForClickNumber) {
        final boolean forLastClick = lookedUpForClickNumber == clickNumber && skillingActivity.getTarget().equals(lastClickedTarget);
        if (!forLastClick || activityFoundForLastClick) {
            return false;
        }

        activityFoundForLastClick = true;
        return true;
    }

    /**
     * For when the player leaves their character: the next XP seen may belong to
     * another account, so it can't be compared with what came before.
     */
    public void reset() {
        lastXpBySkill.clear();
        lastClickedTarget = null;
        activityFoundForLastClick = false;
        clickNumber++;
    }
}
