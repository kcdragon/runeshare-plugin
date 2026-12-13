package app.runeshare;

import lombok.Value;

import javax.annotation.Nullable;

/**
 * A game object or NPC the player chose an option on, such as "Chop down" on
 * a yew tree or "Cage" on a fishing spot. Exactly one of the two ids is set.
 */
@Value
public class ClickedTarget {
    @Nullable
    Integer objectRunescapeId;

    @Nullable
    Integer npcRunescapeId;

    String menuOption;

    String name;

    public static ClickedTarget gameObject(int objectRunescapeId, String menuOption, String name) {
        return new ClickedTarget(objectRunescapeId, null, menuOption, name);
    }

    public static ClickedTarget npc(int npcRunescapeId, String menuOption, String name) {
        return new ClickedTarget(null, npcRunescapeId, menuOption, name);
    }
}
