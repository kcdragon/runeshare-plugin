package app.runeshare;

import app.runeshare.api.RuneShareTaskEvent;
import app.runeshare.api.StartTaskSession;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.runelite.api.Skill;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class SkillingActivityTest
{
	private final Gson runeshareGson = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();

	@Test
	public void combatStartsHaveNoSkillingFields()
	{
		final StartTaskSession combatStart = StartTaskSession.at(new WorldMapLocation(1, 2, 0)).npcRunescapeId(8059).build();

		assertEquals(
				json("{\"npc_runescape_id\":8059,\"leagues\":false,\"world_map_x_coordinate\":1,\"world_map_y_coordinate\":2,\"world_map_plane\":0}"),
				runeshareGson.toJsonTree(combatStart));
	}

	private JsonObject json(String text)
	{
		return runeshareGson.fromJson(text, JsonObject.class);
	}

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
				json("{\"object_runescape_id\":10822,\"menu_option\":\"Chop down\",\"leagues\":false,\"world_map_x_coordinate\":3087,\"world_map_y_coordinate\":3481,\"world_map_plane\":0}"),
				runeshareGson.toJsonTree(yewTree.toStartTaskSession(new WorldMapLocation(3087, 3481, 0))));
	}

	@Test
	public void fishingSpotsStartWithTheNpcIdAndNoLocationWhenItIsNotShared()
	{
		final SkillingActivity lobsters = new SkillingActivity(ClickedTarget.npc(1522, "Cage", "Fishing spot"), Skill.FISHING);

		assertEquals(
				json("{\"npc_runescape_id\":1522,\"menu_option\":\"Cage\",\"leagues\":false}"),
				runeshareGson.toJsonTree(lobsters.toStartTaskSession(null)));
	}

	@Test
	public void combatTaskEventsLeaveOutSkillsXp()
	{
		final RuneShareTaskEvent combatTaskEvent = RuneShareTaskEvent.builder().taskSessionId(1).attackXp(10).build();

		assertFalse(runeshareGson.toJsonTree(combatTaskEvent).getAsJsonObject().has("skills_xp"));
	}

	@Test
	public void skillingTaskEventsSendEverySkillKeyedByItsName()
	{
		final Map<String, Integer> xpBySkillName = new LinkedHashMap<>();
		xpBySkillName.put("Fishing", 1_000_000);
		xpBySkillName.put("Agility", 0);
		xpBySkillName.put("Strength", 737_627);
		final RuneShareTaskEvent skillingTaskEvent = RuneShareTaskEvent.builder().taskSessionId(1).skillsXp(xpBySkillName).build();

		assertEquals(
				json("{\"Fishing\":1000000,\"Agility\":0,\"Strength\":737627}"),
				runeshareGson.toJsonTree(skillingTaskEvent).getAsJsonObject().get("skills_xp"));
	}
}
