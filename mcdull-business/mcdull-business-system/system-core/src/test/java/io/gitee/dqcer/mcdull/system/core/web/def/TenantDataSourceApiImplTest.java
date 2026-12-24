package io.gitee.dqcer.mcdull.system.core.web.def;

import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.system.api.util.Base32Codec;
import io.gitee.dqcer.mcdull.system.api.vo.RemoteDataSourceKeyVO;
import io.gitee.dqcer.mcdull.system.core.web.service.ITenantAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TenantDataSourceApiImplTest {

    private static final String KEY = "1024abcd1024abcd1024abcd1024abcd";

    @Test
    void getDataSourceKeyReturnsBase32EncodedKeyAndVersion() {
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "configuredKey", KEY);
        ReflectionTestUtils.setField(controller, "keyVersion", "v2");

        InnerResult<RemoteDataSourceKeyVO> result = controller.getDataSourceKey();

        assertEquals(true, result.isOk());
        RemoteDataSourceKeyVO vo = result.unwrap();
        assertEquals("v2", vo.getKeyVersion());
        assertArrayEquals(KEY.getBytes(StandardCharsets.UTF_8), Base32Codec.decode(vo.getKey()));
        assertFalse(vo.getKey().contains(KEY));
    }

    @Test
    void missingKeyIsRejected() {
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "configuredKey", "");

        InnerResult<RemoteDataSourceKeyVO> result = controller.getDataSourceKey();

        assertFalse(result.isOk());
    }

    @Test
    void administratorFlagDoesNotBypassTenantAuthorization() {
        ITenantAuthService tenantAuthService = mock(ITenantAuthService.class);
        when(tenantAuthService.authorizedTenantIds(7)).thenReturn(Set.of(2));
        TenantDataSourceApiImpl controller = new TenantDataSourceApiImpl();
        ReflectionTestUtils.setField(controller, "tenantAuthService", tenantAuthService);

        InnerResult<?> result = controller.getDataSourceRouting("7", 3, true);

        assertFalse(result.isOk());
        assertEquals(TenantCode.TENANT_FORBIDDEN.getCode(), result.getCode());
    }
}
