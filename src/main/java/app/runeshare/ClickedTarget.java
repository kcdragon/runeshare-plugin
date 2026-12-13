package app.runeshare;

import lombok.Value;

import javax.annotation.Nullable;

/**
 * A game object or NPC the player chose an option on, such as "Chop down" on
 * a yew tree or "Cage" on a fishing spot. Exactly one of the two ids is set.
 * Only RuneShare knows which of these are skilling activities.
 */
@Value
public class ClickedTarget {
    @Nullable
    Integer objectRunescapeId;

    @Nullable
    Integer npcRunescapeId;

    String menuOption;

    public static ClickedTarget gameObject(int objectRunescapeId, String menuOption) {
        return new ClickedTarget(objectRunescapeId, null, menuOption);
    }

    public static ClickedTarget npc(int npcRunescapeId, String menuOption) {
        return new ClickedTarget(null, npcRunescapeId, menuOption);
    }
}
