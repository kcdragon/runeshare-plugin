package app.runeshare.api;

import lombok.Value;

import javax.annotation.Nullable;
import java.time.LocalTime;
import java.util.Objects;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/**
 * Sends the character's quests and levels to the Unlock Planner, and remembers how
 * the latest sync went so the panel can show it.
 * <p>
 * Each request is the whole current state and the last one RuneShare receives
 * wins, so only one is ever in flight. A snapshot taken meanwhile waits for it and
 * replaces any older one still waiting, and a newer snapshot replaces a pending
 * retry rather than racing it.
 * <p>
 * Replies arrive on OkHttp threads and retries on the scheduler's, so state is
 * guarded by this object's lock. The listener is called outside it.
 */
public class PlannerProgressSync {
    public interface Sender {
        void send(PlannerProgress progress, Consumer<Reply> onReply);
    }

    public interface Scheduler {
        Future<?> schedule(Runnable task, long delayMs);
    }

    @Value
    public static class Reply {
        ApiResponse response;

        @Nullable
        String plannerUrl;
    }

    public enum State {
        SYNCING,
        SYNCED,
        RETRYING,
        FAILED
    }

    @Value
    public static class Status {
        State state;

        String characterName;

        @Nullable
        String leagueName;

        @Nullable
        LocalTime syncedAt;

        @Nullable
        String failure;

        @Nullable
        String plannerUrl;
    }

    private final Sender sender;

    private final Scheduler scheduler;

    private Runnable listener = () -> {};

    private int generation = 0;

    private boolean requestInFlight = false;

    @Nullable
    private PlannerProgress waitingProgress = null;

    @Nullable
    private Future<?> pendingRetry = null;

    @Nullable
    private Status status = null;

    public PlannerProgressSync(Sender sender, Scheduler scheduler) {
        this.sender = sender;
        this.scheduler = scheduler;
    }

    public synchronized void setListener(final Runnable listener) {
        this.listener = listener;
    }

    /**
     * @return how the latest sync went, or null if nothing has been synced
     */
    @Nullable
    public synchronized Status getStatus() {
        return status;
    }

    public void sync(final PlannerProgress progress) {
        final int syncGeneration;
        final boolean sendNow;
        synchronized (this) {
            cancelPendingRetry();
            status = new Status(State.SYNCING, progress.getCharacterName(), progress.getLeagueName(), null, null, plannerUrlFor(progress));
            sendNow = !requestInFlight;
            if (sendNow) {
                requestInFlight = true;
            } else {
                waitingProgress = progress;
            }
            syncGeneration = generation;
        }
        notifyListener();

        if (sendNow) {
            attempt(syncGeneration, progress, 1);
        }
    }

    /**
     * Drops any waiting snapshot and pending retry, and ignores replies still in flight.
     */
    public synchronized void cancel() {
        cancelPendingRetry();
        waitingProgress = null;
        requestInFlight = false;
        status = null;
        generation++;
    }

    private void attempt(final int syncGeneration, final PlannerProgress progress, final int attemptNumber) {
        sender.send(progress, reply -> onReply(syncGeneration, progress, attemptNumber, reply));
    }

    private void onReply(final int syncGeneration, final PlannerProgress progress, final int attemptNumber, final Reply reply) {
        final PlannerProgress nextProgress;
        synchronized (this) {
            if (syncGeneration != generation) {
                return;
            }

            requestInFlight = false;
            nextProgress = waitingProgress;
            waitingProgress = null;
            if (nextProgress != null) {
                requestInFlight = true;
            } else {
                recordReply(syncGeneration, progress, attemptNumber, reply);
            }
        }
        notifyListener();

        if (nextProgress != null) {
            attempt(syncGeneration, nextProgress, 1);
        }
    }

    private void recordReply(final int syncGeneration, final PlannerProgress progress, final int attemptNumber, final Reply reply) {
        final ApiResponse response = reply.getResponse();
        final String characterName = progress.getCharacterName();
        final String leagueName = progress.getLeagueName();
        final String plannerUrl = reply.getPlannerUrl() != null ? reply.getPlannerUrl() : plannerUrlFor(progress);
        final Long retryDelayMs = response.isSuccessful() ? null : RetryPolicy.PLANNER_PROGRESS.delayBeforeRetryMs(response, attemptNumber);
        if (response.isSuccessful()) {
            status = new Status(State.SYNCED, characterName, leagueName, LocalTime.now(), null, plannerUrl);
        } else if (retryDelayMs != null) {
            status = new Status(State.RETRYING, characterName, leagueName, null, response.describeFailure(), plannerUrl);
            pendingRetry = scheduler.schedule(() -> retry(syncGeneration, progress, attemptNumber + 1), retryDelayMs);
        } else {
            status = new Status(State.FAILED, characterName, leagueName, null, response.describeFailure(), plannerUrl);
        }
    }

    private void retry(final int syncGeneration, final PlannerProgress progress, final int attemptNumber) {
        synchronized (this) {
            if (syncGeneration != generation || requestInFlight) {
                return;
            }
            pendingRetry = null;
            requestInFlight = true;
        }

        attempt(syncGeneration, progress, attemptNumber);
    }

    /**
     * Keeps the planner link while the same planner syncs again, so it doesn't
     * blink out of the panel during every sync.
     */
    @Nullable
    private String plannerUrlFor(final PlannerProgress progress) {
        final boolean samePlanner = status != null
                && status.getCharacterName().equals(progress.getCharacterName())
                && Objects.equals(status.getLeagueName(), progress.getLeagueName());
        return samePlanner ? status.getPlannerUrl() : null;
    }

    private void cancelPendingRetry() {
        if (pendingRetry != null) {
            pendingRetry.cancel(false);
            pendingRetry = null;
        }
    }

    private void notifyListener() {
        final Runnable listenerToNotify;
        synchronized (this) {
            listenerToNotify = listener;
        }
        listenerToNotify.run();
    }
}
