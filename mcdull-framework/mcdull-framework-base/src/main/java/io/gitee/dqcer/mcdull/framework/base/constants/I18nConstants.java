package io.gitee.dqcer.mcdull.framework.base.constants;

/**
 * i18n常量
 *
 * @author dqcer
 * @since 2022/07/26
 */
@SuppressWarnings("unused")
public class I18nConstants {


    /**
     * 禁止实例化
     */
    private I18nConstants(){
        throw new AssertionError();
    }


    public static final String DATA_NEED_REFRESH = "framework.data.need.refresh";
    public static final String DATA_NOT_EXIST = "framework.data.not.exist";
    public static final String DATA_EXISTS = "framework.data.exists";
    public static final String DATA_ASSOCIATED_NEED_DISASSOCIATE = "framework.data.associated.need.disassociate";
    public static final String NAME_DUPLICATED = "framework.name.duplicated";

    public static final String PERMISSION_DENIED = "framework.permission.denied";

    public static final String SYSTEM_ERROR = "framework.error";

    public static final String SYSTEM_BUSY = "framework.busy";
    public static final String SYSTEM_REQUEST_TOO_FREQUENT = "framework.request.too.frequent";

    public static final String DB_OPERATION_FAILED = "framework.db.operation.failed";
    public static final String MISSING_PARAMETER = "framework.missing.parameter";


}
