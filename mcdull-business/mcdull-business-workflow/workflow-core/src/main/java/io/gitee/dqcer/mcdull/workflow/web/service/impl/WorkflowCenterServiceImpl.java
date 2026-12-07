package io.gitee.dqcer.mcdull.workflow.web.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.workflow.api.enums.TaskActionEnum;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.HandleTaskDTO;
import io.gitee.dqcer.mcdull.workflow.core.application.WorkflowApplicationService;
import io.gitee.dqcer.mcdull.workflow.web.service.IWorkflowCenterService;
import jakarta.annotation.Resource;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Node;
import org.dromara.warm.flow.core.entity.Skip;
import org.dromara.warm.flow.core.enums.UserType;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.TaskService;
import org.dromara.warm.flow.orm.entity.FlowDefinition;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowInstance;
import org.dromara.warm.flow.orm.entity.FlowNode;
import org.dromara.warm.flow.orm.entity.FlowSkip;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.entity.FlowUser;
import org.dromara.warm.flow.orm.mapper.FlowDefinitionMapper;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowInstanceMapper;
import org.dromara.warm.flow.orm.mapper.FlowNodeMapper;
import org.dromara.warm.flow.orm.mapper.FlowSkipMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 流程中心读模型与写命令适配。
 * <p>
 * 所有数据访问均通过 warm-flow 内置 Mapper/Service，不保留项目自研 SQL。
 */
@Service
public class WorkflowCenterServiceImpl implements IWorkflowCenterService {

    private static final String COPY_USER_TYPE = "4";

    @Resource
    private FlowDefinitionMapper definitionMapper;
    @Resource
    private FlowNodeMapper nodeMapper;
    @Resource
    private FlowSkipMapper skipMapper;
    @Resource
    private FlowInstanceMapper instanceMapper;
    @Resource
    private FlowTaskMapper taskMapper;
    @Resource
    private FlowUserMapper userMapper;
    @Resource
    private FlowHisTaskMapper hisTaskMapper;
    @Resource
    private DefService defService;
    @Resource
    private TaskService taskService;
    @Resource
    private WorkflowApplicationService workflowApplicationService;

