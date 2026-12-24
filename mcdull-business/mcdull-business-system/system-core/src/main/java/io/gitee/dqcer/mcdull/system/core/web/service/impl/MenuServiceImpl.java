package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.lang.Pair;
import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.lang.func.LambdaUtil;
import cn.hutool.core.lang.tree.Tree;
import cn.hutool.core.lang.tree.TreeUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.*;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONWriter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import io.gitee.dqcer.mcdull.common.audit.Audit;
import io.gitee.dqcer.mcdull.common.excel.ExcelUtil;
import io.gitee.dqcer.mcdull.framework.base.constants.I18nConstants;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import io.gitee.dqcer.mcdull.framework.base.entity.IdEntity;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.help.LogHelp;
import io.gitee.dqcer.mcdull.framework.base.storage.IMutableUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.framework.base.vo.LabelValueVO;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;
import io.gitee.dqcer.mcdull.common.enums.InactiveEnum;
import io.gitee.dqcer.mcdull.framework.mysql.util.LogicCheckUtil;
import io.gitee.dqcer.mcdull.system.core.model.audit.MenuAudit;
import io.gitee.dqcer.mcdull.system.core.model.convert.MenuConvert;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuBaseDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuListDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.MenuUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.MenuEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.RoleEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.MenuTypeEnum;
import io.gitee.dqcer.mcdull.system.api.model.vo.RoleVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.*;
import io.gitee.dqcer.mcdull.system.core.web.mapper.MenuMapper;
import io.gitee.dqcer.mcdull.system.core.web.manager.ICommonManager;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import io.gitee.dqcer.mcdull.system.core.web.service.IMenuService;
import io.gitee.dqcer.mcdull.system.core.web.support.AuditActorProvider;
import io.gitee.dqcer.mcdull.system.core.web.service.IRoleMenuService;
import io.gitee.dqcer.mcdull.system.core.web.service.IRoleService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Menu ServiceImpl
 *
 * @author dqcer
 * @since 2024/7/25 9:57
 */

