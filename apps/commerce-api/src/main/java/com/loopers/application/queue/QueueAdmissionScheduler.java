package com.loopers.application.queue;

import com.loopers.domain.queue.QueueService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 대기열 앞에서 배치 크기만큼 pop → 입장 토큰 발급.
 * <p>
 * 배치 크기 산정 근거는 {@code docs/week8/throughput-analysis.md} 참고.
 * 단일 인스턴스 가정 — 다중 인스턴스 운영 시 ShedLock 등으로 한 순간 한 스케줄러만 실행하도록 보호 필요.
 */
@ConditionalOnProperty(name = "queue.admission.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
@Component
public class QueueAdmissionScheduler {

    private static final Logger log = LoggerFactory.getLogger(QueueAdmissionScheduler.class);

    private final QueueService queueService;

    @Value("${queue.admission.batch-size:12}")
    private int batchSize;

    @Value("${queue.token.ttl-seconds:300}")
    private long tokenTtlSeconds;

    @Scheduled(fixedDelayString = "${queue.admission.fixed-delay-ms:500}", initialDelay = 5_000)
    public void admitBatch() {
        int issued = queueService.admit(batchSize, Duration.ofSeconds(tokenTtlSeconds));
        if (issued > 0) {
            log.debug("Queue admission: issued {} tokens (batchSize={})", issued, batchSize);
        }
    }
}