    @Override
    public Map<String, Object> overview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("runningInstances", instanceMapper.selectCount(instanceQuery(null, null)));
        LambdaQueryWrapper<FlowInstance> completed = instanceQuery(null, null);
        completed.in(FlowInstance::getFlowStatus, "2", "8")
                .ge(FlowInstance::getUpdateTime, DateUtil.beginOfDay(DateUtil.offsetDay(new Date(), -7)));
        result.put("done7d", instanceMapper.selectCount(completed));
        List<FlowDefinition> definitions = definitionMapper.selectList(Wrappers.lambdaQuery(FlowDefinition.class)
                .select(FlowDefinition::getId, FlowDefinition::getIsPublish));
        result.put("definitions", definitions.size());
        result.put("published", definitions.stream()
                .filter(def -> Convert.toInt(def.getIsPublish(), 0) == 1).count());
        Date urgentBefore = DateUtil.offsetHour(new Date(), -8);
        List<FlowTask> todos = taskMapper.selectList(Wrappers.lambdaQuery(FlowTask.class)
                .select(FlowTask::getId, FlowTask::getCreateTime)
                .eq(FlowTask::getNodeType, 1));
        result.put("myTodos", todos.size());
        result.put("urgentTodos", todos.stream()
                .filter(task -> task.getCreateTime() != null && task.getCreateTime().before(urgentBefore))
                .count());
        result.put("trend", trend());
        return result;
    }

    private List<Map<String, Object>> trend() {
        LambdaQueryWrapper<FlowInstance> query = Wrappers.lambdaQuery(FlowInstance.class);
        query.select(FlowInstance::getCreateTime, FlowInstance::getFlowStatus)
                .ge(FlowInstance::getCreateTime, DateUtil.beginOfDay(DateUtil.offsetDay(new Date(), -6)));
        Map<String, long[]> byDay = new LinkedHashMap<>();
        for (FlowInstance instance : instanceMapper.selectList(query)) {
            String day = DateUtil.format(instance.getCreateTime(), "MM-dd");
            long[] counter = byDay.computeIfAbsent(day, key -> new long[2]);
            counter[0]++;
            if (StrUtil.equalsAny(instance.getFlowStatus(), "2", "8")) {
                counter[1]++;
            }
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        byDay.forEach((day, counter) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("d", day);
            row.put("a", counter[0]);
            row.put("b", counter[1]);
            trend.add(row);
        });
        return trend;
    }

    @Override
    public PagedVO<Map<String, Object>> definitionList(Map<String, Object> param) {
        String keyword = str(param.get("keyword"));
        String cat = str(param.get("cat"));
        String status = str(param.get("status"));
        LambdaQueryWrapper<FlowDefinition> query = Wrappers.lambdaQuery(FlowDefinition.class);
        if (StrUtil.isNotBlank(keyword)) {
            query.and(w -> w.like(FlowDefinition::getFlowName, keyword)
                    .or().like(FlowDefinition::getFlowCode, keyword));
        }
        query.eq(StrUtil.isNotBlank(cat), FlowDefinition::getCategory, cat);
        if ("published".equals(status)) {
            query.eq(FlowDefinition::getIsPublish, 1);
        } else if ("draft".equals(status)) {
            query.eq(FlowDefinition::getIsPublish, 0);
        }
        query.orderByDesc(FlowDefinition::getUpdateTime);

        Page<FlowDefinition> page = definitionMapper.selectPage(page(param), query);
        DefinitionCounts counts = countDefinitions(page.getRecords().stream()
                .map(FlowDefinition::getId).collect(Collectors.toList()));
        List<Map<String, Object>> records = page.getRecords().stream()
                .map(def -> definitionMap(def, counts))
                .collect(Collectors.toList());
        return PageUtil.toPage(records, page);
    }

    @Override
    public Map<String, Object> definitionDetail(String id) {
        FlowDefinition definition = definitionMapper.selectById(parseId(id, "def_"));
        return definition == null ? Collections.emptyMap() : definitionWithGraph(definition);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveGraph(Map<String, Object> param) {
        Long defId = parseId(Convert.toStr(param.get("definitionId")), "def_");
        boolean create = defId == null || defId == 0L;
        if (create) {
            defId = IdUtil.getSnowflakeNextId();
        }

        FlowDefinition definition = new FlowDefinition();
        definition.setId(defId);
        definition.setFlowCode(StrUtil.blankToDefault(str(param.get("flowCode")), "NEW_FLOW"));
        definition.setFlowName(StrUtil.blankToDefault(str(param.get("flowName")), "新建流程"));
        definition.setCategory(StrUtil.blankToDefault(str(param.get("category")), "通用"));
        definition.setVersion(StrUtil.blankToDefault(str(param.get("version")), "v1.0"));
        definition.setIsPublish(Boolean.TRUE.equals(param.get("publish")) ? 1 : 0);
        definition.setFormCustom("N");
        definition.setFormPath(str(param.get("form")));
        definition.setExt(str(param.get("desc")));
        definition.setActivityStatus(1);
        definition.setDelFlag("0");

        List<Node> nodes = new ArrayList<>();
        for (Map<String, Object> item : castList(param.get("nodes"))) {
            String nodeCode = str(item.get("id"));
            if (StrUtil.isBlank(nodeCode)) {
                continue;
            }
            String policy = str(item.get("policy"));
            String ext = "right:" + StrUtil.blankToDefault(str(item.get("right")), "可编辑")
                    + ";timeout:" + Convert.toInt(item.get("timeout"), 8);
            if (StrUtil.isNotBlank(policy)) {
                ext += ";policy:" + policy;
            }
            FlowNode node = new FlowNode();
            node.setId(IdUtil.getSnowflakeNextId());
            node.setDefinitionId(defId);
            node.setNodeType(nodeType(str(item.get("type"))));
            node.setNodeCode(nodeCode);
            node.setNodeName(StrUtil.blankToDefault(str(item.get("name")), nodeCode));
            node.setCoordinate(Convert.toInt(item.get("x"), 290) + "," + Convert.toInt(item.get("y"), 40));
            node.setPermissionFlag(str(item.get("assignee")));
            node.setFormPath(str(item.get("form")));
            node.setExt(ext);
            node.setVersion(definition.getVersion());
            node.setDelFlag("0");
            nodes.add(node);
        }

        List<Skip> skips = new ArrayList<>();
        for (Map<String, Object> item : castList(param.get("edges"))) {
            FlowSkip skip = new FlowSkip();
            skip.setId(IdUtil.getSnowflakeNextId());
            skip.setDefinitionId(defId);
            skip.setNowNodeCode(str(item.get("from")));
            skip.setNextNodeCode(str(item.get("to")));
            skip.setSkipName(str(item.get("label")));
            skip.setSkipType("PASS");
            skip.setSkipCondition(str(item.get("cond")));
            skip.setDelFlag("0");
            skips.add(skip);
        }

        if (create) {
            defService.insertFlow(definition, nodes, skips);
        } else {
            defService.updateById(definition);
            LambdaQueryWrapper<FlowNode> nodeDelete = Wrappers.lambdaQuery(FlowNode.class);
            nodeDelete.eq(FlowNode::getDefinitionId, defId);
            nodeMapper.delete(nodeDelete);
            LambdaQueryWrapper<FlowSkip> skipDelete = Wrappers.lambdaQuery(FlowSkip.class);
            skipDelete.eq(FlowSkip::getDefinitionId, defId);
            skipMapper.delete(skipDelete);
            nodes.forEach(node -> nodeMapper.insert((FlowNode) node));
            skips.forEach(skip -> skipMapper.insert((FlowSkip) skip));
        }
        return true;
    }

    @Override
    public PagedVO<Map<String, Object>> instanceList(Map<String, Object> param) {
        Page<FlowInstance> page = instanceMapper.selectPage(page(param), instanceQuery(param, null));
        Map<Long, FlowDefinition> definitions = definitionsOf(page.getRecords().stream()
                .map(FlowInstance::getDefinitionId).collect(Collectors.toList()));
        List<Map<String, Object>> records = page.getRecords().stream()
                .map(instance -> instanceMap(instance, definitions))
                .collect(Collectors.toList());
        return PageUtil.toPage(records, page);
    }

    @Override
    public Map<String, Object> instanceDetail(String id) {
        FlowInstance instance = instanceMapper.selectById(parseId(id, "FI-"));
        if (instance == null) {
            return Collections.emptyMap();
        }
        Map<Long, FlowDefinition> definitions = definitionsOf(Collections.singletonList(instance.getDefinitionId()));
        Map<String, Object> result = instanceMap(instance, definitions);
        result.put("variable", instance.getVariable());
        result.put("passed", passedNodes(result));
        FlowDefinition definition = definitions.get(instance.getDefinitionId());
        result.put("def", definition == null ? Collections.emptyMap() : definitionWithGraph(definition));
        return result;
    }

    @Override
    public Boolean terminate(String id) {
        Long instanceId = parseId(id, "FI-");
        if (instanceId == 0L) {
            return false;
        }
        taskService.terminationByInsId(instanceId, FlowParams.build()
                .handler(UserContextHolder.userIdStr())
                .flowStatus("4")
                .ignore(true));
        return true;
    }

    @Override
    public Boolean urge(String id) {
        Long instanceId = parseId(id, "FI-");
        LambdaQueryWrapper<FlowTask> query = Wrappers.lambdaQuery(FlowTask.class);
        query.eq(FlowTask::getInstanceId, instanceId)
                .eq(FlowTask::getNodeType, 1)
                .eq(FlowTask::getFlowStatus, "1");
        FlowTask task = taskMapper.selectOne(query);
        if (task == null) {
            return false;
        }
        HandleTaskDTO dto = new HandleTaskDTO();
        dto.setTaskId(task.getId());
        dto.setAction(TaskActionEnum.URGE.getCode());
        dto.setOperatorId(UserContextHolder.userIdStr());
        dto.setOperatorName(UserContextHolder.userIdStr());
        workflowApplicationService.handleTask(dto);
        return true;
    }

    @Override
    public PagedVO<Map<String, Object>> taskList(Map<String, Object> param) {
        String userId = StrUtil.blankToDefault(str(param.get("userId")), UserContextHolder.userIdStr());
        String keyword = str(param.get("keyword"));
        LambdaQueryWrapper<FlowUser> userQuery = Wrappers.lambdaQuery(FlowUser.class);
        userQuery.eq(FlowUser::getType, UserType.APPROVAL.getKey())
                .eq(FlowUser::getProcessedBy, userId);
        List<Long> taskIds = userMapper.selectList(userQuery).stream()
                .map(FlowUser::getAssociated).distinct().collect(Collectors.toList());

        LambdaQueryWrapper<FlowTask> query = taskBaseQuery();
        query.in(!taskIds.isEmpty(), FlowTask::getId, taskIds);
        if (StrUtil.isNotBlank(keyword)) {
            LambdaQueryWrapper<FlowInstance> instanceQuery = Wrappers.lambdaQuery(FlowInstance.class);
            instanceQuery.select(FlowInstance::getId)
                    .and(w -> w.like(FlowInstance::getBusinessId, keyword)
                            .or().like(FlowInstance::getNodeName, keyword));
            List<Long> instanceIds = instanceMapper.selectList(instanceQuery).stream()
                    .map(FlowInstance::getId).collect(Collectors.toList());
            query.in(instanceIds.isEmpty(), FlowTask::getInstanceId, Collections.singletonList(0L));
            query.in(!instanceIds.isEmpty(), FlowTask::getInstanceId, instanceIds);
        }
        query.orderByDesc(FlowTask::getCreateTime);

        Page<FlowTask> page = taskMapper.selectPage(page(param), query);
        Map<Long, FlowInstance> instances = instancesOf(page.getRecords().stream()
                .map(FlowTask::getInstanceId).collect(Collectors.toList()));
        Map<Long, FlowDefinition> definitions = definitionsOf(page.getRecords().stream()
                .map(FlowTask::getDefinitionId).collect(Collectors.toList()));
        List<Map<String, Object>> records = page.getRecords().stream()
                .map(task -> taskMap(task, instances.get(task.getInstanceId()), definitions.get(task.getDefinitionId())))
                .collect(Collectors.toList());
        for (Map<String, Object> task : records) {
            task.put("pct", timePercent());
            task.put("level", Convert.toInt(task.get("pct"), 0) >= 70 ? "紧急" : "普通");
            task.put("limit", Convert.toInt(task.get("pct"), 0) >= 100 ? "已超时" : "剩余 8 小时");
            task.put("form", parseForm(str(task.get("variable"))));
        }
        return PageUtil.toPage(records, page);
    }

    @Override
    public List<Map<String, Object>> copied() {
        LambdaQueryWrapper<FlowUser> query = Wrappers.lambdaQuery(FlowUser.class);
        query.eq(FlowUser::getType, COPY_USER_TYPE);
        List<Long> instanceIds = userMapper.selectList(query).stream()
                .map(FlowUser::getAssociated).distinct().collect(Collectors.toList());
        if (instanceIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, FlowInstance> instances = instancesOf(instanceIds);
        Map<Long, FlowDefinition> definitions = definitionsOf(instances.values().stream()
                .map(FlowInstance::getDefinitionId).collect(Collectors.toList()));
        List<Map<String, Object>> result = new ArrayList<>();
        instances.values().stream()
                .sorted((a, b) -> compareDesc(b.getUpdateTime(), a.getUpdateTime()))
                .forEach(instance -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", "CC-" + instance.getId());
                    row.put("title", StrUtil.blankToDefault(instance.getBusinessId(), instance.getNodeName()));
                    row.put("from", instance.getCreateBy());
                    row.put("node", instance.getNodeName());
                    row.put("time", fmt(instance.getUpdateTime()));
                    row.put("instId", "FI-" + instance.getId());
                    row.put("defId", "def_" + instance.getDefinitionId());
                    result.add(row);
                });
        return result;
    }

    @Override
    public List<Map<String, Object>> started() {
        LambdaQueryWrapper<FlowInstance> query = Wrappers.lambdaQuery(FlowInstance.class);
        query.eq(FlowInstance::getCreateBy, UserContextHolder.userIdStr())
                .orderByDesc(FlowInstance::getCreateTime);
        List<FlowInstance> instances = instanceMapper.selectList(query);
        Map<Long, FlowDefinition> definitions = definitionsOf(instances.stream()
                .map(FlowInstance::getDefinitionId).collect(Collectors.toList()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (FlowInstance instance : instances) {
            Map<String, Object> row = instanceMap(instance, definitions);
            row.put("cur", instance.getNodeName());
            row.put("curNode", instance.getNodeCode());
            row.put("start", fmt(instance.getCreateTime()));
            row.put("defName", definitions.get(instance.getDefinitionId()) == null
                    ? null : definitions.get(instance.getDefinitionId()).getFlowName());
            result.add(row);
        }
        return result;
    }

    @Override
    public Boolean handleTask(Map<String, Object> param) {
        Long taskId = parseId(Convert.toStr(param.get("taskId")), "TK-");
        if (taskId == 0L) {
            return false;
        }
        HandleTaskDTO dto = new HandleTaskDTO();
        dto.setTaskId(taskId);
        dto.setAction(actionOf(str(param.get("result"))).getCode());
        dto.setComment(str(param.get("message")));
        dto.setOperatorId(UserContextHolder.userIdStr());
        dto.setOperatorName(UserContextHolder.userIdStr());
        dto.setTargetAssigneeIds(targets(param.get("assignee")));
        workflowApplicationService.handleTask(dto);
        return true;
    }

    @Override
    public PagedVO<Map<String, Object>> historyList(Map<String, Object> param) {
        String instanceId = str(param.get("instanceId"));
        String result = str(param.get("result"));
        LambdaQueryWrapper<FlowHisTask> query = Wrappers.lambdaQuery(FlowHisTask.class);
        if (StrUtil.isNotBlank(instanceId)) {
            query.eq(FlowHisTask::getInstanceId, parseId(instanceId, "FI-"));
        }
        query.orderByDesc(FlowHisTask::getUpdateTime);
        Page<FlowHisTask> page = hisTaskMapper.selectPage(page(param), query);
        Map<Long, FlowDefinition> definitions = definitionsOf(page.getRecords().stream()
                .map(FlowHisTask::getDefinitionId).collect(Collectors.toList()));
        List<Map<String, Object>> records = page.getRecords().stream()
                .map(history -> historyMap(history, definitions))
                .filter(row -> StrUtil.isBlank(result) || result.equals(row.get("result")))
                .collect(Collectors.toList());
        return PageUtil.toPage(records, page);
    }

    @Override
    public Map<String, Object> diagram(String definitionId) {
        Map<String, Object> result = new HashMap<>();
        result.put("nodes", nodeGraph(parseId(definitionId, "def_")));
        result.put("edges", edgeGraph(parseId(definitionId, "def_")));
        return result;
    }

    private LambdaQueryWrapper<FlowTask> taskBaseQuery() {
        LambdaQueryWrapper<FlowTask> query = Wrappers.lambdaQuery(FlowTask.class);
        query.eq(FlowTask::getNodeType, 1).eq(FlowTask::getFlowStatus, "1");
        return query;
    }

    private LambdaQueryWrapper<FlowInstance> instanceQuery(Map<String, Object> param, String status) {
        LambdaQueryWrapper<FlowInstance> query = Wrappers.lambdaQuery(FlowInstance.class);
        String value = status == null && param != null ? str(param.get("status")) : status;
        if ("running".equals(value)) {
            query.in(FlowInstance::getFlowStatus, "0", "1", "9", "11");
        } else if ("completed".equals(value)) {
            query.in(FlowInstance::getFlowStatus, "2", "8");
        } else if ("terminated".equals(value)) {
            query.in(FlowInstance::getFlowStatus, "4", "5", "6", "10");
        }
        return query;
    }

    private Map<String, Object> definitionMap(FlowDefinition def, DefinitionCounts counts) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", "def_" + def.getId());
        row.put("code", def.getFlowCode());
        row.put("name", def.getFlowName());
        row.put("cat", def.getCategory());
        row.put("version", def.getVersion());
        row.put("status", Convert.toInt(def.getIsPublish(), 0) == 1 ? "published" : "draft");
        row.put("form", "Y".equals(def.getFormCustom()) ? "自定义表单" : "动态表单");
        row.put("formPath", StrUtil.blankToDefault(def.getFormPath(), ""));
        row.put("ext", def.getExt());
        row.put("updated", fmt(def.getUpdateTime()));
        if (counts != null) {
            row.put("nodeCount", counts.nodes.getOrDefault(def.getId(), 0));
            row.put("skipCount", counts.skips.getOrDefault(def.getId(), 0));
            row.put("inst", counts.instances.getOrDefault(def.getId(), 0));
            row.put("running", counts.running.getOrDefault(def.getId(), 0));
        }
        return row;
    }

    private DefinitionCounts countDefinitions(List<Long> definitionIds) {
        DefinitionCounts counts = new DefinitionCounts();
        if (definitionIds.isEmpty()) {
            return counts;
        }
        LambdaQueryWrapper<FlowNode> nodeQuery = Wrappers.lambdaQuery(FlowNode.class);
        nodeQuery.select(FlowNode::getDefinitionId).in(FlowNode::getDefinitionId, definitionIds);
        nodeMapper.selectList(nodeQuery).forEach(node ->
                counts.nodes.merge(node.getDefinitionId(), 1, Integer::sum));

        LambdaQueryWrapper<FlowSkip> skipQuery = Wrappers.lambdaQuery(FlowSkip.class);
        skipQuery.select(FlowSkip::getDefinitionId).in(FlowSkip::getDefinitionId, definitionIds);
        skipMapper.selectList(skipQuery).forEach(skip ->
                counts.skips.merge(skip.getDefinitionId(), 1, Integer::sum));

        LambdaQueryWrapper<FlowInstance> instanceQuery = Wrappers.lambdaQuery(FlowInstance.class);
        instanceQuery.select(FlowInstance::getDefinitionId, FlowInstance::getFlowStatus)
                .in(FlowInstance::getDefinitionId, definitionIds);
        for (FlowInstance instance : instanceMapper.selectList(instanceQuery)) {
            counts.instances.merge(instance.getDefinitionId(), 1, Integer::sum);
            if ("1".equals(instance.getFlowStatus())) {
                counts.running.merge(instance.getDefinitionId(), 1, Integer::sum);
            }
        }
        return counts;
    }

    private static class DefinitionCounts {
        private final Map<Long, Integer> nodes = new HashMap<>();
        private final Map<Long, Integer> skips = new HashMap<>();
        private final Map<Long, Integer> instances = new HashMap<>();
        private final Map<Long, Integer> running = new HashMap<>();
    }

    private Map<String, Object> definitionWithGraph(FlowDefinition definition) {
        Map<String, Object> result = definitionMap(definition, null);
        result.put("nodes", nodeGraph(definition.getId()));
        result.put("edges", edgeGraph(definition.getId()));
        return result;
    }

    private Map<String, Object> instanceMap(FlowInstance instance, Map<Long, FlowDefinition> definitions) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", "FI-" + instance.getId());
        row.put("defId", "def_" + instance.getDefinitionId());
        row.put("biz", StrUtil.blankToDefault(instance.getBusinessId(), "BIZ-" + instance.getId()));
        row.put("title", StrUtil.blankToDefault(instance.getBusinessId(),
                StrUtil.blankToDefault(instance.getNodeName(), "流程实例 " + instance.getId())));
        row.put("starter", instance.getCreateBy());
        row.put("start", fmt(instance.getCreateTime()));
        row.put("curNode", instance.getNodeCode());
        row.put("cur", instance.getNodeName());
        row.put("status", statusOf(instance.getFlowStatus()));
        row.put("end", fmt(instance.getUpdateTime()));
        FlowDefinition definition = definitions.get(instance.getDefinitionId());
        if (definition != null) {
            row.put("defName", definition.getFlowName());
            row.put("defCode", definition.getFlowCode());
            row.put("defVersion", definition.getVersion());
        }
        return row;
    }

    private Map<String, Object> taskMap(FlowTask task, FlowInstance instance, FlowDefinition definition) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", "TK-" + task.getId());
        row.put("instId", "FI-" + task.getInstanceId());
        row.put("defId", "def_" + task.getDefinitionId());
        row.put("taskNo", "TK-" + task.getId());
        row.put("node", task.getNodeName());
        row.put("title", instance == null ? task.getNodeName()
                : StrUtil.blankToDefault(instance.getBusinessId(), task.getNodeName()));
        row.put("starter", instance == null ? null : instance.getCreateBy());
        row.put("arrived", fmt(task.getCreateTime()));
        row.put("instanceId", task.getInstanceId());
        row.put("definitionId", task.getDefinitionId());
        row.put("variable", instance == null ? null : instance.getVariable());
        if (definition != null) {
            row.put("defName", definition.getFlowName());
            row.put("defVersion", definition.getVersion());
        }
        return row;
    }

    private Map<String, Object> historyMap(FlowHisTask history, Map<Long, FlowDefinition> definitions) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", "HT-" + history.getId());
        row.put("instId", "FI-" + history.getInstanceId());
        row.put("defId", "def_" + history.getDefinitionId());
        FlowDefinition definition = definitions.get(history.getDefinitionId());
        row.put("defName", definition == null ? null : definition.getFlowName());
        row.put("node", history.getNodeName());
        row.put("handler", StrUtil.blankToDefault(history.getApprover(), history.getCollaborator()));
        row.put("result", resultOf(history));
        row.put("opinion", StrUtil.blankToDefault(history.getMessage(), ""));
        row.put("time", fmt(history.getUpdateTime()));
        row.put("cost", history.getCreateTime() == null || history.getUpdateTime() == null
                ? 0 : (history.getUpdateTime().getTime() - history.getCreateTime().getTime()) / 60000);
        row.put("nodeCode", history.getNodeCode());
        row.put("targetNodeCode", history.getTargetNodeCode());
        return row;
    }

    private List<Map<String, Object>> nodeGraph(Long defId) {
        LambdaQueryWrapper<FlowNode> query = Wrappers.lambdaQuery(FlowNode.class);
        query.eq(FlowNode::getDefinitionId, defId).orderByAsc(FlowNode::getCreateTime);
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (FlowNode node : nodeMapper.selectList(query)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", node.getNodeCode());
            row.put("name", node.getNodeName());
            row.put("type", nodeTypeText(node.getNodeType()));
            String[] xy = StrUtil.splitToArray(StrUtil.blankToDefault(node.getCoordinate(), "290,40"), ',');
            row.put("x", xy.length == 2 ? Convert.toInt(xy[0], 290) : 290);
            row.put("y", xy.length == 2 ? Convert.toInt(xy[1], 40) : 40);
            row.put("assignee", node.getPermissionFlag());
            row.put("policy", parseExt(node.getExt(), "policy", "单人办理"));
            row.put("right", parseExt(node.getExt(), "right", "可编辑"));
            nodes.add(row);
        }
        return nodes;
    }

    private List<Map<String, Object>> edgeGraph(Long defId) {
        LambdaQueryWrapper<FlowSkip> query = Wrappers.lambdaQuery(FlowSkip.class);
        query.eq(FlowSkip::getDefinitionId, defId).orderByAsc(FlowSkip::getCreateTime);
        List<Map<String, Object>> edges = new ArrayList<>();
        for (FlowSkip skip : skipMapper.selectList(query)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("from", skip.getNowNodeCode());
            row.put("to", skip.getNextNodeCode());
            row.put("cond", skip.getSkipCondition());
            row.put("label", skip.getSkipName());
            row.put("priority", 1);
            edges.add(row);
        }
        return edges;
    }

    private String parseExt(String ext, String key, String defaultValue) {
        if (StrUtil.isBlank(ext)) {
            return defaultValue;
        }
        for (String part : ext.split(";")) {
            String[] kv = part.split(":", 2);
            if (kv.length == 2 && key.equals(kv[0])) {
                return kv[1];
            }
        }
        return defaultValue;
    }

    private List<String> passedNodes(Map<String, Object> instance) {
        if (!"completed".equals(instance.get("status"))) {
            return Collections.emptyList();
        }
        Object nodes = definitionDetail(str(instance.get("defId"))).get("nodes");
        if (!(nodes instanceof List)) {
            return Collections.emptyList();
        }
        return ((List<?>) nodes).stream()
                .filter(item -> item instanceof Map)
                .map(item -> Convert.toStr(((Map<?, ?>) item).get("id")))
                .collect(Collectors.toList());
    }

    private Map<Long, FlowInstance> instancesOf(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return instanceMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(FlowInstance::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, FlowDefinition> definitionsOf(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return definitionMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(FlowDefinition::getId, Function.identity(), (a, b) -> a));
    }

    private TaskActionEnum actionOf(String result) {
        if ("驳回".equals(result)) {
            return TaskActionEnum.REJECT;
        }
        if ("转办".equals(result)) {
            return TaskActionEnum.TRANSFER;
        }
        if ("委派".equals(result)) {
            return TaskActionEnum.DELEGATE;
        }
        if ("加签".equals(result)) {
            return TaskActionEnum.COUNTERSIGN;
        }
        TaskActionEnum action = TaskActionEnum.of(result);
        return action == null ? TaskActionEnum.APPROVE : action;
    }

    private String resultOf(FlowHisTask history) {
        Integer cooperateType = history.getCooperateType();
        if (cooperateType != null) {
            if (cooperateType == 2) {
                return "转办";
            }
            if (cooperateType == 3) {
                return "委派";
            }
            if (cooperateType == 6) {
                return "加签";
            }
        }
        if ("REJECT".equals(history.getSkipType())) {
            return "驳回";
        }
        if ("PASS".equals(history.getSkipType())) {
            return "同意";
        }
        return "提交";
    }

    private List<List<String>> parseForm(String variable) {
        List<List<String>> form = new ArrayList<>();
        if (StrUtil.isBlank(variable)) {
            return form;
        }
        String text = variable.trim();
        if (text.startsWith("{") && text.endsWith("}")) {
            text = text.substring(1, text.length() - 1);
        }
        for (String part : text.split("[,;]")) {
            String[] kv = part.split("[:=]", 2);
            if (kv.length == 2) {
                form.add(Arrays.asList(unquote(kv[0]), unquote(kv[1])));
            }
        }
        return form;
    }

    private String unquote(String value) {
        String text = value.trim();
        if (text.length() >= 2
                && ((text.startsWith("\"") && text.endsWith("\""))
                || (text.startsWith("'") && text.endsWith("'")))) {
            return text.substring(1, text.length() - 1);
        }
        return text;
    }

    private List<String> targets(Object value) {
        if (value instanceof List) {
            return ((List<?>) value).stream().map(Convert::toStr).collect(Collectors.toList());
        }
        String text = str(value);
        return StrUtil.isBlank(text) ? Collections.emptyList() : Collections.singletonList(text);
    }

    private int timePercent() {
        return 50;
    }

    private int compareDesc(Date a, Date b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }
        return b.compareTo(a);
    }

    private String statusOf(String flowStatus) {
        if (StrUtil.equalsAny(flowStatus, "2", "8")) {
            return "completed";
        }
        if (StrUtil.equalsAny(flowStatus, "4", "5", "6", "10")) {
            return "terminated";
        }
        return "running";
    }

    private String fmt(Date date) {
        return date == null ? "" : DateUtil.format(date, "yyyy-MM-dd HH:mm");
    }

    private String str(Object value) {
        return Convert.toStr(value, "");
    }

    private int nodeType(String type) {
        if ("start".equals(type)) {
            return 0;
        }
        if ("end".equals(type)) {
            return 2;
        }
        if ("gateway".equals(type)) {
            return 3;
        }
        if ("parallel".equals(type)) {
            return 4;
        }
        return 1;
    }

    private String nodeTypeText(Integer type) {
        if (type == null) {
            return "task";
        }
        return switch (type) {
            case 0 -> "start";
            case 2 -> "end";
            case 3 -> "gateway";
            case 4 -> "parallel";
            default -> "task";
        };
    }

    private <T> Page<T> page(Map<String, Object> param) {
        int pageNum = Math.max(1, Convert.toInt(param == null ? null : param.get("pageNum"), 1));
        int pageSize = Math.min(1000, Math.max(1, Convert.toInt(param == null ? null : param.get("pageSize"), 10)));
        return new Page<>(pageNum, pageSize);
    }

    private Long parseId(String value, String prefix) {
        if (StrUtil.isBlank(value)) {
            return 0L;
        }
        String text = value.trim();
        if (text.startsWith(prefix)) {
            text = text.substring(prefix.length());
        }
        int dash = text.lastIndexOf('-');
        if (dash >= 0) {
            text = text.substring(dash + 1);
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> castList(Object value) {
        return value instanceof List ? (List<Map<String, Object>>) value : Collections.emptyList();
    }
}
