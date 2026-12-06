package io.gitee.dqcer.mcdull.system.core.model.audit.administrator;

import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.common.audit.AuditDescription;
import lombok.Data;

@Data
public class AdminI18nAudit implements Audit {

    @AuditDescription(label = "范围", sort = 1)
    private String scope;

    @AuditDescription(label = "应用编码", sort = 2)
    private String applicationCode;

    @AuditDescription(label = "键代码", sort = 3)
    private String keyCode;

    @AuditDescription(label = "消息JSON", sort = 4)
    private String messageJson;

    @AuditDescription(label = "语言代码", sort = 4)
    private String languageCode;

    @AuditDescription(label = "语言名称", sort = 5)
    private String languageName;

    @AuditDescription(label = "是否发布", sort = 6)
    private Boolean publish;
}
