package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.Pair;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.lang.func.LambdaUtil;
import cn.hutool.core.map.MapBuilder;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.common.excel.DataAnalysisListener;
import io.gitee.dqcer.mcdull.common.excel.DynamicFieldTemplate;
import io.gitee.dqcer.mcdull.common.pdf.ByteArrayInOutConvert;
import io.gitee.dqcer.mcdull.common.pdf.HtmlConvertPdf;
import io.gitee.dqcer.mcdull.system.core.config.constants.RoleConstants;
import io.gitee.dqcer.mcdull.framework.base.bo.KeyValueBO;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.constants.I18nConstants;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import io.gitee.dqcer.mcdull.framework.base.entity.IdEntity;
import io.gitee.dqcer.mcdull.framework.base.entity.RelEntity;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.IUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.LabelValueVO;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;
import io.gitee.dqcer.mcdull.common.enums.InactiveEnum;
import io.gitee.dqcer.mcdull.common.enums.SexEnum;
import io.gitee.dqcer.mcdull.framework.mysql.util.LogicCheckUtil;
import io.gitee.dqcer.mcdull.system.core.model.audit.UserAudit;
import io.gitee.dqcer.mcdull.system.core.model.bo.AuditActor;
import io.gitee.dqcer.mcdull.system.api.model.bo.DynamicFieldBO;
import io.gitee.dqcer.mcdull.system.core.model.convert.UserConvert;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.api.model.dto.UserListDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.*;
import io.gitee.dqcer.mcdull.system.core.model.entity.DepartmentEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.RoleEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.RoleUserEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.api.model.enums.DictSelectTypeEnum;
import io.gitee.dqcer.mcdull.system.core.model.enums.EmailTypeEnum;
import io.gitee.dqcer.mcdull.system.api.model.enums.FormItemControlTypeEnum;
import io.gitee.dqcer.mcdull.system.api.model.vo.RoleVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UserAllVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UserVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.UserPowerVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.UserMapper;
import io.gitee.dqcer.mcdull.system.core.web.manager.ICommonManager;
import io.gitee.dqcer.mcdull.system.core.web.manager.IPasswordManager;
import io.gitee.dqcer.mcdull.system.core.web.service.*;
import jakarta.annotation.Resource;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * User ServiceImpl
 *
 * @author dqcer
 * @since  2022/11/27
 */
