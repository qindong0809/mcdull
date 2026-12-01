package io.gitee.dqcer.mcdull.system.core.model.enums;


import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 公告可见范围数据类型
 *
 * @author dqcer
 * @since 2024/04/24
 */
public enum NoticeVisibleRangeDataTypeEnum implements IEnum<Integer> {

    /**
     * 员工
     */
    EMPLOYEE(1, "员工"),

    /**
     * 部门
     */
    DEPARTMENT(2, "部门"),
    ;


    NoticeVisibleRangeDataTypeEnum(Integer code, String text) {
        init(code, text);
    }

}
