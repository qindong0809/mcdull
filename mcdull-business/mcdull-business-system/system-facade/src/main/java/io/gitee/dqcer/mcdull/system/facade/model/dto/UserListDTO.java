package io.gitee.dqcer.mcdull.system.facade.model.dto;

import io.gitee.dqcer.mcdull.framework.base.dto.PagedDTO;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 用户 接收客户端参数（共享给业务模块）
 */
@Setter
@Getter
@ToString
public class UserListDTO extends PagedDTO {

    private static final long serialVersionUID = 1L;

    @Length(max = 20, message = "搜索词最多20字符")
    private String keyword;

    private Integer departmentId;

    private Boolean disabledFlag;

    @Size(max = 99, message = "最多查询99个员工")
    private List<Integer> employeeIdList;

    private Boolean deletedFlag;

}
