package com.nordfjell.nordchat.moderation;

import java.text.Normalizer;
import java.util.*;

/** Main-thread policy state, bounded retained history; no Bukkit or disk I/O. */
final class FilterEngine {
    static final int MAX_BODY = 2048;
    static final int MAX_NORMALIZED = 8192;
    static final int MAX_HISTORIES = 4096;
    static final int MAX_DISTINCT = 64;

    record Result(boolean allowed, String message) {
        static Result allow() {
            return new Result(true, "");
        }

        static Result block(String reason) {
            return new Result(false, reason);
        }
    }

    private static final class History {
        final LinkedHashMap<String, ArrayDeque<Long>> recent = new LinkedHashMap<>();
        long lastSeen;
    }

    private final PunishmentStore store;
    private FilterSettings settings;
    private final Map<UUID, History> histories = new HashMap<>();

    FilterEngine(PunishmentStore store, FilterSettings settings) {
        this.store = store;
        this.settings = settings;
    }

    synchronized void settings(FilterSettings next) {
        settings = next;
        histories.clear();
    }

    synchronized void prune(long now) {
        long window = settings.spamWindowNanos();
        histories.values().removeIf(history -> now - history.lastSeen > window);
    }

    synchronized Result inspect(
            UUID id, boolean bypass, String message, long wall, long monotonic) {
        if (!store.available())
            return Result.block("Moderation storage is unavailable; please try again later.");
        if (bypass) return Result.allow();
        if (invalid(message)) return Result.block("Invalid or oversized message.");
        long until = store.get(id).muteUntil();
        if (until > wall)
            return Result.block(
                    settings.mutedMessage().replace("{time}", formatDuration(until - wall)));
        if (settings.enforceLatin() && hasNonLatinLetter(message))
            return Result.block(settings.languageMessage());
        String normalized = normalize(message);
        if (normalized.length() > MAX_NORMALIZED)
            return Result.block("Normalized message size limit.");
        if (settings.matcher().matches(normalized)) return violation(id, "Blocked word.", wall);
        if (settings.spamEnabled()) return checkSpam(id, message, normalized, wall, monotonic);
        return Result.allow();
    }

    private static boolean invalid(String message) {
        return message == null
                || message.isBlank()
                || message.length() > MAX_BODY
                || message.codePoints()
                        .anyMatch(cp -> Character.isISOControl(cp) || cp == 0x2028 || cp == 0x2029);
    }

    private static boolean hasNonLatinLetter(String message) {
        return message.codePoints()
                .anyMatch(
                        cp ->
                                Character.isLetter(cp)
                                        && Character.UnicodeScript.of(cp)
                                                != Character.UnicodeScript.LATIN);
    }

    private Result checkSpam(
            UUID id, String message, String normalized, long wall, long monotonic) {
        History history = histories.get(id);
        if (history == null) {
            // The periodic sweep handles expiry. Only scan here when a new entry needs space.
            if (histories.size() >= MAX_HISTORIES) prune(monotonic);
            if (histories.size() >= MAX_HISTORIES)
                return Result.block("Moderation history capacity exceeded; please retry later.");
            history = new History();
            histories.put(id, history);
        }
        history.lastSeen = monotonic;
        String key = normalized.isBlank() ? message.strip() : normalized;
        expireMessages(history, monotonic, settings.spamWindowNanos());
        ArrayDeque<Long> timestamps = history.recent.get(key);
        if (timestamps == null) {
            // Do not evict live keys: rotating many unique messages must not erase repeats.
            if (history.recent.size() >= MAX_DISTINCT)
                return Result.block(
                        "Moderation message history capacity exceeded; please retry later.");
            timestamps = new ArrayDeque<>();
            history.recent.put(key, timestamps);
        }
        if (timestamps.size() >= settings.identicalLimit()) {
            histories.remove(id);
            return violation(id, "Repeated message.", wall);
        }
        timestamps.addLast(monotonic);
        return Result.allow();
    }

    private static void expireMessages(History history, long monotonic, long window) {
        Iterator<Map.Entry<String, ArrayDeque<Long>>> entries =
                history.recent.entrySet().iterator();
        while (entries.hasNext()) {
            var timestamps = entries.next().getValue();
            while (!timestamps.isEmpty() && monotonic - timestamps.peekFirst() > window)
                timestamps.removeFirst();
            if (timestamps.isEmpty()) entries.remove();
        }
    }

    private Result violation(UUID id, String reason, long now) {
        var previous = store.get(id);
        int level = previous.level();
        if (previous.lastViolation() == 0
                || now - previous.lastViolation() > settings.resetMillis()) level = 0;
        long duration =
                settings.muteDurations().get(Math.min(level, settings.muteDurations().size() - 1));
        long until = now > Long.MAX_VALUE - duration ? Long.MAX_VALUE : now + duration;
        if (!store.put(
                id,
                new PunishmentStore.PlayerState(
                        (int) Math.min((long) level + 1, settings.muteDurations().size()),
                        until,
                        now)))
            return Result.block("Moderation persistence capacity exceeded; please try later.");
        return Result.block(
                settings.violationMessage()
                        .replace("{reason}", reason)
                        .replace("{time}", formatDuration(duration)));
    }

    static String normalize(String value) {
        String decomposed =
                Normalizer.normalize(value, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(decomposed.length());
        int i = 0;
        while (i < decomposed.length()) {
            int cp = decomposed.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) result.appendCodePoint(cp);
            i += Character.charCount(cp);
        }
        return result.toString();
    }

    static String formatDuration(long millis) {
        long seconds = millis / 1000 + (millis % 1000 == 0 ? 0 : 1);
        seconds = Math.max(1, seconds);
        if (seconds < 60) return seconds + "s";
        long minutes = seconds / 60 + (seconds % 60 == 0 ? 0 : 1);
        return minutes < 60 ? minutes + "m" : (minutes / 60 + (minutes % 60 == 0 ? 0 : 1)) + "h";
    }
}
