package io.gitee.dqcer.mcdull.gateway.filter;

import io.gitee.dqcer.mcdull.framework.base.constants.FilterOrderConstants;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.util.RandomUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 日志过滤器
 *
 * @author dqcer
 * @since 2022/12/26
 */
@Component
public class LogFilter extends AbstractFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LogFilter.class);

    private static final String START_TIME = "startTime";

    private static final List<String> LOG_HEADER_ALLOWLIST =
            List.of("User-Agent", "Content-Type", "Accept", "X-Forwarded-For");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpRequest.Builder mutate = request.mutate();

        // 优先透传合法的浏览器 traceId，非法或缺失时统一生成
        String incoming = request.getHeaders().getFirst(HttpHeaderConstants.TRACE_ID_HEADER);
        String traceId = (incoming != null && incoming.trim().matches(HttpHeaderConstants.TRACE_ID_PATTERN))
                ? incoming.trim().toLowerCase(Locale.ROOT)
                : RandomUtil.uuid();
        replaceHeader(mutate, HttpHeaderConstants.TRACE_ID_HEADER, traceId);
        MDC.put(HttpHeaderConstants.LOG_TRACE_ID, traceId);

        StringBuilder headerSummary = new StringBuilder();
        for (String name : LOG_HEADER_ALLOWLIST) {
            String value = request.getHeaders().getFirst(name);
            headerSummary.append(name).append(':')
                    .append(value == null || value.isEmpty() ? "-" : value)
                    .append(", ");
        }

        if (log.isInfoEnabled()) {
            log.info("===Headers=== {}", headerSummary);
        }

        exchange.getAttributes().put(START_TIME, System.currentTimeMillis());
        return chain.filter(exchange.mutate().request(mutate.build()).build()).then(Mono.fromRunnable(() -> {
            Long startTime = exchange.getAttribute(START_TIME);
            long executeTime = 0L;
            if (startTime != null) {
                executeTime = (System.currentTimeMillis() - startTime);
            }
            // 打印执行时间
            log.info("耗时: {} ms", executeTime);
            MDC.remove(HttpHeaderConstants.LOG_TRACE_ID);
        }));
    }

    /**
     * 从Flux<DataBuffer>中获取字符串的方法
     *
     * @return 请求体
     */
    private String resolveBodyFromRequest(ServerHttpRequest serverHttpRequest) {
        //获取请求体
        Flux<DataBuffer> body = serverHttpRequest.getBody();

        AtomicReference<String> bodyRef = new AtomicReference<>();
        body.subscribe(buffer -> {
            CharBuffer charBuffer = StandardCharsets.UTF_8.decode(buffer.asByteBuffer());
            DataBufferUtils.release(buffer);
            bodyRef.set(charBuffer.toString());
        });
        //获取request body
        return bodyRef.get();
    }

    @Override
    public int getOrder() {
        return FilterOrderConstants.GATEWAY_TRACE_LOG;
    }
}
