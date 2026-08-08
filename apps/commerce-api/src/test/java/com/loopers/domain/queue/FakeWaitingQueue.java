package com.loopers.domain.queue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Redis Sorted Set 대체 Fake — score 오름차순 정렬 + 중복 진입 방지.
 */
public class FakeWaitingQueue implements WaitingQueue {

    private final Map<Long, Long> scores = new HashMap<>();

    @Override
    public boolean enter(Long userId, long score) {
        if (scores.containsKey(userId)) return false;
        scores.put(userId, score);
        return true;
    }

    @Override
    public OptionalInt rankOf(Long userId) {
        if (!scores.containsKey(userId)) return OptionalInt.empty();
        List<Long> ordered = orderedUsers();
        return OptionalInt.of(ordered.indexOf(userId));
    }

    @Override
    public long size() {
        return scores.size();
    }

    @Override
    public List<Long> popNext(int count) {
        List<Long> ordered = orderedUsers();
        List<Long> popped = new ArrayList<>();
        int limit = Math.min(count, ordered.size());
        for (int i = 0; i < limit; i++) {
            Long userId = ordered.get(i);
            scores.remove(userId);
            popped.add(userId);
        }
        return popped;
    }

    @Override
    public boolean leave(Long userId) {
        return scores.remove(userId) != null;
    }

    private List<Long> orderedUsers() {
        return scores.entrySet().stream()
            .sorted(Comparator.comparingLong(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .toList();
    }
}
