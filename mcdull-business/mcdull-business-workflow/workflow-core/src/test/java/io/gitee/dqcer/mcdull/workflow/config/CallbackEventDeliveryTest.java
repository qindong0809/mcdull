package io.gitee.dqcer.mcdull.workflow.config;

import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.tag.EnvTagContext;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 回调投递契约：tenantId 必须进入 DTO 与 tid 头，且 tenantId 缺失时 fail-closed。
 */
@ExtendWith(MockitoExtension.class)
class CallbackEventDeliveryTest {

    @Mock
    private RestTemplate restTemplate;
    @Mock
    private EnvTagContext envTagContext;
    @Mock
    private ObjectProvider<io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider> credentialProvider;
    @InjectMocks
    private CallbackEventDelivery delivery;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(delivery, "callbackScheme", "http");
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldPropagateTenantIdInDtoAndTidHeader() {
        when(credentialProvider.orderedStream()).thenAnswer(inv -> java.util.stream.Stream.empty());
        when(restTemplate.exchange(any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class),
                any(ParameterizedTypeReference.class)))
                .thenReturn(ResponseEntity.ok(InnerResult.success(true)));

        assertTrue(delivery.deliver("42", "PROCESS_COMPLETED", "ticket_approval", "1001", "{}"));

        ArgumentCaptor<HttpEntity<WorkflowEventDTO>> entityCaptor = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).exchange(any(URI.class), eq(HttpMethod.POST), entityCaptor.capture(),
                any(ParameterizedTypeReference.class));
        HttpEntity<WorkflowEventDTO> entity = entityCaptor.getValue();
        assertEquals("42", entity.getBody().getTenantId());
        assertEquals("42", entity.getHeaders().getFirst(HttpHeaderConstants.TENANT_ID_HEADER));
    }

    @Test
    void shouldRejectWhenTenantIdBlank() {
        assertFalse(delivery.deliver("", "PROCESS_COMPLETED", "ticket_approval", "1001", "{}"));
        verify(restTemplate, never()).exchange(any(), any(), any(), any(ParameterizedTypeReference.class));
    }
}
