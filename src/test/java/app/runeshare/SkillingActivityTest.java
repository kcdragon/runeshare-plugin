package app.runeshare;

import app.runeshare.api.RuneShareTaskEvent;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.runelite.api.Skill;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SkillingActivityTest
{
	private final Gson runeshareGson = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();

	@Test
	public void describesWhatWillBeTracked()
	{
		assertEquals("Chopping: Yew tree", new SkillingActivity(ClickedTarget.gameObject(10822, "Chop down", "Yew tree"), Skill.WOODCUTTING).describe());
		assertEquals("Mining: Iron rocks", new SkillingActivity(ClickedTarget.gameObject(11364, "Mine", "Iron rocks"), Skill.MINING).describe());
		assertEquals("Fishing: Fishing spot (Cage)", new SkillingActivity(ClickedTarget.npc(1522, "Cage", "Fishing spot"), Skill.FISHING).describe());
	}

	@Test
	public void treesAndRocksStartWithTheObjectId()
	{
		final SkillingActivity yewTree = new SkillingActivity(ClickedTarget.gameObject(10822, "Chop down", "Yew tree"), Skill.WOODCUTTING);

		assertEquals(
				"{\"object_runescape_id\":10822,\"menu_option\":\"Chop down\",\"leagues\":false,\"world_map_x_coordinate\":3087,\"world_map_y_coordinate\":3481,\"world_map_plane\":0}",
				runeshareGson.toJson(yewTree.toStartTaskSession(new WorldMapLocation(3087, 3481, 0))));
	}

	@Test
	public void fishingSpotsStartWithTheNpcIdAndNoLocationWhenItIsNotShared()
	{
		final SkillingActivity lobsters = new SkillingActivity(ClickedTarget.npc(1522, "Cage", "Fishing spot"), Skill.FISHING);

		assertEquals(
				"{\"npc_runescape_id\":1522,\"menu_option\":\"Cage\",\"leagues\":false}",
				runeshareGson.toJson(lobsters.toStartTaskSession(null)));
	}

	@Test
	public void combatTaskEventsLeaveOutSkillXp()
	{
		final RuneShareTaskEvent combatTaskEvent = RuneShareTaskEvent.builder().taskSessionId(1).attackXp(10).build();

		assertFalse(runeshareGson.toJson(combatTaskEvent).contains("skill_xp"));
	}

	@Test
	public void skillingTaskEventsSendSkillXpEvenWhenItIsZero()
	{
		final RuneShareTaskEvent skillingTaskEvent = RuneShareTaskEvent.builder().taskSessionId(1).skillXp(0).build();

		assertTrue(runeshareGson.toJson(skillingTaskEvent).contains("\"skill_xp\":0"));
	}
}
