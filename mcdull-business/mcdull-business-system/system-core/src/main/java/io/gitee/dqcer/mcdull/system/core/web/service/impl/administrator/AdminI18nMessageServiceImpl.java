package io.gitee.dqcer.mcdull.system.core.web.service.impl.administrator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.framework.mysql.util.LogicCheckUtil;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import io.gitee.dqcer.mcdull.system.core.config.constants.CacheConstants;
import io.gitee.dqcer.mcdull.system.core.model.audit.administrator.AdminI18nAudit;
import io.gitee.dqcer.mcdull.system.core.model.convert.administrator.AdminI18nConvert;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nImportConfirmDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nImportItemDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.administrator.I18nMessageSaveDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminI18nLanguageEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.administrator.AdminI18nMessageEntity;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nImportItemVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nImportPreviewVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.administrator.I18nMessageVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminI18nLanguageMapper;
import io.gitee.dqcer.mcdull.system.core.web.mapper.administrator.AdminI18nMessageMapper;
import io.gitee.dqcer.mcdull.system.api.constants.AuditCatalogCode;
import io.gitee.dqcer.mcdull.system.core.web.service.IBizAuditService;
import io.gitee.dqcer.mcdull.system.core.web.support.AuditActorProvider;
import io.gitee.dqcer.mcdull.system.core.web.service.administrator.IAdminI18nMessageService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
public class AdminI18nMessageServiceImpl
        extends BasicCurdServiceImpl<AdminI18nMessageMapper, AdminI18nMessageEntity>
        implements IAdminI18nMessageService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final List<String> VALID_SCOPES = Arrays.asList("frontend", "backend", "framework");
    private static final List<String> BUNDLE_SCOPES = Arrays.asList("frontend", "backend", "framework");
    private static final String ACTION_ADD = "ADD";
    private static final String ACTION_UPDATE = "UPDATE";
    private static final String ACTION_SAME = "SAME";
    private static final String ACTION_INVALID = "INVALID";
    private static final Pattern UNICODE_PATTERN = Pattern.compile("\\\\u([0-9a-fA-F]{4})");
    private static final Pattern KEY_PATTERN = Pattern.compile("^[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+$");

    @Resource
    private IBizAuditService bizAuditService;

    @Resource
    private ICache iCache;

    @Resource
    private AdminI18nLanguageMapper languageMapper;

    @Transactional(readOnly = true)
    @Override
    public PagedVO<I18nMessageVO> queryPage(I18nMessageQueryDTO dto) {
        LambdaQueryWrapper<AdminI18nMessageEntity> query = Wrappers.lambdaQuery();
        if (StringUtils.hasText(dto.getScope())) {
            query.eq(AdminI18nMessageEntity::getScope, dto.getScope());
        }
        if (StringUtils.hasText(dto.getApplicationCode())) {
            query.eq(AdminI18nMessageEntity::getApplicationCode, dto.getApplicationCode());
        }
        if (StringUtils.hasText(dto.getLanguageCode())) {
            query.like(AdminI18nMessageEntity::getMessageJson, dto.getLanguageCode());
        }
        if (dto.getPublish() != null) {
            query.eq(AdminI18nMessageEntity::getPublish, dto.getPublish());
        }
        String keyword = dto.getSearchWord();
        if (StringUtils.hasText(keyword)) {
            query.and(item -> item.like(AdminI18nMessageEntity::getKeyCode, keyword)
                    .or().like(AdminI18nMessageEntity::getMessageJson, keyword));
        }
        if (StringUtils.hasText(dto.getTranslationText())) {
            query.like(AdminI18nMessageEntity::getMessageJson, dto.getTranslationText());
        }
        query.orderByDesc(AdminI18nMessageEntity::getCreatedTime);
        Page<AdminI18nMessageEntity> page = baseMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), query);
        List<I18nMessageVO> list = page.getRecords().stream().map(AdminI18nConvert::toVO).collect(Collectors.toList());
        return PageUtil.toPage(list, page);
    }

    @Override
    public Map<String, String> getBundle(String scope, String languageCode) {
        if (!StringUtils.hasText(scope) || !StringUtils.hasText(languageCode)) {
            return Collections.emptyMap();
        }
        String cacheKey = CacheConstants.I18N_BUNDLE_PREFIX + scope + ":" + languageCode;
        Map<String, String> bundle = iCache.getOrSetPrefixed(cacheKey, Map.class, () -> loadBundle(scope, languageCode),
                CacheConstants.I18N_BUNDLE_EXPIRE);
        return bundle == null ? Collections.emptyMap() : bundle;
    }

    private Map<String, String> loadBundle(String scope, String languageCode) {
        LambdaQueryWrapper<AdminI18nMessageEntity> query = Wrappers.lambdaQuery();
        query.eq(AdminI18nMessageEntity::getScope, scope)
                .eq(AdminI18nMessageEntity::getPublish, true)
                .eq(AdminI18nMessageEntity::getInactive, false);
        List<AdminI18nMessageEntity> list = baseMapper.selectList(query);
        Map<String, String> result = new LinkedHashMap<>();
        for (AdminI18nMessageEntity entity : list) {
            JsonNode json;
            try {
                json = OBJECT_MAPPER.readTree(entity.getMessageJson());
            } catch (Exception e) {
                continue;
            }
            if (json == null || !json.isObject()) {
                continue;
            }
            JsonNode textNode = json.get(languageCode);
            if (textNode != null && textNode.isTextual()) {
                result.put(entity.getKeyCode(), textNode.asText());
            }
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void save(I18nMessageSaveDTO dto) {
        if (!VALID_SCOPES.contains(dto.getScope())) {
            throw new IllegalArgumentException("scope 只能是 frontend/backend/framework");
        }
        if (!StringUtils.hasText(dto.getApplicationCode())) {
            throw new IllegalArgumentException("系统不能为空");
        }
        if (!KEY_PATTERN.matcher(dto.getKeyCode()).matches()) {
            throw new IllegalArgumentException("key_code 必须使用小写点分格式，例如 administrator.i18n.manage.save");
        }
        JsonNode json;
        try {
            json = OBJECT_MAPPER.readTree(dto.getMessageJson());
        } catch (Exception e) {
            throw new IllegalArgumentException("messageJson 不是合法 JSON", e);
        }
        if (json == null || !json.isObject() || json.size() == 0) {
            throw new IllegalArgumentException("messageJson 必须是非空 JSON 对象");
        }
        List<AdminI18nLanguageEntity> languages = languageMapper.selectList(null);
        Set<String> languageCodes = languages.stream().map(AdminI18nLanguageEntity::getLanguageCode).collect(Collectors.toSet());
        Iterator<String> fieldNames = json.fieldNames();
        while (fieldNames.hasNext()) {
            String languageKey = fieldNames.next();
            if (!languageCodes.contains(languageKey)) {
                throw new IllegalArgumentException("未识别的语言代码: " + languageKey);
            }
            JsonNode textNode = json.get(languageKey);
            if (textNode != null && !textNode.isNull() && !textNode.isTextual()) {
                throw new IllegalArgumentException("语言 " + languageKey + " 的文案必须是字符串");
            }
        }
        String defaultCode = languages.stream()
                .filter(item -> Boolean.TRUE.equals(item.getIsDefault()))
                .map(AdminI18nLanguageEntity::getLanguageCode)
                .findFirst().orElse(null);
        if (defaultCode == null) {
            throw new IllegalArgumentException("请先设置默认语言");
        }
        JsonNode defaultTextNode = json.get(defaultCode);
        if (defaultTextNode == null || !defaultTextNode.isTextual() || defaultTextNode.asText().isEmpty()) {
            throw new IllegalArgumentException("默认语言 " + defaultCode + " 的文案不能为空");
        }

        Integer id = dto.getId();
        String keyCode = dto.getKeyCode();
        LambdaQueryWrapper<AdminI18nMessageEntity> exists = Wrappers.lambdaQuery();
        exists.eq(AdminI18nMessageEntity::getScope, dto.getScope())
                .eq(AdminI18nMessageEntity::getApplicationCode, dto.getApplicationCode())
                .eq(AdminI18nMessageEntity::getKeyCode, keyCode);
        if (id != null) {
            exists.ne(AdminI18nMessageEntity::getId, id);
        }
        if (baseMapper.selectCount(exists) > 0) {
            throw new IllegalArgumentException("同一范围内 key_code 已存在");
        }

        AdminI18nMessageEntity entity = AdminI18nConvert.toEntity(dto);
        AdminI18nAudit oldAudit = id == null ? null : buildAudit(baseMapper.selectById(id));
        if (id == null) {
            baseMapper.insert(entity);
            bizAuditService.saveByAddEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                    keyCode, entity.getId(), buildAudit(entity));
        } else {
            baseMapper.updateById(entity);
            bizAuditService.saveByUpdateEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                    keyCode, id, oldAudit, buildAudit(entity));
        }
        cleanCache();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void delete(List<Integer> idList) {
        List<AdminI18nMessageEntity> list = baseMapper.selectBatchIds(idList);
        if (CollectionUtils.isEmpty(list) || list.size() != idList.size()) {
            LogicCheckUtil.throwDataNotExistException(idList);
        }
        baseMapper.deleteBatchIds(idList);
        list.forEach(entity -> bizAuditService.saveByDeleteEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                entity.getKeyCode(), entity.getId(), null));
        cleanCache();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void publish(List<Integer> idList, Boolean publish) {
        if (CollectionUtils.isEmpty(idList)) {
            return;
        }
        List<AdminI18nMessageEntity> list = baseMapper.selectBatchIds(idList);
        if (CollectionUtils.isEmpty(list) || list.size() != idList.size()) {
            LogicCheckUtil.throwDataNotExistException(idList);
        }
        LambdaUpdateWrapper<AdminI18nMessageEntity> update = Wrappers.lambdaUpdate();
        update.set(AdminI18nMessageEntity::getPublish, Boolean.TRUE.equals(publish));
        update.in(AdminI18nMessageEntity::getId, idList);
        baseMapper.update(null, update);
        list.forEach(entity -> {
            AdminI18nAudit oldAudit = buildAudit(entity);
            AdminI18nMessageEntity changed = new AdminI18nMessageEntity();
            changed.setPublish(Boolean.TRUE.equals(publish));
            changed.setScope(entity.getScope());
            changed.setApplicationCode(entity.getApplicationCode());
            changed.setKeyCode(entity.getKeyCode());
            changed.setMessageJson(entity.getMessageJson());
            bizAuditService.saveByUpdateEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                    entity.getKeyCode(), entity.getId(), oldAudit, buildAudit(changed));
        });
        cleanCache();
    }

    @Override
    public void cleanCache() {
        List<AdminI18nLanguageEntity> languages = languageMapper.selectList(null);
        List<String> keys = new ArrayList<>();
        for (AdminI18nLanguageEntity language : languages) {
            for (String scope : BUNDLE_SCOPES) {
                keys.add(CacheConstants.I18N_BUNDLE_PREFIX + scope + ":" + language.getLanguageCode());
            }
        }
        if (!keys.isEmpty()) {
            iCache.evictPrefixed(keys.toArray(new String[0]));
        }
    }

    @Override
    public I18nImportPreviewVO previewFrontend(String applicationCode, String languageCode, byte[] content) {
        if (!StringUtils.hasText(applicationCode) || !StringUtils.hasText(languageCode)) {
            throw new IllegalArgumentException("系统和语言不能为空");
        }
        if (!loadLanguageCodes().contains(languageCode)) {
            throw new IllegalArgumentException("未识别的语言代码: " + languageCode);
        }
        JsonNode root = readJson(content);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("前端 JSON 必须是对象");
        }
        Map<String, JsonNode> flat = new LinkedHashMap<>();
        flatten(root, "", flat);
        List<I18nImportItemDTO> items = new ArrayList<>();
        flat.forEach((path, node) -> {
            String keyCode = applicationCode + "." + path;
            I18nImportItemDTO item = new I18nImportItemDTO();
            item.setScope("frontend");
            item.setApplicationCode(applicationCode);
            item.setKeyCode(keyCode);
            item.setMessageJson(mergeTranslation("frontend", applicationCode, keyCode, languageCode, node));
            item.setPublish(true);
            item.setInactive(false);
            items.add(item);
        });
        return buildPreview(items, nextBatchNo());
    }

    @Override
    public I18nImportPreviewVO previewBackend(String applicationCode, String fileName, byte[] content) {
        if (!StringUtils.hasText(applicationCode)) {
            throw new IllegalArgumentException("系统不能为空");
        }
        String lowerName = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        String languageCode;
        if (lowerName.contains("en_us")) {
            languageCode = "en_US";
        } else if (lowerName.contains("zh_cn")) {
            languageCode = "zh_CN";
        } else {
            throw new IllegalArgumentException("properties 文件名必须包含 zh_CN 或 en_US");
        }
        String scope = lowerName.contains("framework") ? "framework" : "backend";
        Map<String, String> properties = parseProperties(new String(content, StandardCharsets.UTF_8));
        List<I18nImportItemDTO> items = new ArrayList<>();
        properties.forEach((keyCode, text) -> {
            I18nImportItemDTO item = new I18nImportItemDTO();
            item.setScope(scope);
            item.setApplicationCode(applicationCode);
            item.setKeyCode(keyCode);
            ObjectNode node = OBJECT_MAPPER.createObjectNode();
            node.put(languageCode, text);
            item.setMessageJson(mergeJson(scope, applicationCode, keyCode, node));
            item.setPublish(true);
            item.setInactive(false);
            items.add(item);
        });
        return buildPreview(items, nextBatchNo());
    }

    @Override
    public I18nImportPreviewVO previewZip(byte[] content) {
        Map<String, byte[]> entries = readZip(content);
        byte[] data = entries.get("data.json");
        if (data == null) {
            throw new IllegalArgumentException("zip 中缺少 data.json");
        }
        JsonNode array = readJson(data);
        if (array == null || !array.isArray()) {
            throw new IllegalArgumentException("data.json 必须是数组");
        }
        List<I18nImportItemDTO> items = new ArrayList<>();
        for (JsonNode node : array) {
            try {
                I18nImportItemDTO item = OBJECT_MAPPER.treeToValue(node, I18nImportItemDTO.class);
                items.add(item);
            } catch (Exception e) {
                I18nImportItemDTO item = new I18nImportItemDTO();
                item.setMessageJson(node.toString());
                item.setMessage("无法解析的导入项");
                items.add(item);
            }
        }
        return buildPreview(items, nextBatchNo());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public I18nImportPreviewVO confirmImport(I18nImportConfirmDTO dto) {
        if (dto == null || CollectionUtils.isEmpty(dto.getItems())) {
            throw new IllegalArgumentException("没有可导入的数据");
        }
        boolean force = Boolean.TRUE.equals(dto.getForce());
        int addCount = 0;
        int updateCount = 0;
        int sameCount = 0;
        int conflictCount = 0;
        int invalidCount = 0;
        for (I18nImportItemDTO item : dto.getItems()) {
            if (ACTION_INVALID.equals(item.getAction())) {
                invalidCount++;
                continue;
            }
            if (ACTION_SAME.equals(item.getAction())) {
                sameCount++;
                continue;
            }
            AdminI18nMessageEntity existing = findBy(item.getScope(), item.getApplicationCode(), item.getKeyCode());
            if (ACTION_ADD.equals(item.getAction())) {
                if (existing != null && !force) {
                    conflictCount++;
                    continue;
                }
                if (existing != null) {
                    updateCount++;
                    updateExisting(existing, item);
                } else {
                    addCount++;
                    insertImported(item);
                }
                continue;
            }
            if (ACTION_UPDATE.equals(item.getAction())) {
                if (existing == null) {
                    addCount++;
                    insertImported(item);
                    continue;
                }
                if (!force && !Objects.equals(existing.getMessageJson(), item.getOldMessageJson())) {
                    conflictCount++;
                    continue;
                }
                updateCount++;
                updateExisting(existing, item);
            }
        }
        cleanCache();
        I18nImportPreviewVO result = new I18nImportPreviewVO();
        result.setBatchNo(dto.getBatchNo());
        result.setAddCount(addCount);
        result.setUpdateCount(updateCount);
        result.setSameCount(sameCount);
        result.setConflictCount(conflictCount);
        result.setInvalidCount(invalidCount);
        return result;
    }

    @Override
    public byte[] exportZip(I18nMessageQueryDTO query) {
        LambdaQueryWrapper<AdminI18nMessageEntity> wrapper = buildQueryWrapper(query);
        List<AdminI18nMessageEntity> list = baseMapper.selectList(wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AdminI18nMessageEntity entity : list) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("scope", entity.getScope());
            row.put("applicationCode", entity.getApplicationCode());
            row.put("keyCode", entity.getKeyCode());
            row.put("messageJson", entity.getMessageJson());
            row.put("publish", Boolean.TRUE.equals(entity.getPublish()));
            row.put("inactive", Boolean.TRUE.equals(entity.getInactive()));
            rows.add(row);
        }
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("formatVersion", "1.0");
        manifest.put("batchNo", nextBatchNo());
        manifest.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        manifest.put("count", rows.size());
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(output)) {
                zip.putNextEntry(new ZipEntry("manifest.json"));
                zip.write(OBJECT_MAPPER.writeValueAsBytes(manifest));
                zip.closeEntry();
                zip.putNextEntry(new ZipEntry("data.json"));
                zip.write(OBJECT_MAPPER.writeValueAsBytes(rows));
                zip.closeEntry();
            }
            return output.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("导出 zip 失败", e);
        }
    }

    private LambdaQueryWrapper<AdminI18nMessageEntity> buildQueryWrapper(I18nMessageQueryDTO dto) {
        LambdaQueryWrapper<AdminI18nMessageEntity> query = Wrappers.lambdaQuery();
        if (StringUtils.hasText(dto.getScope())) {
            query.eq(AdminI18nMessageEntity::getScope, dto.getScope());
        }
        if (StringUtils.hasText(dto.getApplicationCode())) {
            query.eq(AdminI18nMessageEntity::getApplicationCode, dto.getApplicationCode());
        }
        if (StringUtils.hasText(dto.getLanguageCode())) {
            query.like(AdminI18nMessageEntity::getMessageJson, dto.getLanguageCode());
        }
        if (dto.getPublish() != null) {
            query.eq(AdminI18nMessageEntity::getPublish, dto.getPublish());
        }
        if (StringUtils.hasText(dto.getSearchWord())) {
            String keyword = dto.getSearchWord();
            query.and(item -> item.like(AdminI18nMessageEntity::getKeyCode, keyword)
                    .or().like(AdminI18nMessageEntity::getMessageJson, keyword));
        }
        if (StringUtils.hasText(dto.getTranslationText())) {
            query.like(AdminI18nMessageEntity::getMessageJson, dto.getTranslationText());
        }
        query.orderByAsc(AdminI18nMessageEntity::getApplicationCode, AdminI18nMessageEntity::getKeyCode);
        return query;
    }

    private I18nImportPreviewVO buildPreview(List<I18nImportItemDTO> items, String batchNo) {
        I18nImportPreviewVO vo = new I18nImportPreviewVO();
        vo.setBatchNo(batchNo);
        int addCount = 0;
        int updateCount = 0;
        int sameCount = 0;
        int invalidCount = 0;
        List<I18nImportItemVO> rows = new ArrayList<>();
        for (I18nImportItemDTO item : items) {
            I18nImportItemVO row = toImportItemVO(item);
            String invalidReason = validateImportItem(item);
            if (invalidReason != null) {
                row.setAction(ACTION_INVALID);
                row.setMessage(invalidReason);
                invalidCount++;
                rows.add(row);
                continue;
            }
            AdminI18nMessageEntity existing = findBy(item.getScope(), item.getApplicationCode(), item.getKeyCode());
            if (existing == null) {
                row.setAction(ACTION_ADD);
                addCount++;
            } else if (Objects.equals(existing.getMessageJson(), item.getMessageJson())) {
                row.setAction(ACTION_SAME);
                sameCount++;
            } else {
                row.setAction(ACTION_UPDATE);
                row.setOldMessageJson(existing.getMessageJson());
                updateCount++;
            }
            rows.add(row);
        }
        vo.setAddCount(addCount);
        vo.setUpdateCount(updateCount);
        vo.setSameCount(sameCount);
        vo.setInvalidCount(invalidCount);
        vo.setConflictCount(updateCount);
        vo.setItems(rows);
        return vo;
    }

    private String validateImportItem(I18nImportItemDTO item) {
        if (item == null) {
            return "导入项为空";
        }
        if (!VALID_SCOPES.contains(item.getScope())) {
            return "scope 非法";
        }
        if (!StringUtils.hasText(item.getApplicationCode())) {
            return "系统不能为空";
        }
        if (!StringUtils.hasText(item.getKeyCode()) || item.getKeyCode().length() > 128) {
            return "key_code 非法";
        }
        if (!KEY_PATTERN.matcher(item.getKeyCode()).matches()) {
            return "key_code 必须使用小写点分格式";
        }
        if (!StringUtils.hasText(item.getMessageJson())) {
            return "message_json 非法";
        }
        JsonNode json = readJson(item.getMessageJson().getBytes(StandardCharsets.UTF_8));
        if (json == null || !json.isObject() || json.size() == 0) {
            return "message_json 非法";
        }
        Iterator<String> names = json.fieldNames();
        while (names.hasNext()) {
            JsonNode value = json.get(names.next());
            if (value != null && !value.isNull() && !value.isTextual()) {
                return "文案必须是字符串";
            }
        }
        return null;
    }

    private I18nImportItemVO toImportItemVO(I18nImportItemDTO item) {
        I18nImportItemVO vo = new I18nImportItemVO();
        vo.setScope(item.getScope());
        vo.setApplicationCode(item.getApplicationCode());
        vo.setKeyCode(item.getKeyCode());
        vo.setMessageJson(item.getMessageJson());
        vo.setPublish(item.getPublish());
        vo.setInactive(item.getInactive());
        vo.setOldMessageJson(item.getOldMessageJson());
        vo.setMessage(item.getMessage());
        return vo;
    }

    private AdminI18nMessageEntity findBy(String scope, String applicationCode, String keyCode) {
        LambdaQueryWrapper<AdminI18nMessageEntity> query = Wrappers.lambdaQuery();
        query.eq(AdminI18nMessageEntity::getScope, scope)
                .eq(AdminI18nMessageEntity::getApplicationCode, applicationCode)
                .eq(AdminI18nMessageEntity::getKeyCode, keyCode);
        return baseMapper.selectOne(query);
    }

    private void insertImported(I18nImportItemDTO item) {
        AdminI18nMessageEntity entity = new AdminI18nMessageEntity();
        entity.setScope(item.getScope());
        entity.setApplicationCode(item.getApplicationCode());
        entity.setKeyCode(item.getKeyCode());
        entity.setMessageJson(item.getMessageJson());
        entity.setPublish(item.getPublish() == null || item.getPublish());
        entity.setInactive(Boolean.TRUE.equals(item.getInactive()));
        baseMapper.insert(entity);
        bizAuditService.saveByAddEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                item.getKeyCode(), entity.getId(), buildAudit(entity));
    }

    private void updateExisting(AdminI18nMessageEntity existing, I18nImportItemDTO item) {
        AdminI18nAudit oldAudit = buildAudit(existing);
        ObjectNode merged = OBJECT_MAPPER.createObjectNode();
        JsonNode current = readJson(existing.getMessageJson());
        if (current != null && current.isObject()) {
            current.fields().forEachRemaining(entry -> merged.set(entry.getKey(), entry.getValue()));
        }
        JsonNode incoming = readJson(item.getMessageJson());
        if (incoming != null && incoming.isObject()) {
            incoming.fields().forEachRemaining(entry -> merged.set(entry.getKey(), entry.getValue()));
        }
        existing.setMessageJson(toJsonString(merged));
        existing.setPublish(item.getPublish() == null || item.getPublish());
        existing.setInactive(Boolean.TRUE.equals(item.getInactive()));
        baseMapper.updateById(existing);
        bizAuditService.saveByUpdateEnum(AuditActorProvider.current(), AuditCatalogCode.PLATFORM_I18N,
                item.getKeyCode(), existing.getId(), oldAudit, buildAudit(existing));
    }

    private String mergeTranslation(String scope, String applicationCode, String keyCode, String languageCode, JsonNode node) {
        ObjectNode json = loadExistingJson(scope, applicationCode, keyCode);
        json.set(languageCode, node);
        return toJsonString(json);
    }

    private String mergeJson(String scope, String applicationCode, String keyCode, ObjectNode add) {
        ObjectNode json = loadExistingJson(scope, applicationCode, keyCode);
        add.fields().forEachRemaining(entry -> json.set(entry.getKey(), entry.getValue()));
        return toJsonString(json);
    }

    private ObjectNode loadExistingJson(String scope, String applicationCode, String keyCode) {
        AdminI18nMessageEntity existing = findBy(scope, applicationCode, keyCode);
        if (existing == null || !StringUtils.hasText(existing.getMessageJson())) {
            return OBJECT_MAPPER.createObjectNode();
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(existing.getMessageJson());
            if (node != null && node.isObject()) {
                return (ObjectNode) node;
            }
        } catch (Exception ignored) {
        }
        return OBJECT_MAPPER.createObjectNode();
    }

    private String toJsonString(JsonNode node) {
        try {
            return OBJECT_MAPPER.writeValueAsString(node);
        } catch (Exception e) {
            throw new IllegalArgumentException("JSON 序列化失败", e);
        }
    }

    private JsonNode readJson(byte[] content) {
        if (content == null || content.length == 0) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readTree(new String(content, StandardCharsets.UTF_8));
        } catch (Exception e) {
            return null;
        }
    }

    private JsonNode readJson(String content) {
        if (!StringUtils.hasText(content)) {
            return null;
        }
        return readJson(content.getBytes(StandardCharsets.UTF_8));
    }

    private void flatten(JsonNode node, String prefix, Map<String, JsonNode> result) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String path = StringUtils.hasText(prefix) ? prefix + "." + entry.getKey() : entry.getKey();
                flatten(entry.getValue(), path, result);
            }
            return;
        }
        if (StringUtils.hasText(prefix)) {
            result.put(prefix, node);
        }
    }

    private Map<String, String> parseProperties(String content) {
        Map<String, String> result = new LinkedHashMap<>();
        String[] lines = content.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            int index = trimmed.indexOf('=');
            if (index <= 0) {
                continue;
            }
            String key = trimmed.substring(0, index).trim();
            String value = decodeUnicode(trimmed.substring(index + 1).trim());
            result.put(key, value);
        }
        return result;
    }

    private String decodeUnicode(String value) {
        Matcher matcher = UNICODE_PATTERN.matcher(value);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(matcher.group(1), 16))));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private Map<String, byte[]> readZip(byte[] content) {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if (!name.equals("manifest.json") && !name.equals("data.json")) {
                    continue;
                }
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int len;
                while ((len = zip.read(buffer)) > 0) {
                    output.write(buffer, 0, len);
                }
                entries.put(name, output.toByteArray());
                zip.closeEntry();
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("zip 解析失败", e);
        }
        return entries;
    }

    private Set<String> loadLanguageCodes() {
        List<AdminI18nLanguageEntity> languages = languageMapper.selectList(null);
        return languages.stream().map(AdminI18nLanguageEntity::getLanguageCode).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String nextBatchNo() {
        return "I18N-" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()) + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private AdminI18nAudit buildAudit(AdminI18nMessageEntity entity) {
        if (entity == null) {
            return null;
        }
        AdminI18nAudit audit = new AdminI18nAudit();
        audit.setScope(entity.getScope());
        audit.setApplicationCode(entity.getApplicationCode());
        audit.setKeyCode(entity.getKeyCode());
        audit.setMessageJson(entity.getMessageJson());
        audit.setPublish(entity.getPublish());
        return audit;
    }
}
