package com.loopers.interfaces.api.queue;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 대기열 관문 인터셉터를 주문 API 경로에 붙인다.
 * <p>주문 이외의 API(대기열 자체, 상품/브랜드 조회 등) 는 통과.
 */
@RequiredArgsConstructor
@Configuration
public class QueueWebMvcConfig implements WebMvcConfigurer {

    private final QueueTokenInterceptor queueTokenInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(queueTokenInterceptor)
            .addPathPatterns("/api/v1/orders/**");
    }
}
