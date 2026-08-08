package com.loopers.domain.queue;

import java.util.List;

/**
 * 대기열 포트 — 인프라(Redis Sorted Set) 를 추상화한다.
 * <p>
 * 구현체는 다음을 보장해야 한다:
 * <ul>
 *   <li>{@link #enter} 는 <b>중복 진입 방지</b>: 이미 있는 userId 는 score 를 덮어쓰지 않고 false 반환</li>
 *   <li>{@link #rankOf} 는 <b>0-indexed</b> — 가장 앞이 0</li>
 *   <li>{@link #popNext} 는 score 오름차순 (진입 순서) 로 N 개를 원자적으로 꺼낸다</li>
 * </ul>
 */
public interface WaitingQueue {

    /**
     * 대기열에 진입시킨다.
     * @return 신규 진입이면 true, 이미 있어서 스킵됐으면 false
     */
    boolean enter(Long userId, long score);

    /**
     * 순번 조회. 대기열에 없으면 empty.
     * @return 0-indexed rank
     */
    java.util.OptionalInt rankOf(Long userId);

    long size();

    /**
     * 앞에서 N 개 pop — 스케줄러가 호출.
     */
    List<Long> popNext(int count);

    /**
     * 명시적 이탈 (사용자 취소 등).
     */
    boolean leave(Long userId);
}