@Service
public class UserServiceImpl
        extends BasicCurdServiceImpl<UserMapper, UserEntity> implements IUserService {

    @Resource
    private IUserRoleService userRoleService;
    @Resource
    private IRoleService roleService;
    @Resource
    private IMenuService menuService;
    @Resource
    private IDepartmentService departmentService;
    @Resource
    private IBizAuditService bizAuditService;
    @Resource
    private IDictValueService dictValueService;
    @Resource
    private IEmailService emailService;
    @Resource
    private ICommonManager commonManager;
    @Resource
    private IFileService fileService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private IFolderService folderService;
    @Resource
    private IPasswordManager passwordManager;

    @Override
    public boolean passwordCheck(UserEntity entity, String passwordParam) {
        if (ObjUtil.isNotNull(entity) && StrUtil.isNotBlank(passwordParam)) {
            return passwordManager.matches(passwordParam, entity.getLoginPwd());
        }
        return false;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean upgradePassword(UserEntity entity, String passwordParam) {
        if (ObjUtil.isNull(entity) || StrUtil.isBlank(passwordParam)
                || !passwordManager.needsUpgrade(entity.getLoginPwd())) {
            return false;
        }
        String raw = passwordManager.decrypt(passwordParam);
        if (StrUtil.isEmpty(raw)) {
            return false;
        }
        UserEntity update = new UserEntity();
        update.setId(entity.getId());
        update.setLoginPwd(passwordManager.encode(raw));
        boolean result = this.update(update);
        if (result) {
            entity.setLoginPwd(update.getLoginPwd());
        }
        return result;
    }

    @Override
    public List<UserPowerVO> getResourceModuleList(Integer userId) {
        Map<Integer, List<RoleEntity>> roleListMap = roleService.getRoleMap(ListUtil.of(userId));
        List<RoleEntity> roleDOList = roleListMap.get(userId);
        if (CollUtil.isEmpty(roleDOList)) {
            LogHelp.warn(logger, "userId: {} 查无角色权限", userId);
            return Collections.emptyList();
        }
        List<UserPowerVO> vos = roleDOList.stream().map(i-> {
            UserPowerVO vo = new UserPowerVO();
            vo.setRoleId(i.getId());
            vo.setCode(i.getRoleCode());
            return vo;
        }).collect(Collectors.toList());
        Set<Integer> roleSet = vos.stream().map(UserPowerVO::getRoleId).collect(Collectors.toSet());
        Map<Integer, List<String>> keyRoleIdValueMenuCode = menuService
            .getMenuCodeListMap(new ArrayList<>(roleSet));
        for (UserPowerVO vo : vos) {
            String code = vo.getCode();
            if (ObjectUtil.equals(RoleConstants.SUPER_ADMIN_ROLE, code)) {
                List<String> allCodeList = menuService.getAllCodeList();
                vo.setModules(allCodeList);
                continue;
            }
            List<String> menuCodeList = keyRoleIdValueMenuCode.get(vo.getRoleId());
            if (CollUtil.isEmpty(menuCodeList)) {
                LogHelp.warn(logger, "userId: {} roleId: {} 查无模块权限", userId, vo.getRoleId());
                menuCodeList = Collections.emptyList();
            }
            vo.setModules(menuCodeList);
        }
        return vos;
    }

    public String buildPassword(String param) {
        return passwordManager.encodeFromWeb(param);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedVO<UserVO> listByPage(UserListDTO dto) {
        Integer departmentId = dto.getDepartmentId();
        List<Integer> deptIdList = new ArrayList<>();
        if (ObjUtil.isNotNull(departmentId)) {
           List<DepartmentEntity> entityList = departmentService.getTreeList(departmentId);
            if (CollUtil.isNotEmpty(entityList)) {
                deptIdList = entityList.stream().map(BaseEntity::getId).collect(Collectors.toList());
            }
            deptIdList.add(departmentId);
        }
        Page<UserEntity> entityPage = this.selectPage(dto, deptIdList, null);
        List<UserEntity> userList = entityPage.getRecords();
        if (CollUtil.isEmpty(userList)) {
            return PageUtil.empty(dto);
        }
        return PageUtil.toPage(this.getVoList(userList), entityPage);
    }

    private void setRoleListFieldValue(Map<Integer, List<RoleEntity>> roleListMap,
                                       UserVO vo,
                                       Integer userId ) {
        List<RoleEntity> list = roleListMap.getOrDefault(userId, ListUtil.empty());
        if (CollUtil.isNotEmpty(list)) {
            List<Integer> collect = list.stream().map(IdEntity::getId).collect(Collectors.toList());
            List<Integer> roleIdLis = new ArrayList<>();
            collect.forEach(r -> roleIdLis.add(Convert.toInt(r)));
            vo.setRoleIdList(roleIdLis);
            vo.setRoleNameList(list.stream().map(RoleEntity::getRoleName).collect(Collectors.toList()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer insert(UserAddDTO dto) {
        this.checkParam(dto);
        UserEntity entity = UserConvert.insertDtoToEntity(dto);
        entity.setLoginPwd(this.getDefaultPassword());
        entity.setAdministratorFlag(false);
        try {
            this.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(I18nConstants.DATA_EXISTS);
        }
        Integer userId = entity.getId();
        threadPoolTaskExecutor.execute(() -> this.sendCreateAccountEmail(entity));
        userRoleService.batchUserListByRoleId(userId, dto.getRoleIdList());
        bizAuditService.saveByAddEnum(dto.getActualName(), userId, this.buildAuditLog(entity, dto.getRoleIdList()));
        return userId;
    }

    private void sendCreateAccountEmail(UserEntity entity) {
        String value = commonManager.getConfig("create-account-email");
        if (StrUtil.isNotBlank(value)) {
            String email = entity.getEmail();
            if (StrUtil.isNotBlank(email)) {
                String content = StrUtil.format(value, entity.getLoginName());
                MapBuilder<String, String> builder = MapUtil.builder();
                builder.put("{title}", StrUtil.EMPTY)
                        .put("{content}", content)
                        .put("{domainName}", commonManager.getConfig("domain-name"))
                        .put("{actualName}", entity.getActualName());
                String templateFileName = "template/common-template-email.html";
                String html = commonManager.readTemplateFileContent(templateFileName);
                String htmlStr = commonManager.replacePlaceholders(html, builder.map());
                String title = "开通账号";
                emailService.sendEmailHtml(EmailTypeEnum.CREATE_ACCOUNT, email, title,
                        htmlStr);
                this.generatePdfDocumentConditional(title, email, htmlStr, entity);
            }
        }
    }

    private void generatePdfDocumentConditional(String title, String email, String htmlStr, UserEntity entity) {
        Boolean status = commonManager.getConfigToBool("create-account-email-build-pdf");
        if (BooleanUtil.isTrue(status)) {
            ByteArrayInOutConvert byteArrayInOutStream = new HtmlConvertPdf()
                    .generatePdf(HtmlConvertPdf.getHtml(title, ListUtil.of(email), new ArrayList<>(), new Date(), htmlStr));
            // 第二次更新pdf
            String message =  commonManager.convertDateTimeStr(new Date());
            String fileName = StrUtil.format("{}_{}_{}.pdf", title, entity.getActualName(), message);
            String pafPathParent = FileUtil.getTmpDirPath() + File.separator + System.currentTimeMillis();
            String pdfPath = pafPathParent + File.separator + fileName;
            HtmlConvertPdf.updatePdfLeftFooter(byteArrayInOutStream.getInputStream(), pdfPath, message);
            fileService.fileUpload(new File(pdfPath), folderService.getSystemFolderId());
            FileUtil.del(pdfPath);
            FileUtil.del(pafPathParent);
        }
    }

    private String getDefaultPassword() {
        String value = commonManager.getConfig("init-account-password");
        if (StrUtil.isNotBlank(value)) {
            return passwordManager.encode(value);
        }
        return StrUtil.EMPTY;
    }

    private Audit buildAuditLog(UserEntity user, List<Integer> roleIdList) {
        UserAudit audit = new UserAudit();
        audit.setLoginName(user.getLoginName());
        audit.setActualName(user.getActualName());
        audit.setRemark(user.getRemark());
        Integer departmentId = user.getDepartmentId();
        if (ObjUtil.isNotNull(departmentId)) {
            DepartmentEntity department = departmentService.getById(departmentId);
            if (ObjUtil.isNotNull(department)) {
                audit.setDepartment(department.getName());
            }
        }
        Integer gender = user.getGender();
        if (ObjUtil.isNotNull(gender)) {
            KeyValueBO<String, String> vo = dictValueService.dictVO(DictSelectTypeEnum.USER_SEX, gender.toString());
            if (ObjUtil.isNotNull(vo)) {
                audit.setGender(vo.getValue());
            }
        }
        audit.setEmail(user.getEmail());
        audit.setPhone(user.getPhone());
        audit.setRemark(user.getRemark());
        if (CollUtil.isNotEmpty(roleIdList)) {
            Map<Integer, String> roleMap = roleService.mapName(roleIdList);
            StringJoiner joiner = new StringJoiner(StrUtil.COMMA + StrUtil.SPACE);
            roleIdList.forEach(roleId -> joiner.add(roleMap.get(roleId)));
            audit.setRoleJoin(joiner.toString());
        }

        return audit;
    }

    @Override
    public UserEntity get(String username) {
        if (StrUtil.isNotBlank(username)) {
            return this.getEntity(username);
        }
        return null;
    }

    private void checkParam(UserAddDTO dto) {
        LambdaQueryWrapper<UserEntity> query = Wrappers.lambdaQuery();
        query.eq(UserEntity::getLoginName, dto.getLoginName());
        if (super.baseMapper.exists(query)) {
            throw new BusinessException(I18nConstants.DATA_EXISTS);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleActive(Integer id) {
        UserEntity dbData = super.getById(id);
        if (ObjUtil.isNull(dbData)) {
            LogHelp.warn(logger, "数据不存在 id:{}", id);
            throw new BusinessException(I18nConstants.DATA_NOT_EXIST);
        }
        Boolean administratorFlag = dbData.getAdministratorFlag();
        if (administratorFlag != null && administratorFlag) {
            LogHelp.warn(logger, "管理员账号禁止禁用，id:{}", id);
            throw new BusinessException(I18nConstants.PERMISSION_DENIED);
        }

        boolean newInactive = !dbData.getInactive();
        boolean success = this.update(id, newInactive);
        if (BooleanUtil.isFalse(success)) {
            LogHelp.error(logger, "数据更新失败，id:{}", id);
            throw new BusinessException(I18nConstants.DB_OPERATION_FAILED);
        }
        bizAuditService.saveByStatusEnum(this.currentAuditActor(), AuditCatalogCode.SYSTEM_USER,
                dbData.getActualName(), id, !newInactive, null);
    }

    private AuditActor currentAuditActor() {
        IUserSession session = UserContextHolder.current();
        if (session == null || StrUtil.isBlank(session.getLoginName())) {
            return AuditActor.system();
        }
        Integer userId = Convert.toInt(session.getUserId(), AuditActor.SYSTEM_USER_ID);
        return AuditActor.of(userId, session.getLoginName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(List<Integer> idList) {
        List<UserEntity> userEntities = this.listByIds(idList);
        if (userEntities.size() != idList.size()) {
            LogicCheckUtil.throwDataNotExistException(idList);
        }
        boolean anyMatch = userEntities.stream().anyMatch(UserEntity::getAdministratorFlag);
        if (anyMatch) {
            LogHelp.warn(logger, "管理员账号禁止删除，id:{}", idList);
            throw new BusinessException(I18nConstants.PERMISSION_DENIED);
        }
        super.removeByIds(idList);
        for (UserEntity userEntity : userEntities) {
            bizAuditService.saveByDeleteEnum(userEntity.getActualName(), userEntity.getId(), null);
        }
        return true;
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer updatePassword(Integer id, UserUpdatePasswordDTO dto) {
        UserEntity entity = super.mustGet(id);
        boolean isOk = this.passwordCheck(entity, dto.getOldPassword());
        if (!isOk) {
            throw new BusinessException("system.user.password.incorrect");
        }
        String password = this.buildPassword(dto.getNewPassword());
        this.update(id, password);
        return id;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer update(Integer id, UserUpdateDTO dto) {
        UserEntity entity = super.mustGet(id);
        this.checkParamThrowException(id, dto);
        Map<Integer, List<Integer>> roleIdListMap = userRoleService.getRoleIdListMap(ListUtil.of(id));
        List<Integer> roleIdList = new ArrayList<>();
        if (CollUtil.isNotEmpty(roleIdListMap)) {
            roleIdList = roleIdListMap.get(id);
        }
        UserEntity updateDO = UserConvert.updateDtoToEntity(dto);
        updateDO.setId(id);
        super.updateById(updateDO);
        userRoleService.batchUserListByRoleId(id, dto.getRoleIdList());
        bizAuditService.saveByUpdateEnum(entity.getActualName(), entity.getId(),
                this.buildAuditLog(entity, roleIdList), this.buildAuditLog(super.getById(id), dto.getRoleIdList()));
        return updateDO.getId();
    }

    private void checkParamThrowException(Integer id, UserUpdateDTO dto) {
        UserEntity userDO = this.getEntity(dto.getLoginName());
        if (userDO != null) {
            boolean administratorFlag = userDO.getAdministratorFlag();
            if (administratorFlag) {
                LogHelp.warn(logger, "管理员账号禁止操作，id:{}", id);
                throw new BusinessException(I18nConstants.PERMISSION_DENIED);
            }
            if (!userDO.getId().equals(id)) {
                LogHelp.warn(logger, "账号名称已存在 account: {}", dto.getLoginName());
                throw new BusinessException(I18nConstants.DATA_EXISTS);
            }
        }
    }

    @Override
    public Map<Integer, UserEntity> getEntityMap(List<Integer> userIdList) {
        List<UserEntity> list = this.list(userIdList);
        return list.stream().collect(Collectors.toMap(IdEntity::getId, Function.identity()));
    }

    @Override
    public boolean isAdmin(Integer userId) {
        UserEntity entity = super.mustGet(userId);
        return entity.getAdministratorFlag();
    }

    @Override
    public Map<Integer, String> getNameMap(List<Integer> userIdList) {
        List<UserEntity> list = this.list(userIdList);
        return list.stream().collect(Collectors.toMap(IdEntity::getId, UserEntity::getActualName));
    }

    @Override
    public UserEntity get(Integer userId) {
        if (ObjUtil.isNotNull(userId)) {
            List<UserEntity> list = this.list(ListUtil.of(userId));
            if (CollUtil.isNotEmpty(list)) {
                return list.get(0);
            }
        }
        return null;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public String resetPassword(Integer userId) {
        UserEntity byId = super.getById(userId);
        if (ObjectUtil.isNotEmpty(byId)) {
            if (byId.getAdministratorFlag()) {
                throw new BusinessException(I18nConstants.PERMISSION_DENIED);
            }
        }
        this.update(userId, this.getDefaultPassword());
        return StrUtil.EMPTY;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public String resetPassword(Integer userId, String newPassword) {
        this.update(userId, this.buildPassword(newPassword));
        return newPassword;
    }

    @Override
    public List<UserAllVO> queryAll(Boolean disabledFlag) {
        List<UserAllVO> voList = new ArrayList<>();
        List<UserEntity> list = super.list();
        if (CollUtil.isNotEmpty(list)) {
            Set<Integer> deptIdSet = list.stream()
                    .map(UserEntity::getDepartmentId)
                    .filter(ObjUtil::isNotNull).collect(Collectors.toSet());
            List<DepartmentEntity> departmentEntities = departmentService
                    .listByIds(new ArrayList<>(deptIdSet));
            if (CollUtil.isEmpty(departmentEntities)) {
                return Collections.emptyList();
            }
            Map<Integer, DepartmentEntity> deptMap = departmentEntities.stream()
                    .collect(Collectors.toMap(IdEntity::getId, Function.identity()));
            List<Integer> userIdList = list.stream().map(IdEntity::getId).collect(Collectors.toList());
            Map<Integer, List<RoleEntity>> roleMap = roleService.getRoleMap(userIdList);

            for (UserEntity userEntity : list) {
                UserAllVO vo = UserConvert.entityToAllVO(userEntity);
                Integer departmentId = userEntity.getDepartmentId();
                if (ObjUtil.isNotNull(departmentId)) {
                    DepartmentEntity departmentEntity = deptMap.get(departmentId);
                    if (ObjUtil.isNotNull(departmentEntity)) {
                        vo.setDepartmentName(departmentEntity.getName());
                    }
                }
                if (MapUtil.isNotEmpty(roleMap)) {
                    List<RoleEntity> roleEntities = roleMap.get(userEntity.getId());
                    if (CollUtil.isNotEmpty(roleEntities)) {
                        vo.setRoleIdList(roleEntities.stream()
                                .map(IdEntity::getId).collect(Collectors.toList()));
                        vo.setRoleNameList(roleEntities.stream()
                                .map(RoleEntity::getRoleName).collect(Collectors.toList()));
                    }
                }
                voList.add(vo);
            }
        }
        return voList;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void batchUpdateDepartment(UserBatchUpdateDepartmentDTO dto) {
        List<Integer> list = dto.getEmployeeIdList();
        List<UserEntity> userEntities = super.listByIds(list);
        if (list.size() != userEntities.size()) {
            LogicCheckUtil.throwDataNotExistException(list);
        }
        Integer departmentId = dto.getDepartmentId();
        userEntities.forEach(i -> i.setDepartmentId(departmentId));
        super.updateBatchById(userEntities, 500);
    }

    @Override
    public PagedVO<UserVO> query(RoleUserQueryDTO dto) {
        List<Integer> idList = userRoleService.getUserId(dto.getRoleId());
        if (CollUtil.isEmpty(idList)) {
            return PageUtil.empty(dto);
        }
        Page<UserEntity> entityPage = this.selectPageByRoleId(idList, dto);
        List<UserEntity> userList = entityPage.getRecords();
        if (CollUtil.isEmpty(userList)) {
            return PageUtil.empty(dto);
        }
        return PageUtil.toPage(this.getVoList( userList), entityPage);
    }

    private List<UserVO> getVoList(List<UserEntity> userList) {
        List<UserVO> voList = new ArrayList<>();
        Set<Integer> createdBySet = userList.stream().map(BaseEntity::getCreatedBy)
                .collect(Collectors.toSet());
        Set<Integer> updatedBySet = userList.stream().map(BaseEntity::getUpdatedBy)
                .filter(ObjUtil::isNotNull).collect(Collectors.toSet());
        createdBySet.addAll(updatedBySet);
        List<UserEntity> list = this.listByIds(createdBySet);
        Map<Integer, UserEntity> userMap = new HashMap<>(list.size());
        if (CollUtil.isNotEmpty(list)) {
            userMap = list.stream().collect(Collectors.toMap(IdEntity::getId, Function.identity()));
        }
        List<Integer> userIdList = userList.stream().map(IdEntity::getId)
                .collect(Collectors.toList());
        Map<Integer, List<RoleEntity>> roleListMap = roleService.getRoleMap(userIdList);
        Set<Integer> depIdSet = userList.stream().map(UserEntity::getDepartmentId)
                .collect(Collectors.toSet());
        List<DepartmentEntity> departmentEntities = departmentService.listByIds(depIdSet);
        Map<Integer, DepartmentEntity> deptMap = departmentEntities.stream()
                .collect(Collectors.toMap(IdEntity::getId, Function.identity()));
        for (UserEntity entity : userList) {
            UserVO vo = UserConvert.entityToVO(entity);
            this.setRoleListFieldValue(roleListMap, vo, entity.getId());
            this.setDeptFieldValue(deptMap, entity.getDepartmentId(),vo);
            this.setCreatedByFieldValue(userMap, entity.getCreatedBy(), vo);
            this.setUpdatedByFieldValue(userMap, entity.getUpdatedBy(), vo);
            voList.add(vo);
        }
        return voList;
    }

    private void setUpdatedByFieldValue(Map<Integer, UserEntity> userMap,
                                        Integer updatedBy,
                                        UserVO vo) {
        if (ObjUtil.isNotNull(updatedBy)) {
            UserEntity userEntity = userMap.get(updatedBy);
            if (ObjUtil.isNotNull(userEntity)) {
                vo.setUpdatedByName(userEntity.getActualName());
            }
        }
    }

    private void setCreatedByFieldValue(Map<Integer, UserEntity> userMap,
                                        Integer createdBy,
                                        UserVO vo) {
        if (ObjUtil.isNotNull(createdBy)) {
            UserEntity userEntity = userMap.get(createdBy);
            if (ObjUtil.isNotNull(userEntity)) {
                vo.setCreatedByName(userEntity.getActualName());
            }
        }
    }

    private void setDeptFieldValue(Map<Integer, DepartmentEntity> deptMap,
                                   Integer departmentId,
                                   UserVO vo) {
        if (ObjUtil.isNotNull(departmentId)) {
            DepartmentEntity departmentEntity = deptMap.get(departmentId);
            if (ObjUtil.isNotNull(departmentEntity)) {
                vo.setDepartmentName(departmentEntity.getName());
            }
        }
    }


    @Override
    public List<UserVO> getAllByRoleId(Integer roleId) {
        List<Integer> idList = userRoleService.getUserId(roleId);
        if (CollUtil.isEmpty(idList)) {
            return Collections.emptyList();
        }
        List<UserEntity> records = super.listByIds(idList);
        return this.getVoList(records);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void addUserListByRole(RoleUserUpdateDTO dto) {
        userRoleService.batchUserListByRoleId(dto.getEmployeeIdList(), dto.getRoleId());
    }

    @Override
    public List<UserEntity> listByDeptList(List<Integer> deptIdList) {
        if (CollUtil.isNotEmpty(deptIdList)) {
            LambdaQueryWrapper<UserEntity> query = Wrappers.lambdaQuery();
            query.in(UserEntity::getDepartmentId, deptIdList);
            return baseMapper.selectList(query);
        }
        return Collections.emptyList();
    }

    @Override
    public List<UserEntity> getLike(String userName) {
        return this.like(userName);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void updateLoginTime(Integer id) {
        UserEntity entity = this.mustGet(id);
        entity.setLastLoginTime(UserContextHolder.writable().getNow());
        super.updateById(entity);
    }

    @Override
    public PagedVO<UserVO> pageByRoleId(Integer roleId, UserListDTO dto) {
        List<Integer> userId = userRoleService.getUserId(roleId);
        Page<UserEntity> entityPage = this.selectPage(dto, null, userId);
        List<UserVO> voList = new ArrayList<>();
        List<UserEntity> userList = entityPage.getRecords();
        if (entityPage.getTotal() == GlobalConstant.Number.NUMBER_0) {
            return PageUtil.toPage(voList, entityPage);
        }
        voList = getVoList(userList);
        return PageUtil.toPage(voList, entityPage);
    }

    private List<UserEntity> list(List<Integer> userIdList) {
        if (CollUtil.isNotEmpty(userIdList)) {
            List<UserEntity> userList = super.listByIds(userIdList);
            return CollUtil.emptyIfNull(userList);
        }
        return Collections.emptyList();
    }

    @Override
    public String getActualName(Integer userId) {
        if (ObjUtil.isNotNull(userId)) {
            UserEntity user = super.getById(userId);
            if (ObjUtil.isNotNull(user)) {
                return user.getActualName();
            }
        }
        return StrUtil.EMPTY;
    }

    @Override
    public void exportData(UserListDTO dto) {
        if (ObjUtil.isNull(dto)) {
            dto = new UserListDTO();
        }
        commonManager.exportExcel(dto, this::listByPage, StrUtil.EMPTY, this.getTitleList());
    }

    private List<Pair<String, Func1<UserVO, ?>>> getTitleList() {
        return Arrays.asList(
                Pair.of("姓名", UserVO::getActualName),
                Pair.of("登录账号", UserVO::getLoginName),
                Pair.of("性别", UserVO::getGender),
                Pair.of("手机号", UserVO::getPhone),
                Pair.of("邮箱", UserVO::getEmail),
                Pair.of("部门名称", UserVO::getDepartmentName),
                Pair.of("角色名称", UserVO::getRoleNameList),
                Pair.of("创建人", UserVO::getCreatedByName),
                Pair.of("创建时间", UserVO::getCreatedTime),
                Pair.of("更新人", UserVO::getUpdatedByName),
                Pair.of("更新时间", UserVO::getUpdatedTime),
                Pair.of("状态", UserVO::getInactive)
        );
    }

    @Override
    public void downloadTemplate() {
        Map<String, List<DynamicFieldBO>> sheetHeaderMap = new HashMap<>(8);
        List<DynamicFieldBO> fieldList = new ArrayList<>();
        fieldList.add(new DynamicFieldBO("actualName", "姓名", true, FormItemControlTypeEnum.INPUT));
        fieldList.add(this.getSexFieldBO());
        fieldList.add(new DynamicFieldBO("loginName", "登录账号", true, FormItemControlTypeEnum.INPUT));
        fieldList.add(new DynamicFieldBO("phone", "手机号", true, FormItemControlTypeEnum.INPUT));
        fieldList.add(this.getStatusFieldBO());
        fieldList.add(this.getRoleFieldBO());
        fieldList.add(this.getDepartmentFieldBO());
        fieldList.add(new DynamicFieldBO("email", "邮箱", true, FormItemControlTypeEnum.INPUT));
        sheetHeaderMap.put("部门人员模板", fieldList);
        commonManager.downloadExcelTemplate(sheetHeaderMap, "部门人员模板");
    }

    private DynamicFieldBO getStatusFieldBO() {
        DynamicFieldBO statusBO = new DynamicFieldBO("inactive", "状态", true, FormItemControlTypeEnum.SELECT);
        statusBO.setDropdownList(IEnum.getAll(InactiveEnum.class).stream().map(IEnum::getText).collect(Collectors.toList()));
        statusBO.setExtraObj(IEnum.getAll(InactiveEnum.class));
        return statusBO;
    }

    private DynamicFieldBO getSexFieldBO() {
        DynamicFieldBO sexFieldBO = new DynamicFieldBO("sex", "性别", true, FormItemControlTypeEnum.SELECT);
        sexFieldBO.setDropdownList(IEnum.getAll(SexEnum.class).stream().map(IEnum::getText).collect(Collectors.toList()));
        sexFieldBO.setExtraObj(IEnum.getAll(SexEnum.class));
        return sexFieldBO;
    }

    private DynamicFieldBO getDepartmentFieldBO() {
        DynamicFieldBO departmentField = new DynamicFieldBO("departmentName", "部门名称", true, FormItemControlTypeEnum.SELECT);
        List<DepartmentEntity> departmentEntityList = departmentService.list();
        if (CollUtil.isNotEmpty(departmentEntityList)) {
            departmentField.setDropdownList(departmentEntityList.stream().map(DepartmentEntity::getName).collect(Collectors.toList()));
            departmentField.setExtraObj(departmentEntityList);
        }
        return departmentField;
    }

    private DynamicFieldBO getRoleFieldBO() {
        DynamicFieldBO roleField = new DynamicFieldBO("roleName", "角色", true, FormItemControlTypeEnum.SELECT);
        List<RoleVO> roleList = roleService.all();
        if (CollUtil.isNotEmpty(roleList)) {
            roleField.setDropdownList(roleList.stream().map(RoleVO::getRoleName).collect(Collectors.toList()));
            roleField.setExtraObj(roleList);
        }
        return roleField;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean importData(MultipartFile file) {
        commonManager.importExcelData(file, this::getFieldBOList, this::saveData);
        return true;
    }

    private void saveData(List<Pair<String, DataAnalysisListener>> pairList) {
        Map<String, Integer> roleNameIdMap = roleService.all().stream()
                .collect(Collectors.toMap(RoleVO::getRoleName, RoleVO::getRoleId, (a, b) -> a));
        for (Pair<String, DataAnalysisListener> pair : pairList) {
            List<Tuple> dataList = pair.getValue().getDataList();
            if (CollUtil.isNotEmpty(dataList)) {
                for (Tuple tuple : dataList) {
                    List<Pair<DynamicFieldTemplate, String>> oneRowDataList = tuple.get(0);
                    UserAddDTO userAddDTO = new UserAddDTO();
                    userAddDTO.setActualName(this.getByKey(oneRowDataList, "actualName", String.class));
                    userAddDTO.setLoginName(this.getByKey(oneRowDataList, "loginName", String.class));
                    String sexText = this.getByKey(oneRowDataList, "sex", String.class);
                    userAddDTO.setGender(IEnum.getCodeByText(SexEnum.class, sexText));
                    String departmentText = this.getByKey(oneRowDataList, "departmentName", String.class);
                    if (StrUtil.isNotBlank(departmentText)) {
                        DepartmentEntity department = departmentService.getOne(
                                Wrappers.<DepartmentEntity>lambdaQuery()
                                        .eq(DepartmentEntity::getName, departmentText)
                                        .last("limit 1"), false);
                        if (department != null) {
                            userAddDTO.setDepartmentId(department.getId());
                        }
                    }
                    userAddDTO.setPhone(this.getByKey(oneRowDataList, "phone", String.class));
                    userAddDTO.setEmail(this.getByKey(oneRowDataList, "email", String.class));
                    String inactiveText = this.getByKey(oneRowDataList, "inactive", String.class);
                    userAddDTO.setDisabledFlag(IEnum.getCodeByText(InactiveEnum.class, inactiveText));
                    String roleText = this.getByKey(oneRowDataList, "roleName", String.class);
                    if (StrUtil.isNotBlank(roleText)) {
                        Integer roleId = roleNameIdMap.get(roleText);
                        if (roleId != null) {
                            userAddDTO.setRoleIdList(ListUtil.of(roleId));
                        }
                    }
                    ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
                    Validator validator = factory.getValidator();
                    Set<ConstraintViolation<UserAddDTO>> violations = validator.validate(userAddDTO);
                    if (!violations.isEmpty()) {
                        // 处理验证错误
                        logger.error("验证错误：{}", violations);
                        continue;
                    }
                    this.insert(userAddDTO);
                }
            }
        }
    }

    private <T> T getByKey(List<Pair<DynamicFieldTemplate, String>> oneRowDataList, String key, Class<T> aClass) {
        for (Pair<DynamicFieldTemplate, String> pair : oneRowDataList) {
            DynamicFieldTemplate dynamicFieldTemplate = pair.getKey();
            if (StrUtil.equalsIgnoreCase(key, dynamicFieldTemplate.getCode())) {
                return Convert.convert(aClass, pair.getValue());
            }
        }
        return null;
    }

    private List<DynamicFieldTemplate> getFieldBOList(String fileName) {
        List<DynamicFieldTemplate> fieldBOList = new ArrayList<>();
        if (!"部门人员模板".equals(fileName)) {
            return fieldBOList;
        }
        // name 必须匹配 Excel 表头中文名；code 必须匹配 saveData 的 getByKey key
        fieldBOList.add(new DynamicFieldTemplate("actualName", "姓名", true, "input"));
        fieldBOList.add(new DynamicFieldTemplate("sex", "性别", true, "select"));
        fieldBOList.add(new DynamicFieldTemplate("loginName", "登录账号", true, "input"));
        fieldBOList.add(new DynamicFieldTemplate("phone", "手机号", true, "input"));
        fieldBOList.add(new DynamicFieldTemplate("inactive", "状态", true, "select"));
        fieldBOList.add(new DynamicFieldTemplate("roleName", "角色", false, "select"));
        fieldBOList.add(new DynamicFieldTemplate("departmentName", "部门名称", true, "select"));
        fieldBOList.add(new DynamicFieldTemplate("email", "邮箱", true, "input"));
        return fieldBOList;
    }

    private Date parseQueryDate(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        return DateUtil.parse(value);
    }

    public Page<UserEntity> selectPage(UserListDTO dto, List<Integer> deptIdList,
                                       List<Integer> notContainsUserIdList) {
        LambdaQueryWrapper<UserEntity> query = Wrappers.lambdaQuery();
        String keyword = dto.getKeyword();
        if (CharSequenceUtil.isNotBlank(keyword)) {
            query.and(i-> i.like(UserEntity::getLoginName, keyword)
                .or().like(UserEntity::getPhone, keyword)
                .or().like(UserEntity::getActualName, keyword)
            );
        }
        if (CollUtil.isNotEmpty(deptIdList)) {
            query.in(UserEntity::getDepartmentId, deptIdList);
        }
        if (CollUtil.isNotEmpty(notContainsUserIdList)) {
            query.notIn(IdEntity::getId, notContainsUserIdList);
        }
        Boolean disabledFlag = dto.getDisabledFlag();
        if (ObjectUtil.isNotNull(disabledFlag)) {
            query.eq(BaseEntity::getInactive, disabledFlag);
        }

        // 性别
        Integer gender = dto.getGender();
        if (ObjectUtil.isNotNull(gender)) {
            query.eq(UserEntity::getGender, gender);
        }
        // 登录账号
        String loginName = dto.getLoginName();
        if (CharSequenceUtil.isNotBlank(loginName)) {
            query.like(UserEntity::getLoginName, loginName);
        }
        // 邮箱
        String email = dto.getEmail();
        if (CharSequenceUtil.isNotBlank(email)) {
            query.like(UserEntity::getEmail, email);
        }
        // 部门名称
        String departmentName = dto.getDepartmentName();
        if (CharSequenceUtil.isNotBlank(departmentName)) {
            List<DepartmentEntity> deptList = departmentService.list(
                    Wrappers.lambdaQuery(DepartmentEntity.class)
                            .like(DepartmentEntity::getName, departmentName));
            List<Integer> deptIdFilter = deptList.stream().map(IdEntity::getId).collect(Collectors.toList());
            if (CollUtil.isEmpty(deptIdFilter)) {
                query.eq(IdEntity::getId, -1);
            } else {
                query.in(UserEntity::getDepartmentId, deptIdFilter);
            }
        }
        // 角色名称
        String roleName = dto.getRoleName();
        if (CharSequenceUtil.isNotBlank(roleName)) {
            List<RoleEntity> roleList = roleService.list(
                    Wrappers.lambdaQuery(RoleEntity.class)
                            .like(RoleEntity::getRoleName, roleName));
            List<Integer> roleIdFilter = roleList.stream().map(IdEntity::getId).collect(Collectors.toList());
            List<Integer> roleUserIdFilter = CollUtil.isEmpty(roleIdFilter)
                    ? Collections.emptyList()
                    : userRoleService.list(Wrappers.lambdaQuery(RoleUserEntity.class)
                            .in(RoleUserEntity::getRoleId, roleIdFilter)).stream()
                            .map(RoleUserEntity::getUserId).distinct().collect(Collectors.toList());
            if (CollUtil.isEmpty(roleUserIdFilter)) {
                query.eq(IdEntity::getId, -1);
            } else {
                query.in(IdEntity::getId, roleUserIdFilter);
            }
        }
        // 更新人姓名
        String updatedByName = dto.getUpdatedByName();
        if (CharSequenceUtil.isNotBlank(updatedByName)) {
            List<UserEntity> updaterList = this.list(
                    Wrappers.lambdaQuery(UserEntity.class)
                            .like(UserEntity::getActualName, updatedByName));
            List<Integer> updaterIdFilter = updaterList.stream().map(IdEntity::getId).collect(Collectors.toList());
            if (CollUtil.isEmpty(updaterIdFilter)) {
                query.eq(IdEntity::getId, -1);
            } else {
                query.in(BaseEntity::getUpdatedBy, updaterIdFilter);
            }
        }
        // 创建/更新时间区间
        Date createdTimeStart = parseQueryDate(dto.getCreatedTimeStart());
        Date createdTimeEnd = parseQueryDate(dto.getCreatedTimeEnd());
        if (ObjectUtil.isNotNull(createdTimeStart) && ObjectUtil.isNotNull(createdTimeEnd)) {
            query.between(UserEntity::getCreatedTime, createdTimeStart, createdTimeEnd);
        }
        Date updatedTimeStart = parseQueryDate(dto.getUpdatedTimeStart());
        Date updatedTimeEnd = parseQueryDate(dto.getUpdatedTimeEnd());
        if (ObjectUtil.isNotNull(updatedTimeStart) && ObjectUtil.isNotNull(updatedTimeEnd)) {
            query.between(UserEntity::getUpdatedTime, updatedTimeStart, updatedTimeEnd);
        }

        String sortField = dto.getSortField();
        if (CharSequenceUtil.isNotBlank(sortField)) {
            query.orderBy(sortField.equals(LambdaUtil.getFieldName(UserEntity::getActualName)), dto.isAsc(), UserEntity::getActualName);
            query.orderBy(sortField.equals(LambdaUtil.getFieldName(UserEntity::getLoginName)), dto.isAsc(), UserEntity::getLoginName);
            query.orderBy(sortField.equals(LambdaUtil.getFieldName(UserEntity::getInactive)), dto.isAsc(), UserEntity::getInactive);
            query.orderBy(sortField.equals(LambdaUtil.getFieldName(UserEntity::getCreatedTime)), dto.isAsc(), UserEntity::getCreatedTime);
            query.orderBy(sortField.equals(LambdaUtil.getFieldName(UserEntity::getUpdatedTime)), dto.isAsc(), UserEntity::getUpdatedTime);
        } else {
            query.orderByDesc(ListUtil.of(RelEntity::getCreatedTime, RelEntity::getUpdatedTime));
        }
        return baseMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), query);
    }

    public Integer insert(UserEntity entity) {
        baseMapper.insert(entity);
        return entity.getId();
    }

    public UserEntity getEntity(String loginName) {
        LambdaQueryWrapper<UserEntity> query = Wrappers.lambdaQuery();
        query.eq(UserEntity::getLoginName, loginName);
        query.last(GlobalConstant.Database.SQL_LIMIT_1);
        List<UserEntity> list = list(query);
        if (list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    public boolean update(Integer id, boolean inactive) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setInactive(inactive);
        return this.update(entity);
    }

    public boolean update(Integer id, String password) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setLoginPwd(password);

        UserEntity userEntity = this.getById(id);
        String usedPassword = userEntity.getUsedPassword();
        List<String> passwordList = new ArrayList<>();
        if (CharSequenceUtil.isNotBlank(usedPassword)) {
            boolean isArray = JSON.isValidArray(usedPassword);
            if (isArray) {
                passwordList.addAll(JSON.parseArray(usedPassword, String.class));
                passwordList.add(password);
            }
        } else {
            passwordList.add(password);
        }
        entity.setUsedPassword(JSON.toJSONString(passwordList));
        entity.setLastPasswordModifiedDate(UserContextHolder.writable().getNow());
        return this.update(entity);
    }

    public Page<UserEntity> selectPageByRoleId(List<Integer> userIdList, RoleUserQueryDTO dto) {
        LambdaQueryWrapper<UserEntity> query = Wrappers.lambdaQuery();
        String keyword = dto.getKeyword();
        if (CharSequenceUtil.isNotBlank(keyword)) {
            query.and(i-> i.like(UserEntity::getLoginName, keyword)
                .or().like(UserEntity::getPhone, keyword)
            );
        }
        if (CollUtil.isNotEmpty(userIdList)) {
            query.in(IdEntity::getId, userIdList);
        }
        query.orderByDesc(ListUtil.of(RelEntity::getCreatedTime, RelEntity::getUpdatedTime));
        return baseMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), query);
    }

    @Override
    public List<UserEntity> like(String userName) {
        LambdaQueryWrapper<UserEntity> query = Wrappers.lambdaQuery();
        query.like(UserEntity::getActualName, userName);
        return baseMapper.selectList(query);
    }

    public boolean update(UserEntity entity) {
        return this.updateById(entity);
    }



    @Override
    public Map<String, String> getNameMapByLoginName(List<String> loginList) {
        if (CollUtil.isNotEmpty(loginList)) {
            List<UserEntity> list = this.list();
            if (CollUtil.isNotEmpty(list)) {
                return list.stream().filter(i -> loginList.contains(i.getLoginName()))
                    .collect(Collectors.toMap(UserEntity::getLoginName, UserEntity::getActualName));
            }
        }
        return Collections.emptyMap();
    }


    @Override
    public List<LabelValueVO<Integer, String>> getResponsibleList() {
        List<UserEntity> list = this.list();
        if (CollUtil.isNotEmpty(list)) {
            return list.stream()
                .map(i -> new LabelValueVO<>(i.getId(), i.getActualName()))
                .sorted(Comparator.comparing(LabelValueVO::getLabel))
                .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    @Override
    public List<Integer> getUserIdList(Integer departmentId) {
        List<Integer> childrenIdList = CollUtil.defaultIfEmpty(departmentService.getChildrenIdList(departmentId), new ArrayList<>());
        childrenIdList.add(departmentId);
        List<UserEntity> list = this.listByDeptList(childrenIdList);
        if (CollUtil.isNotEmpty(list)) {
            return list.stream().map(UserEntity::getId).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    @Override
    public Map<Integer, String> getMap(List<? extends BaseEntity<Integer>> list) {
        if (CollUtil.isNotEmpty(list)) {
            Set<Integer> createSet = list.stream().map(BaseEntity::getCreatedBy).collect(Collectors.toSet());
            Set<Integer> updateSet = list.stream().map(BaseEntity::getUpdatedBy).filter(ObjUtil::isNotNull).collect(Collectors.toSet());
            createSet.addAll(updateSet);
            return this.getNameMap(new ArrayList<>(createSet));
        }
        return Map.of();
    }

}
