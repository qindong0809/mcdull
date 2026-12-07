package io.gitee.dqcer.mcdull.workflow.web.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollStreamUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.system.api.model.dto.UserListDTO;
import io.gitee.dqcer.mcdull.system.api.service.DeptAPi;
import io.gitee.dqcer.mcdull.system.api.service.RoleApi;
import io.gitee.dqcer.mcdull.system.api.service.UserApi;
import io.gitee.dqcer.mcdull.system.api.model.dto.DepartmentInfoDTO;
import io.gitee.dqcer.mcdull.system.api.model.vo.RoleVO;
import io.gitee.dqcer.mcdull.system.api.model.dto.UserDTO;
import io.gitee.dqcer.mcdull.workflow.model.dto.FlowTaskDTO;
import io.gitee.dqcer.mcdull.workflow.model.vo.FlowHisTaskVO;
import io.gitee.dqcer.mcdull.workflow.model.vo.FlowTaskVO;
import io.gitee.dqcer.mcdull.workflow.web.service.IExecuteService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.enums.UserType;
import org.dromara.warm.flow.core.service.UserService;
import org.dromara.warm.flow.core.utils.StreamUtils;
import org.dromara.warm.flow.orm.entity.FlowDefinition;
import org.dromara.warm.flow.orm.entity.FlowInstance;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.entity.FlowUser;
import org.dromara.warm.flow.orm.mapper.FlowDefinitionMapper;
import org.dromara.warm.flow.orm.mapper.FlowInstanceMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowUserMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ExecuteServiceImpl implements IExecuteService {

    @Resource
    private FlowTaskMapper flowTaskMapper;
    @Resource
    private FlowUserMapper flowUserMapper;
    @Resource
    private FlowInstanceMapper flowInstanceMapper;
    @Resource
    private FlowDefinitionMapper flowDefinitionMapper;
    @Resource
    private UserService flowUserService;
    @Resource
    private UserApi userApi;
    @Resource
    private RoleApi roleApi;
    @Resource
    private DeptAPi deptApi;

    @Override
    public PagedVO<FlowTaskVO> toDoPage(FlowTaskDTO dto) {
        List<String> permissions = permissionList();
        Page<FlowTask> page = flowTaskMapper.selectPage(
                new Page<>(dto.getPageNum(), dto.getPageSize()), taskQuery(dto, permissions));
        List<FlowTaskVO> records = page.getRecords().stream()
                .map(task -> BeanUtil.copyProperties(task, FlowTaskVO.class))
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(records)) {
            Map<Long, FlowInstance> instances = instancesOf(records.stream()
                    .map(FlowTask::getInstanceId).collect(Collectors.toList()));
            Map<Long, FlowDefinition> definitions = definitionsOf(records.stream()
                    .map(FlowTask::getDefinitionId).collect(Collectors.toList()));
            for (FlowTaskVO vo : records) {
                FlowInstance instance = instances.get(vo.getInstanceId());
                FlowDefinition definition = definitions.get(vo.getDefinitionId());
                vo.setBusinessId(instance == null ? null : instance.getBusinessId());
                vo.setActivityStatus(instance == null ? null : instance.getActivityStatus());
                vo.setFlowName(definition == null ? null : definition.getFlowName());
            }
            fillApprovers(records);
        }
        return PageUtil.toPage(records, page);
    }

    @Override
    public PagedVO<FlowHisTaskVO> copyPage(FlowTaskDTO dto) {
        LambdaQueryWrapper<FlowInstance> query = Wrappers.lambdaQuery(FlowInstance.class);
        query.like(StrUtil.isNotBlank(dto.getFlowName()), FlowInstance::getNodeName, dto.getFlowName());
        query.like(StrUtil.isNotBlank(dto.getNodeName()), FlowInstance::getNodeName, dto.getNodeName());
        query.eq(dto.getNodeType() != null, FlowInstance::getNodeType, dto.getNodeType());
        query.orderByDesc(FlowInstance::getCreateTime);

        Page<FlowInstance> page = flowInstanceMapper.selectPage(
                new Page<>(dto.getPageNum(), dto.getPageSize()), query);
        List<FlowInstance> instances = page.getRecords();
        List<FlowHisTaskVO> records = new ArrayList<>();
        if (CollUtil.isNotEmpty(instances)) {
            Map<Long, String> copiedBy = copiedBy(instances.stream()
                    .map(FlowInstance::getId).collect(Collectors.toList()));
            Map<Long, FlowDefinition> definitions = definitionsOf(instances.stream()
                    .map(FlowInstance::getDefinitionId).collect(Collectors.toList()));
            for (FlowInstance instance : instances) {
                if (!copiedBy.containsKey(instance.getId())) {
                    continue;
                }
                FlowHisTaskVO vo = new FlowHisTaskVO();
                vo.setId(instance.getId());
                vo.setApproverUserId(Convert.toInt(instance.getCreateBy(), 0));
                vo.setFlowStatus(instance.getFlowStatus());
                vo.setBusinessId(instance.getBusinessId());
                vo.setCreateTime(instance.getCreateTime());
                vo.setNodeName(instance.getNodeName());
                FlowDefinition definition = definitions.get(instance.getDefinitionId());
                vo.setFlowName(definition == null ? null : definition.getFlowName());
                records.add(vo);
            }
        }
        Page<FlowHisTaskVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return PageUtil.toPage(result);
    }

    private LambdaQueryWrapper<FlowTask> taskQuery(FlowTaskDTO dto, List<String> permissions) {
        List<Long> taskIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(permissions)) {
            LambdaQueryWrapper<FlowUser> userQuery = Wrappers.lambdaQuery(FlowUser.class);
            userQuery.eq(FlowUser::getType, UserType.APPROVAL.getKey())
                    .in(FlowUser::getProcessedBy, permissions);
            taskIds = flowUserMapper.selectList(userQuery).stream()
                    .map(FlowUser::getAssociated).distinct().collect(Collectors.toList());
        }
        LambdaQueryWrapper<FlowTask> query = Wrappers.lambdaQuery(FlowTask.class);
        query.eq(FlowTask::getNodeType, 1);
        query.in(CollUtil.isNotEmpty(taskIds), FlowTask::getId, taskIds);
        query.eq(StrUtil.isNotBlank(dto.getNodeCode()), FlowTask::getNodeCode, dto.getNodeCode());
        query.like(StrUtil.isNotBlank(dto.getNodeName()), FlowTask::getNodeName, dto.getNodeName());
        query.eq(dto.getInstanceId() != null, FlowTask::getInstanceId, dto.getInstanceId());
        query.orderByDesc(FlowTask::getCreateTime);
        return query;
    }

    private Map<Long, FlowInstance> instancesOf(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return MapUtil.empty();
        }
        return flowInstanceMapper.selectByIds(ids).stream()
                .collect(Collectors.toMap(FlowInstance::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, FlowDefinition> definitionsOf(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return MapUtil.empty();
        }
        return flowDefinitionMapper.selectByIds(ids).stream()
                .collect(Collectors.toMap(FlowDefinition::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, String> copiedBy(List<Long> instanceIds) {
        if (CollUtil.isEmpty(instanceIds)) {
            return MapUtil.empty();
        }
        LambdaQueryWrapper<FlowUser> query = Wrappers.lambdaQuery(FlowUser.class);
        query.eq(FlowUser::getType, "4").in(FlowUser::getAssociated, instanceIds);
        return flowUserMapper.selectList(query).stream()
                .collect(Collectors.toMap(FlowUser::getAssociated, FlowUser::getProcessedBy, (a, b) -> a));
    }

    private void fillApprovers(List<FlowTaskVO> records) {
        List<Long> taskIds = CollStreamUtil.toList(records, FlowTask::getId);
        List<User> users = flowUserService.getByAssociateds(taskIds);
        Map<Long, List<User>> byTask = CollStreamUtil.groupByKey(users, User::getAssociated);
        for (FlowTaskVO vo : records) {
            List<User> taskUsers = byTask.get(vo.getId());
            if (CollUtil.isEmpty(taskUsers)) {
                continue;
            }
            for (User user : taskUsers) {
                String type = user.getType();
                String name = getName(user.getProcessedBy());
                if (StrUtil.isBlank(name)) {
                    continue;
                }
                if (UserType.APPROVAL.getKey().equals(type)) {
                    vo.setApprover(StrUtil.blankToDefault(vo.getApprover(), "") + name + ";");
                } else if (UserType.TRANSFER.getKey().equals(type)) {
                    vo.setTransferredBy(StrUtil.blankToDefault(vo.getTransferredBy(), "") + name + ";");
                } else if (UserType.DEPUTE.getKey().equals(type)) {
                    vo.setDelegate(StrUtil.blankToDefault(vo.getDelegate(), "") + name + ";");
                }
            }
        }
    }

    private List<String> permissionList() {
        String userId = UserContextHolder.userIdStr();
        Map<Integer, List<RoleVO>> roleMap = roleApi.getRoleMap(ListUtil.of(Convert.toInt(userId)));
        List<String> permissionList = new ArrayList<>();
        if (MapUtil.isNotEmpty(roleMap)) {
            List<RoleVO> roleList = roleMap.get(Convert.toInt(userId));
            if (CollUtil.isNotEmpty(roleList)) {
                permissionList = CollStreamUtil.toList(roleList, r -> "role:" + r.getRoleId());
            }
        }
        permissionList.add(userId);
        UserDTO vo = userApi.get(Convert.toInt(userId));
        if (Objects.nonNull(vo)) {
            permissionList.add("dept:" + vo.getDepartmentId());
        }
        LogHelp.info(log, "当前用户权限[{}]", permissionList);
        return permissionList;
    }

    public String getName(String id) {
        UserListDTO userDTO = new UserListDTO();
        List<UserDTO> userList = userApi.listByPage(userDTO).getList();
        Map<Integer, String> userMap = StreamUtils.toMap(userList,
                UserDTO::getEmployeeId, UserDTO::getActualName);
        Map<Integer, String> deptMap = StreamUtils.toMap(deptApi.getAll(),
                DepartmentInfoDTO::getDepartmentId, DepartmentInfoDTO::getName);
        Map<Integer, String> roleMap = StreamUtils.toMap(roleApi.all(),
                RoleVO::getRoleId, RoleVO::getRoleName);
        if (StrUtil.isBlank(id)) {
            return "";
        }
        if (id.contains("user:")) {
            return StrUtil.blankToDefault(userMap.get(Integer.valueOf(id.replace("user:", ""))), "");
        }
        if (id.contains("dept:")) {
            return StrUtil.blankToDefault(deptMap.get(Integer.valueOf(id.replace("dept:", ""))), "");
        }
        if (id.contains("role")) {
            return StrUtil.blankToDefault(roleMap.get(Integer.valueOf(id.replace("role:", ""))), "");
        }
        try {
            return StrUtil.blankToDefault(userMap.get(Integer.parseInt(id)), "");
        } catch (NumberFormatException e) {
            return id;
        }
    }
}
