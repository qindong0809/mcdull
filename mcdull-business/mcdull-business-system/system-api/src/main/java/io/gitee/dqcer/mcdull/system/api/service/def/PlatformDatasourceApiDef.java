package io.gitee.dqcer.mcdull.system.api.service.def;

import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.wrapper.InnerResult;
import io.gitee.dqcer.mcdull.system.api.vo.RemotePlatformDataSourceInfoVO;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 平台级数据源契约定义。
 *
 * <p>system 是连接信息的唯一事实源；业务服务通过本接口获取统一调度库描述符。</p>
 *
 * @author dqcer
 */
public interface PlatformDatasourceApiDef {

    @PostMapping(GlobalConstant.INNER_API + GlobalConstant.SYSTEM + "/platform-datasource")
    InnerResult<RemotePlatformDataSourceInfoVO> getPlatformDatasource();
}
