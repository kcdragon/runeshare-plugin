package app.runeshare;

import app.runeshare.api.*;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;

import javax.annotation.Nullable;
import javax.swing.SwingUtilities;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * Sessions are started and stopped on the EDT, and responses from RuneShare are
 * handed back to the EDT before touching the session or calling the handlers
 * passed in. {@code running}, {@code sessionSkill} and {@code sessionAccountHash}
 * are also read by the client thread, hence volatile.
 */
@Slf4j
public class RuneShareSessionTracker {

    @NonNull
    private final RuneShareApi runeShareApi;

    @Getter
    private volatile boolean running = false;

    private Integer taskSessionId = null;

    /**
     * The skill a skilling session tracks, or null for a combat session.
     */
    @Getter
    @Nullable
    private volatile Skill sessionSkill = null;

    /**
     * The account the session was started on, so XP from another character
     * logged in later is never sent to it.
     */
    @Getter
    private volatile long sessionAccountHash = -1;

    @Setter
    private volatile long accountHash = -1;

    @Setter
    private EnumSet<WorldType> worldTypes = null;

    @Setter
    private String accountType = null;

    @Setter
    private volatile List<Integer> backpackRunescapeItemIds = null;

    @Setter
    private volatile List<Integer> equipmentRunescapeItemIds = null;

    public RuneShareSessionTracker(RuneShareApi runeShareApi) {
        this.runeShareApi = runeShareApi;
    }

    public void start(final StartTaskSession startTaskSession, @Nullable final Skill skill, final StartTaskSessionResponseHandler startTaskSessionResponseHandler) {
        final long startingAccountHash = accountHash;
        startTaskSession.setAccountType(accountType);
        // worldTypes is populated from the client thread, which may not have run
        // yet when a session is started, in which case this is not Leagues.
        startTaskSession.setLeagues(PlayerAccount.isLeagues(worldTypes));
        startTaskSession.setBackpackRunescapeItemIds(backpackRunescapeItemIds);
        startTaskSession.setEquipmentRunescapeItemIds(equipmentRunescapeItemIds);
        runeShareApi.startTaskSession(startTaskSession, new StartTaskSessionResponseHandler() {
            @Override
            public void onSuccess(StartTaskSessionResponse startTaskSessionResponse) {
                SwingUtilities.invokeLater(() -> {
                    sessionSkill = skill;
                    sessionAccountHash = startingAccountHash;
                    taskSessionId = startTaskSessionResponse.getTaskSessionId();
                    running = true;
                    startTaskSessionResponseHandler.onSuccess(startTaskSessionResponse);
                });
            }

            @Override
            public void onFailure(String reason) {
                SwingUtilities.invokeLater(() -> startTaskSessionResponseHandler.onFailure(reason));
            }
        });
    }

    public void updateXp(int attackXp, int strengthXp, int defenceXp, int rangedXp, int magicXp, int hitpointsXp, int slayerXp, @Nullable Map<String, Integer> skillsXp) {
        if (!running) {
            return;
        }

        final RuneShareTaskEvent runeShareTaskEvent = RuneShareTaskEvent
                .builder()
                .taskSessionId(this.taskSessionId)
                .attackXp(attackXp)
                .strengthXp(strengthXp)
                .defenceXp(defenceXp)
                .rangedXp(rangedXp)
                .magicXp(magicXp)
                .hitpointsXp(hitpointsXp)
                .slayerXp(slayerXp)
                .skillsXp(skillsXp)
                .build();

        runeShareApi.createTaskEvent(runeShareTaskEvent);
    }

    /**
     * Forgets the running session without telling RuneShare, for when the token
     * has been rejected and a stop request could never succeed.
     */
    public void abandon() {
        this.running = false;
        this.taskSessionId = null;
        this.sessionSkill = null;
    }

    public void stop(StopTaskSessionResponseHandler stopTaskSessionResponseHandler) {
        this.running = false;
        this.sessionSkill = null;

        final StopTaskSession stopTaskSession = StopTaskSession.builder().taskSessionId(this.taskSessionId).build();
        runeShareApi.stopTaskSession(stopTaskSession, new StopTaskSessionResponseHandler() {
            @Override
            public void onSuccess() {
                SwingUtilities.invokeLater(stopTaskSessionResponseHandler::onSuccess);
            }

            @Override
            public void onFailure(String reason) {
                SwingUtilities.invokeLater(() -> stopTaskSessionResponseHandler.onFailure(reason));
            }
        });
        this.taskSessionId = null;
    }
}
