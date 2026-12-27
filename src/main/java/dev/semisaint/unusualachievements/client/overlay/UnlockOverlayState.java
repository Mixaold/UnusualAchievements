package dev.semisaint.unusualachievements.client.overlay;

import java.util.ArrayDeque;
import java.util.Deque;

public final class UnlockOverlayState {
	private static final class PendingUnlock {
		final boolean showOpenCardHint;
		PendingUnlock(boolean showOpenCardHint) {
			this.showOpenCardHint = showOpenCardHint;
		}
	}

	private static final int HINT_FRAMES_FOR_DELIVERY = 20;

	private static final Object LOCK = new Object();
	private static final Deque<PendingUnlock> QUEUE = new ArrayDeque<>();

	private static long activeStartMs = -1L;
	private static boolean activeShowOpenCardHint = false;
	private static boolean hintClaimed = false;
	private static int activeHintFramesDrawn = 0;

	private UnlockOverlayState() {
	}

	public static void markUnseenUnlock(boolean hintAllowed) {
		synchronized (LOCK) {
			boolean carriesHint = hintAllowed && !hintClaimed;
			if (carriesHint) {
				hintClaimed = true;
			}
			QUEUE.addLast(new PendingUnlock(carriesHint));
			if (activeStartMs < 0) {
				activateNext();
			}
		}
	}

	public static void noteHintFrameDrawn() {
		synchronized (LOCK) {
			activeHintFramesDrawn++;
		}
	}

	public static boolean hintWasDelivered() {
		synchronized (LOCK) {
			return activeHintFramesDrawn >= HINT_FRAMES_FOR_DELIVERY;
		}
	}

	public static long elapsedMs() {
		synchronized (LOCK) {
			return activeStartMs < 0 ? -1 : System.currentTimeMillis() - activeStartMs;
		}
	}

	public static boolean showOpenCardHint() {
		synchronized (LOCK) {
			return activeShowOpenCardHint;
		}
	}

	public static void advance() {
		synchronized (LOCK) {
			if (activeShowOpenCardHint && activeHintFramesDrawn < HINT_FRAMES_FOR_DELIVERY) {
				hintClaimed = false;
			}
			activateNext();
		}
	}

	public static void clear() {
		synchronized (LOCK) {
			QUEUE.clear();
			activeStartMs = -1L;
			activeShowOpenCardHint = false;
			activeHintFramesDrawn = 0;
			hintClaimed = false;
		}
	}

	private static void activateNext() {
		PendingUnlock next = QUEUE.pollFirst();
		activeHintFramesDrawn = 0;
		if (next == null) {
			activeStartMs = -1L;
			activeShowOpenCardHint = false;
			return;
		}
		activeStartMs = System.currentTimeMillis();
		activeShowOpenCardHint = next.showOpenCardHint;
	}
}