@Service
public class MenuServiceImpl
        extends BasicCurdServiceImpl<MenuMapper, MenuEntity> implements IMenuService {

    @Resource
    private IRoleMenuService roleMenuService;
    @Resource
    private IRoleService roleService;
    @Resource
    private ICommonManager commonManager;
    @Resource
    private IBizAuditService bizAuditService;

    @Override
    public Map<Integer, List<String>> getMenuCodeListMap(List<Integer> roleIdList) {
        if (CollUtil.isNotEmpty(roleIdList)) {
            Map<Integer, List<Integer>> menuListMap = roleMenuService.getMenuIdListMap(roleIdList);
            return this.menuCodeListMap(menuListMap);
        }
        return MapUtil.empty();
    }

    @Override
    public Map<Integer, List<MenuEntity>> getMenuListMap(List<Integer> roleIdList) {
        if (CollUtil.isNotEmpty(roleIdList)) {
            Map<Integer, List<Integer>> menuListMap = roleMenuService.getMenuIdListMap(roleIdList);
            return this.getMenuListMap(menuListMap);
        }
        return MapUtil.empty();
    }

    @Override
    public List<String> getAllCodeList() {
        return this.allCodeList();
    }

    @Override
    public List<MenuVO> list(MenuListDTO dto) {
        List<MenuVO> list = new ArrayList<>();
        List<MenuEntity> menuList = this.allAndButton();
        if (CollUtil.isNotEmpty(menuList)) {
            for (MenuEntity menu : menuList) {
                if (dto.getApplicationCode() != null && !dto.getApplicationCode().isEmpty()
                        && !dto.getApplicationCode().equals(menu.getApplicationCode())) {
                    continue;
                }
                if (dto.getInactive() != null && !dto.getInactive().equals(menu.getInactive())) {
                    continue;
                }
                if (dto.getName() != null && !dto.getName().isEmpty()
                        && !menu.getMenuName().contains(dto.getName())) {
                    continue;
                }
                MenuVO vo = MenuConvert.toVO(menu);
                list.add(vo);
            }
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void insert(MenuAddDTO dto) {
        Integer parentId = dto.getParentId();
        List<MenuEntity> childList = this.listByParentId(parentId);
        if (CollUtil.isNotEmpty(childList)) {
            boolean anyMatch = childList.stream().anyMatch(i -> i.getMenuName().equals(dto.getMenuName()));
            if (anyMatch) {
                throw new BusinessException(I18nConstants.NAME_DUPLICATED);
            }
        }
        MenuEntity menu = this.convertToEntity(dto);
        this.save(menu);
        bizAuditService.saveByAddEnum(AuditActorProvider.current(), AuditCatalogCode.SYSTEM_MENU,
                dto.getMenuName(), menu.getId(), this.buildAuditLog(menu));
    }

    private Audit buildAuditLog(MenuEntity menu) {
        MenuAudit audit = new MenuAudit();
        audit.setMenuName(menu.getMenuName());
        audit.setSort(menu.getSort());
        audit.setMenuTypeName(IEnum.getTextByCode(MenuTypeEnum.class, menu.getMenuType()));
        Integer parentId = menu.getParentId();
        if (ObjUtil.isNotNull(parentId)) {
            MenuEntity menuEntity = this.getById(parentId);
            if (ObjUtil.isNotNull(menuEntity)) {
                audit.setParentName(menuEntity.getMenuName());
            }
        }
        audit.setCode(menu.getCode());
        audit.setContextMenuId(this.convertContextMenuId(menu.getContextMenuId()));
        audit.setFrameFlag(BooleanUtil.toStringYesNo(menu.getFrameFlag()));
        audit.setFrameUrl(menu.getFrameUrl());
        audit.setCacheFlag(BooleanUtil.toStringYesNo(menu.getCacheFlag()));
        audit.setVisibleFlag(BooleanUtil.toStringYesNo(menu.getVisibleFlag()));
        return audit;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void update(MenuUpdateDTO dto) {
        Integer id = dto.getMenuId();
        MenuEntity entity = super.mustGet(id);
        MenuEntity oldEntity = ObjUtil.cloneByStream(entity);
        Integer parentId = dto.getParentId();
        List<MenuEntity> childList = this.listByParentId(parentId);
        if (CollUtil.isNotEmpty(childList)) {
            boolean anyMatch = childList.stream()
                    .anyMatch(i -> (!i.getId().equals(id)) && i.getMenuName().equals(dto.getMenuName()));
            if (anyMatch) {
                throw new BusinessException(I18nConstants.NAME_DUPLICATED);
            }
        }
        MenuEntity menu = this.setUpdateField(dto, entity);
        super.updateById(menu);
        bizAuditService.saveByUpdateEnum(AuditActorProvider.current(), AuditCatalogCode.SYSTEM_MENU,
                dto.getMenuName(), id, this.buildAuditLog(oldEntity), this.buildAuditLog(menu));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void delete(List<Integer> menuIdList) {
        List<MenuEntity> entityList = this.listByIds(menuIdList);
        if (entityList.size() != menuIdList.size()) {
            LogicCheckUtil.throwDataNotExistException(menuIdList);
        }
        super.removeByIds(menuIdList);
        for (MenuEntity entity : entityList) {
            bizAuditService.saveByDeleteEnum(AuditActorProvider.current(), AuditCatalogCode.SYSTEM_MENU,
                    entity.getMenuName(), entity.getId(), null);
        }
    }

    private MenuEntity setUpdateField(MenuUpdateDTO dto, MenuEntity menuEntity) {
        this.setCommonField(dto, menuEntity);
        return menuEntity;
    }

    private MenuEntity convertToEntity(MenuAddDTO dto) {
        MenuEntity menuEntity = new MenuEntity();
        this.setCommonField(dto, menuEntity);
        return menuEntity;

    }

    private void setCommonField(MenuBaseDTO dto, MenuEntity menuEntity) {
        menuEntity.setMenuName(dto.getMenuName());
        menuEntity.setApplicationCode(dto.getApplicationCode());
        menuEntity.setMenuType(dto.getMenuType());
        menuEntity.setParentId(dto.getParentId());
        menuEntity.setSort(dto.getSort());
        menuEntity.setPermsType(dto.getPermsType());
        menuEntity.setCode(dto.getCode());
        menuEntity.setContextMenuId(dto.getContextMenuId());
        menuEntity.setFrameFlag(dto.getFrameFlag());
        menuEntity.setFrameUrl(dto.getFrameUrl());
        menuEntity.setCacheFlag(dto.getCacheFlag());
        menuEntity.setVisibleFlag(dto.getVisibleFlag());
    }

    private List<Tree<Integer>> getTrees(List<MenuEntity> menuList) {
        return TreeUtil.build(menuList, 0,
                (menu, treeNode) -> {
                    treeNode.setId(menu.getId());
                    treeNode.setParentId(menu.getParentId());
                    treeNode.put("menuType", menu.getMenuType());
                    treeNode.put("contextMenuId", menu.getContextMenuId());
                    treeNode.put("applicationCode", menu.getApplicationCode());
                    treeNode.setName(menu.getMenuName());
        });
    }


    public List<MenuSimpleTreeVO> convertSimpleRouter(List<Tree<Integer>> treeList) {
        if (CollUtil.isEmpty(treeList)) {
            return Collections.emptyList();
        }
        List<MenuSimpleTreeVO> list = new ArrayList<>();
        for (Tree<Integer> tree : treeList) {
            MenuSimpleTreeVO vo = this.convertSimpleTree(tree);
            if (ObjUtil.isNotNull(vo)) {
                list.add(vo);
            }
        }
        return list;
    }

    private MenuSimpleTreeVO convertSimpleTree(Tree<Integer> tree) {
        if (ObjUtil.isNull(tree)) {
            return null;
        }
        MenuSimpleTreeVO routerVO = new MenuSimpleTreeVO();
        routerVO.setMenuId(Convert.toInt(tree.getId()));
        routerVO.setParentId(Convert.toInt(tree.getParentId()));
        routerVO.setMenuName(String.valueOf(tree.getName()));
        routerVO.setMenuType(Convert.toInt(tree.get("menuType")));
        routerVO.setContextMenuId(Convert.toInt(tree.get("contextMenuId")));
        List<Tree<Integer>> children = tree.getChildren();
        if (CollUtil.isNotEmpty(children)) {
            List<MenuSimpleTreeVO> childVOList = new ArrayList<>();

            for (Tree<Integer> childTree : children) {
                MenuSimpleTreeVO childVO = this.convertSimpleTree(childTree);
                if (ObjUtil.isNotNull(childVO)) {
                    childVOList.add(childVO);
                }
            }
            if (CollUtil.isNotEmpty(childVOList)) {
                routerVO.setChildren(childVOList);
            }
        }
        return routerVO;
    }


    @Override
    public List<MenuVO> getList(Integer userId, boolean administratorFlag) {
        Set<MenuVO> list = new HashSet<>();
        if (administratorFlag) {
            this.allList().forEach(menuEntity -> {
                MenuVO menuVO = MenuConvert.toVO(menuEntity);
                list.add(menuVO);
            });
            return new ArrayList<>(list);
        }
        Map<Integer, List<RoleEntity>> roleListMap = roleService.getRoleMap(ListUtil.of(userId));
        if (MapUtil.isNotEmpty(roleListMap)) {
            List<Integer> roleIdList = roleListMap.values().stream()
                    .flatMap(roleList -> roleList.stream().map(IdEntity::getId)).collect(Collectors.toList());
            Map<Integer, List<MenuEntity>> menuListMap = this.getMenuListMap(roleIdList);
            if (MapUtil.isNotEmpty(menuListMap)) {
                for (Map.Entry<Integer, List<MenuEntity>> entry : menuListMap.entrySet()) {
                    List<MenuEntity> menuList = entry.getValue();
                    if (CollUtil.isNotEmpty(menuList)) {
                        for (MenuEntity menuEntity : menuList) {
                            MenuVO menuVO = MenuConvert.toVO(menuEntity);
                            list.add(menuVO);
                        }
                    }
                }
            }
        }

        return new ArrayList<>(list);
    }

    @Override
    public List<MenuVO> getListByRole(Integer roleId, boolean administratorFlag) {
        if (administratorFlag) {
            return this.getList(null, true);
        }
        if (roleId == null) {
            return Collections.emptyList();
        }
        Map<Integer, List<Integer>> menuIdListMap = roleMenuService.getMenuIdListMap(ListUtil.of(roleId));
        if (MapUtil.isEmpty(menuIdListMap)) {
            return Collections.emptyList();
        }
        List<MenuEntity> grantedList = this.getMenuList(menuIdListMap);
        if (CollUtil.isEmpty(grantedList)) {
            return Collections.emptyList();
        }
        // 角色通常只授权到页面/按钮，父级目录不在授权列表中；
        // 需要补齐祖先节点，否则前端构建菜单树时找不到 parentId=0 的顶级目录，切换角色后菜单为空。
        Map<Integer, MenuEntity> allMenuMap = this.allList().stream()
                .collect(Collectors.toMap(MenuEntity::getId, Function.identity(), (a, b) -> a));
        Map<Integer, MenuEntity> resultMap = new LinkedHashMap<>();
        for (MenuEntity menu : grantedList) {
            Integer currentId = menu.getId();
            while (currentId != null && allMenuMap.containsKey(currentId) && !resultMap.containsKey(currentId)) {
                MenuEntity current = allMenuMap.get(currentId);
                resultMap.put(currentId, current);
                currentId = current.getParentId();
            }
        }
        return resultMap.values().stream().map(MenuConvert::toVO).collect(Collectors.toList());
    }

    @Override
    public RoleMenuTreeVO getTreeRoleId(Integer roleId) {
        RoleVO vo = roleService.get(roleId);
        if (ObjUtil.isNotNull(vo)) {
            RoleMenuTreeVO treeVO = new RoleMenuTreeVO();
            treeVO.setRoleId(Convert.toInt(roleId));
            List<MenuEntity> entityList = this.allList();
            if (CollUtil.isNotEmpty(entityList)) {
                List<Tree<Integer>> integerTree = this.getTrees(entityList);
                List<MenuSimpleTreeVO> menuList = this.convertSimpleRouter(integerTree);
                treeVO.setMenuTreeList(menuList);
            }
            Map<Integer, List<Integer>> menuIdListMap = roleMenuService.getMenuIdListMap(ListUtil.of(roleId));
            if (MapUtil.isNotEmpty(menuIdListMap)) {
                List<Integer> mendIdList = menuIdListMap.get(roleId);
                if (CollUtil.isNotEmpty(mendIdList)) {
                    List<Integer> idList = mendIdList.stream().map(Convert::toInt).collect(Collectors.toList());
                    treeVO.setSelectedMenuId(idList);
                }
            }
            return treeVO;
        }

        return null;
    }

//    @Cacheable(cacheNames = CacheConstants.BUSINESS_CACHE, key = "#onlyMenu")
    @Override
    public List<MenuTreeVO> queryMenuTree(Boolean onlyMenu) {
        return this.queryMenuTree(onlyMenu, null);
    }

    @Override
    public List<MenuTreeVO> queryMenuTree(Boolean onlyMenu, String applicationCode) {
        List<MenuEntity> list = this.listOnlyMenu(onlyMenu, applicationCode);
        List<Tree<Integer>> integerTree = this.getTrees(list);
        return this.convertMenuTreeVO(integerTree);
    }

    @Override
    public boolean exportData(MenuListDTO dto) {
        List<MenuVO> voList = CollUtil.emptyIfNull(this.list(dto));
        commonManager.exportExcel(voList, StrUtil.EMPTY, this.getTitleList());
        return true;
    }

    private List<Pair<String, Func1<MenuVO, ?>>> getTitleList() {
        List<Pair<String, Func1<MenuVO, ?>>> list = new ArrayList<>();
        list.add(Pair.of("ID", MenuVO::getMenuId));
        list.add(Pair.of("菜单名称", MenuVO::getMenuName));
        list.add(Pair.of("归属应用", MenuVO::getApplicationCode));
        list.add(Pair.of("菜单类型", MenuVO::getMenuType));
        list.add(Pair.of("父级", MenuVO::getParentId));
        list.add(Pair.of("排序", MenuVO::getSort));
        list.add(Pair.of("权限类型", MenuVO::getPermsType));
        list.add(Pair.of("api权限", MenuVO::getCode));
        list.add(Pair.of("是否为上下文菜单", MenuVO::getContextMenuId));
        list.add(Pair.of("是否为frame", MenuVO::getFrameFlag));
        list.add(Pair.of("frame地址", MenuVO::getFrameUrl));
        list.add(Pair.of("是否缓存", MenuVO::getCacheFlag));
        list.add(Pair.of("是否可见", MenuVO::getVisibleFlag));
        list.add(Pair.of("更新时间", MenuVO::getUpdatedTime));
        list.add(Pair.of("创建时间", MenuVO::getCreatedTime));
        return list;
    }

    @Override
    public List<LabelValueVO<String, String>> getDropdownOptions() {
        return this.getDropdownOptions(null);
    }

    @Override
    public List<LabelValueVO<String, String>> getDropdownOptions(String applicationCode) {
        List<MenuEntity> listAll = this.listAll().stream()
                .filter(menu -> StrUtil.isBlank(applicationCode) || applicationCode.equals(menu.getApplicationCode()))
                .collect(Collectors.toList());
        return this.getNameCodeList(listAll);
    }

    private List<String> getMenuNameByPermissionCode(String permissionCode) {
        if (StrUtil.isNotBlank(permissionCode)) {
            List<String> nameList = new ArrayList<>();
            List<MenuEntity> all = this.all();
            MenuEntity permissionEntity = all.stream()
                    .filter(menuEntity -> StrUtil.equals(permissionCode, menuEntity.getCode())).findFirst().orElse(null);
            if (ObjUtil.isNotNull(permissionEntity)) {
                this.searchMenuName(all, permissionEntity.getParentId(), nameList);
                return CollUtil.reverse(nameList);
            }
        }
        return Collections.emptyList();
    }

    @Override
    public List<String> getCurrentMenuName() {
        IMutableUserSession session = UserContextHolder.writable();
        String permissionCode = session.getPermissionCode();
        if (StrUtil.isBlank(permissionCode)) {
            throw new BusinessException(I18nConstants.MISSING_PARAMETER);
        }
        List<String> menuNameList = this.getMenuNameByPermissionCode(permissionCode);
        if (CollUtil.isEmpty(menuNameList)) {
            LogHelp.error(logger, "menuName is not exist. permissionCode: {}", permissionCode);
            throw new BusinessException(I18nConstants.DATA_NOT_EXIST);
        }
        return menuNameList;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Boolean importMenu(MultipartFile file) throws IOException {
        List<MenuEntity> list = new ArrayList<>();
        ExcelUtil.readExcel(file.getInputStream(), () -> new AnalysisEventListener<Object>() {
            @Override
            public void invoke(Object o, AnalysisContext analysisContext) {
                List<Pair<String, Func1<MenuVO, ?>>> titleList = getTitleList();
                JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(o, JSONWriter.Feature.WriteNonStringKeyAsString));
                MenuEntity entity = new MenuEntity();
                for (Map.Entry<String, Object> entry : jsonObject.entrySet()) {
                    String key = entry.getKey();
                    Pair<String, Func1<MenuVO, ?>> pari = titleList.get(Convert.toInt(key));
                    if (pari != null) {
                        String fieldName = LambdaUtil.getFieldName(pari.getValue());
                        Object value = entry.getValue();
                        if (!StrUtil.equalsIgnoreCase(fieldName, "menuId")) {
                            ReflectUtil.setFieldValue(entity, fieldName, value);
                        } else {
                            entity.setId(Convert.toInt(value));
                        }
                    }
                }
                list.add(entity);
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext analysisContext) {

            }
        });
        List<MenuEntity> menuList = this.allAndButton();
        List<Integer> importIdList = list.stream().map(IdEntity::getId).collect(Collectors.toList());
        List<Integer> dbIdList = menuList.stream().map(IdEntity::getId).collect(Collectors.toList());

        List<Integer> deleteIdList = dbIdList.stream().filter(i -> !importIdList.contains(i)).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(deleteIdList)) {
            super.removeByIds(deleteIdList);
        }
        List<Integer> insertIdList = importIdList.stream().filter(i -> !dbIdList.contains(i)).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(insertIdList)) {
            for (MenuEntity entity : list) {
                if (insertIdList.contains(entity.getId())) {
                    this.save(entity);
                }
            }
        }
        // 交集
        Collection<Integer> intersection = CollUtil.intersection(importIdList, dbIdList);
        if (CollUtil.isNotEmpty(intersection)) {
            for (MenuEntity entity : menuList) {
                if (intersection.contains(entity.getId())) {
                    MenuEntity newEntity = list.stream().filter(i -> i.getId().equals(entity.getId())).findFirst().orElse(null);
                    if (ObjUtil.isNotNull(newEntity)) {
                        entity.setMenuName(newEntity.getMenuName());
                        entity.setMenuType(newEntity.getMenuType());
                        entity.setParentId(newEntity.getParentId());
                        entity.setSort(newEntity.getSort());
                        entity.setPermsType(newEntity.getPermsType());
                        entity.setCode(newEntity.getCode());
                        entity.setContextMenuId(newEntity.getContextMenuId());
                        entity.setFrameFlag(newEntity.getFrameFlag());
                        entity.setFrameUrl(newEntity.getFrameUrl());
                        entity.setCacheFlag(newEntity.getCacheFlag());
                        entity.setVisibleFlag(newEntity.getVisibleFlag());
                        super.updateById(entity);
                    }
                }
            }
        }
        return true;
    }

    private void searchMenuName(List<MenuEntity> all, Integer id, List<String> nameList) {
        MenuEntity menu = all.stream().
                filter(menuEntity -> ObjUtil.equal(id, menuEntity.getId())).findFirst().orElse(null);
        if (ObjUtil.isNotNull(menu)) {
//            if (ObjUtil.equal(MenuTypeEnum.MENU.getCode(), menu.getMenuType())) {
                nameList.add(menu.getMenuName());
//            }
            this.searchMenuName(all, menu.getParentId(), nameList);
        }
    }

    public List<MenuTreeVO> convertMenuTreeVO(List<Tree<Integer>> treeList) {
        if (CollUtil.isEmpty(treeList)) {
            return Collections.emptyList();
        }
        List<MenuTreeVO> list = new ArrayList<>();
        for (Tree<Integer> tree : treeList) {
            MenuTreeVO vo = this.convertTreeVO(tree);
            if (ObjUtil.isNotNull(vo)) {
                list.add(vo);
            }
        }
        return list;
    }

    private MenuTreeVO convertTreeVO(Tree<Integer> tree) {
        if (ObjUtil.isNull(tree)) {
            return null;
        }
        MenuTreeVO routerVO = new MenuTreeVO();
        List<Tree<Integer>> children = this.getChildren(tree, routerVO);
        if (CollUtil.isNotEmpty(children)) {
            List<MenuTreeVO> childVOList = new ArrayList<>();
            for (Tree<Integer> childTree : children) {
                MenuTreeVO childVO = this.convertTreeVO(childTree);
                if (ObjUtil.isNotNull(childVO)) {
                    childVOList.add(childVO);
                }
            }
            if (CollUtil.isNotEmpty(childVOList)) {
                routerVO.setChildren(childVOList);
            }
        }
        return routerVO;
    }

    private List<Tree<Integer>> getChildren(Tree<Integer> tree, MenuTreeVO routerVO) {
        routerVO.setMenuId(Convert.toInt(tree.getId(), 0));
        routerVO.setParentId(Convert.toInt(tree.getParentId()));
        routerVO.setMenuName(String.valueOf(tree.getName()));
        routerVO.setMenuType(Convert.toInt(tree.get("menuType")));
        routerVO.setContextMenuId(Convert.toInt(tree.get("contextMenuId")));
        routerVO.setApplicationCode(Convert.toStr(tree.get("applicationCode")));
        return tree.getChildren();
    }

    private String convertContextMenuId(Integer menuId) {
        if (ObjUtil.isNull(menuId)) {
            return StrUtil.EMPTY;
        }
        return menuId.toString();
    }



    public List<String> allCodeList() {
        List<MenuEntity> list = this.allList();
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyList();
        }
        return list.stream().map(MenuEntity::getCode).collect(Collectors.toList());
    }

    public List<MenuEntity> allList() {
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        query.eq(BaseEntity::getInactive, InactiveEnum.FALSE.getCode());
        return baseMapper.selectList(query);
    }

    public Map<Integer, List<String>> menuCodeListMap(Map<Integer, List<Integer>> menuListMap) {
        Map<Integer, List<String>> resultMap = new HashMap<>(menuListMap.size());
        if (MapUtil.isEmpty(menuListMap)) {
            return resultMap;
        }

        List<MenuEntity> grantedList = this.getMenuList(menuListMap);
        Map<Integer, MenuEntity> grantedMap = grantedList.stream()
            .filter(i -> CharSequenceUtil.isNotBlank(i.getCode()))
            .collect(Collectors.toMap(IdEntity::getId, Function.identity(), (o1, o2) -> o1));
        Map<Integer, List<MenuEntity>> childMap = this.getMenuListMap(menuListMap);

        for (Map.Entry<Integer, List<Integer>> entry : menuListMap.entrySet()) {
            Set<String> codeSet = new LinkedHashSet<>();
            if (CollUtil.isNotEmpty(entry.getValue())) {
                for (Integer menuId : entry.getValue()) {
                    MenuEntity menu = grantedMap.get(menuId);
                    if (ObjectUtil.isNotNull(menu)) {
                        codeSet.add(menu.getCode());
                    }
                }
            }
            for (MenuEntity menu : childMap.getOrDefault(entry.getKey(), Collections.emptyList())) {
                if (CharSequenceUtil.isNotBlank(menu.getCode())) {
                    codeSet.add(menu.getCode());
                }
            }
            resultMap.put(entry.getKey(), new ArrayList<>(codeSet));
        }
        return resultMap;
    }

    public List<MenuEntity> list(Collection<Integer> collection) {
        if (CollUtil.isEmpty(collection)) {
            return Collections.emptyList();
        }
        return this.list(collection, false);
    }

    public List<MenuEntity> all() {
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        query.eq(BaseEntity::getInactive, InactiveEnum.FALSE.getCode());
        query.orderByAsc(ListUtil.of(MenuEntity::getParentId, MenuEntity::getSort));
        return baseMapper.selectList(query);
    }

    private List<MenuEntity> list(Collection<Integer> idList, boolean isAll) {
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        query.eq(BaseEntity::getInactive, InactiveEnum.FALSE.getCode());
        query.in(MenuEntity::getMenuType, ListUtil.of(MenuTypeEnum.MENU.getCode(), MenuTypeEnum.POINTS.getCode()));
        if (!isAll) {
            query.in(IdEntity::getId, idList);
        }
        query.orderByAsc(ListUtil.of(MenuEntity::getParentId, MenuEntity::getSort));
        return baseMapper.selectList(query);
    }

    public List<MenuEntity> allAndButton() {
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        query.eq(BaseEntity::getInactive, InactiveEnum.FALSE.getCode());
        query.orderByAsc(ListUtil.of(MenuEntity::getParentId, MenuEntity::getSort));
        return baseMapper.selectList(query);
    }

    public List<MenuEntity> listByParentId(Integer parentId) {
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        query.eq(MenuEntity::getParentId, parentId);
        return baseMapper.selectList(query);
    }

    public boolean delete(Integer id, String reason) {
        return this.removeById(id);
    }

    public Map<Integer, List<MenuEntity>> getMenuListMap(Map<Integer, List<Integer>> menuListMap) {
        if (MapUtil.isNotEmpty(menuListMap)) {
            List<MenuEntity> list = this.getMenuList(menuListMap);
            if (CollUtil.isNotEmpty(list)) {
                Map<Integer, List<MenuEntity>> map = list.stream()
                    .collect(Collectors.groupingBy(MenuEntity::getParentId));
                for (Map.Entry<Integer, List<Integer>> entry : menuListMap.entrySet()) {
                    List<Integer> menuIdList = entry.getValue();
                    List<MenuEntity> menuList = new ArrayList<>();
                    if (CollUtil.isNotEmpty(menuIdList)) {
                        for (Integer menuId : menuIdList) {
                            List<MenuEntity> menu = map.get(menuId);
                            if (CollUtil.isNotEmpty(menu)) {
                                menuList.addAll(menu);
                            }
                        }
                    }
                    map.put(entry.getKey(), menuList);
                }
                return map;
            }
        }
        return Collections.emptyMap();
    }

    public List<MenuEntity> listOnlyMenu(Boolean onlyMenu) {
        return this.listOnlyMenu(onlyMenu, null);
    }

    public List<MenuEntity> listOnlyMenu(Boolean onlyMenu, String applicationCode) {
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        if (BooleanUtil.isTrue(onlyMenu)) {
            query.in(MenuEntity::getMenuType,
                ListUtil.of(MenuTypeEnum.MENU.getCode(), MenuTypeEnum.CATALOG.getCode()));
        }
        if (StrUtil.isNotBlank(applicationCode)) {
            query.eq(MenuEntity::getApplicationCode, applicationCode);
        }
        query.eq(BaseEntity::getInactive, false);
        return baseMapper.selectList(query);
    }

    private List<MenuEntity> getMenuList(Map<Integer, List<Integer>> menuListMap) {
        Set<Integer> idList = menuListMap.values().stream()
            .flatMap(Collection::stream)
            .collect(Collectors.toSet());
        LambdaQueryWrapper<MenuEntity> query = Wrappers.lambdaQuery();
        query.eq(BaseEntity::getInactive, InactiveEnum.FALSE.getCode());
        query.in(MenuEntity::getId, idList);
        return baseMapper.selectList(query);
    }


    @Override
    public List<MenuEntity> listAll() {
        return this.list();
    }

    @Override
    public List<LabelValueVO<String, String>> getNameCodeList() {
        return this.getNameCodeList(this.listAll());
    }

    private List<LabelValueVO<String, String>> getNameCodeList(List<MenuEntity> listAll) {
        List<LabelValueVO<String, String>> list = new ArrayList<>();
        Map<String, MenuEntity> collect = listAll.stream()
            .filter(menuEntity -> CharSequenceUtil.isNotBlank(menuEntity.getCode()))
            .collect(Collectors.toMap(MenuEntity::getCode, Function.identity(), (o1, o2) -> o1));
        for (Map.Entry<String, MenuEntity> entry : collect.entrySet()) {
            MenuEntity menuEntity = entry.getValue();
            if (CharSequenceUtil.isNotBlank(menuEntity.getCode())) {
                List<String> rootName = this.getRootName(listAll, menuEntity.getParentId());
                if (CollUtil.isNotEmpty(rootName)) {
                    StringBuilder builder = new StringBuilder();
                    for (String s : rootName) {
                        builder.append(s).append("/");
                    }
                    builder.append(menuEntity.getMenuName());
                    LabelValueVO<String, String> labelValueVO = new LabelValueVO<>(entry.getKey(), builder.toString());
                    list.add(labelValueVO);
                }
            }
        }
        return list;
    }

    public List<String> getRootName(List<MenuEntity> list, Integer id) {
        if (ObjectUtil.isNotNull(id)) {
            MenuEntity menuEntity = list.stream().filter(item -> ObjectUtil.equal(item.getId(), id)).findFirst().orElse(null);
            if (ObjectUtil.isNotNull(menuEntity)) {
                List<String> arrayList = new ArrayList<>();
                arrayList.add(menuEntity.getMenuName());
                List<String> l = this.getRootName(list, menuEntity.getParentId());
                if (CollUtil.isNotEmpty(l)) {
                    arrayList.addAll(l);
                }
                return arrayList;
            }
        }
        return Collections.emptyList();
    }

}
