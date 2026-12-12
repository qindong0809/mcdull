package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import cn.hutool.core.annotation.AnnotationUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.Pair;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.gitee.dqcer.mcdull.common.CustomMultipartFile;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import io.gitee.dqcer.mcdull.framework.base.entity.IdEntity;
import io.gitee.dqcer.mcdull.framework.base.entity.RelEntity;
import io.gitee.dqcer.mcdull.framework.base.exception.BusinessException;
import io.gitee.dqcer.mcdull.framework.base.util.PageUtil;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.oss.ObjectContent;
import io.gitee.dqcer.mcdull.framework.oss.ObjectStoragePort;
import io.gitee.dqcer.mcdull.framework.oss.ObjectUploadCommand;
import io.gitee.dqcer.mcdull.framework.oss.StoredObject;
import io.gitee.dqcer.mcdull.framework.mysql.basic.BasicCurdServiceImpl;
import io.gitee.dqcer.mcdull.framework.mysql.util.LogicCheckUtil;
import io.gitee.dqcer.mcdull.system.core.model.convert.FileConvert;
import io.gitee.dqcer.mcdull.system.core.model.dto.FileQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.entity.ConfigEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.FileEntity;
import io.gitee.dqcer.mcdull.system.core.model.entity.UserEntity;
import io.gitee.dqcer.mcdull.system.core.model.enums.FileFolderTypeEnum;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileUploadVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FileVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.FolderInfoVO;
import io.gitee.dqcer.mcdull.system.core.web.mapper.FileMapper;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileBizService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFileService;
import io.gitee.dqcer.mcdull.system.core.web.service.IFolderService;
import io.gitee.dqcer.mcdull.system.core.web.manager.IUserQueryManager;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FileServiceImpl
        extends BasicCurdServiceImpl<FileMapper, FileEntity> implements IFileService {

    @Resource
    private ObjectStoragePort objectStoragePort;
    @Resource
    private IUserQueryManager userQueryManager;
    @Resource
    private IFolderService folderService;
    @Resource
    private IFileBizService fileBizService;


    @Override
    public PagedVO<FileVO> queryPage(FileQueryDTO dto) {
        String creatorName = dto.getCreatorName();
        List<Integer> userIdList = new ArrayList<>();
        if (StrUtil.isNotBlank(creatorName)) {
            List<UserEntity> entityList = userQueryManager.getLike(creatorName);
            userIdList = entityList.stream().map(IdEntity::getId).collect(Collectors.toList());
            if (CollUtil.isEmpty(userIdList)) {
                return PageUtil.empty(dto);
            }
        }
        List<Integer> childerList = new ArrayList<>();
        Integer folderId = dto.getFolderType();
        if (ObjectUtil.isNotNull(folderId)) {
            childerList.add(folderId);
            List<FolderInfoVO> all = folderService.getAll();
            this.searchChild(all, folderId, childerList);
        }

        Page<FileEntity> entityPage = this.selectPage(dto, userIdList, childerList);
        List<FileVO> voList = new ArrayList<>();
        List<FileEntity> records = entityPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            Map<Integer, String> folderMap = folderService.getMap(records.stream().map(FileEntity::getFolderType).collect(Collectors.toSet()));
            Map<Integer, String> userMap = userQueryManager.getMap(records);
            for (FileEntity entity : records) {
                FileVO fileVO = FileConvert.convertToEntity(entity);
                fileVO.setFileUrl(objectStoragePort.toAccessUrl(entity.getFileKey()));
                fileVO.setCreatorName(userMap.get(entity.getCreatedBy()));
                fileVO.setFolderTypeName(folderMap.get(entity.getFolderType()));
                voList.add(fileVO);
            }
        }
        return PageUtil.toPage(voList, entityPage);
    }

    private void searchChild(List<FolderInfoVO> all, Integer folderId, List<Integer> childerList) {
        for (FolderInfoVO folder : all) {
            if (ObjectUtil.equal(folder.getParentId(), folderId)) {
                Integer childId = folder.getId();
                childerList.add(childId);
                this.searchChild(all, childId, childerList);
            }
        }
    }

    @Override
    public FileUploadVO fileUpload(MultipartFile file, Integer folderType) {
        if (null == file || file.getSize() == 0) {
            throw new BusinessException("上传文件不能为空");
        }
        long size = file.getSize();

        // 校验文件名称
        String originalFilename = file.getOriginalFilename();
        if (StringUtils.isBlank(originalFilename)) {
            throw new BusinessException("上传文件名称不能为空");
        }

        if (originalFilename.length() > GlobalConstant.Number.NUMBER_20 * 5) {
            throw new BusinessException("文件名称最大长度为：" + GlobalConstant.Number.NUMBER_20 * 5);
        }

        // 校验文件大小
        int finalMaxSize = 100;
        long maxSize = finalMaxSize * 1024 * 1024L;
        if (size > maxSize) {
            throw new BusinessException("上传文件最大为:" + maxSize);
        }

        // 进行上传
        String rootToNodeName = folderService.getRootToNodeName(folderType);
        String month = LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.NORM_MONTH_FORMATTER);
        String keyPrefix = FileFolderTypeEnum.FOLDER_PUBLIC + "/" + rootToNodeName + "/" + month + "/";
        StoredObject stored = objectStoragePort.upload(new ObjectUploadCommand(file, keyPrefix, folderType));
        FileEntity entity = super.getById(stored.getRecordId());
        return this.convertToVO(stored, entity);
    }


    private FileUploadVO convertToVO(StoredObject stored, FileEntity fileEntity) {
        FileUploadVO vo = new FileUploadVO();
        vo.setFileId(fileEntity.getId());
        vo.setFileUrl(stored.getAccessUrl());
        vo.setFileSize(fileEntity.getFileSize());
        vo.setFileType(fileEntity.getFileType());
        vo.setFileName(fileEntity.getFileName());
        vo.setFileKey(fileEntity.getFileKey());
        return vo;
    }

    @Override
    public void batchFileUpload(List<MultipartFile> fileList, Integer bizId, Class<?> clazz, List<Integer> deleteFileIdList) {
        if (CollUtil.isNotEmpty(deleteFileIdList)) {
            for (Integer deletedFileId : deleteFileIdList) {
                this.remove(deletedFileId, bizId, clazz);
            }
        }
        if (CollUtil.isEmpty(fileList)) {
            return;
        }

        // 外部对象存储不可回滚，按用例编排逐条提交，失败时补偿已成功的部分。
        Integer systemFolderId = folderService.getSystemFolderId();
        String month = DatePattern.NORM_MONTH_FORMAT.format(new Date());
        Integer bizFolderId = folderService.addIfAbsent(month, systemFolderId);
        List<FileUploadVO> uploadedList = new ArrayList<>();
        try {
            for (MultipartFile multipartFile : fileList) {
                FileUploadVO fileUploadVO = this.fileUpload(multipartFile, bizFolderId);
                uploadedList.add(fileUploadVO);
                fileBizService.save(ListUtil.of(fileUploadVO.getFileId()), bizId, this.getTableName(clazz));
            }
        } catch (RuntimeException e) {
            this.compensateUploads(uploadedList, bizId, clazz);
            throw e;
        }
    }

    private void compensateUploads(List<FileUploadVO> uploadedList, Integer bizId, Class<?> clazz) {
        String tableName = this.getTableName(clazz);
        for (FileUploadVO uploaded : uploadedList) {
            try {
                // 补偿时关联可能还没保存成功，所以先按 key 删对象，再单独清关联
                objectStoragePort.deleteByKey(uploaded.getFileKey());
                this.deleteBizAssociation(uploaded.getFileId(), bizId, tableName);
            } catch (RuntimeException compensationException) {
                log.error("批量上传补偿失败. fileId={}, fileKey={}",
                        uploaded.getFileId(), uploaded.getFileKey(), compensationException);
            }
        }
    }

    @Override
    public void fileUpload(File file, Integer folder) {
        CustomMultipartFile multipartFile = new CustomMultipartFile(file.getName(), file.getName(), "application/zip", FileUtil.readBytes(file));
        this.fileUpload(multipartFile, folder);
    }

    @Override
    public String getFileUrl(String fileKeyList) {
        List<String> fileKeyArray = StrUtil.split(fileKeyList, StrUtil.C_COMMA);
        List<String> fileUrlList = new ArrayList<>(fileKeyArray.size());
        for (String fileKey : fileKeyArray) {
            String fileUrl = objectStoragePort.toAccessUrl(fileKey);
            fileUrlList.add(fileUrl);
        }
        return StrUtil.join(",", fileUrlList);
    }

    @Override
    public Pair<String, byte[]> getDownloadFile(String fileKey) {
        FileEntity fileEntity = this.getByFileKey(fileKey);
        if (ObjectUtil.isNull(fileEntity)) {
           LogicCheckUtil.throwDataExistException(fileKey);
        }

        // 根据对象 key 获取内容，不感知具体存储后端
        ObjectContent content = objectStoragePort.downloadByKey(fileKey);
        return new Pair<>(fileEntity.getFileName(), content.bytes());
    }

    @Override
    public List<FileVO> getFileList(List<String> fileKeyList) {
        if (fileKeyList.isEmpty()) {
            return Collections.emptyList();
        }
        List<FileVO> list = new ArrayList<>();
        for (String fileKey : fileKeyList) {
            FileEntity entity = this.getByFileKey(fileKey);
            if (ObjectUtil.isNull(entity)) {
                continue;
            }
            FileVO fileVO = FileConvert.convertToEntity(entity);
            String fileUrl = this.getFileUrl(fileKey);
            fileVO.setFileUrl(fileUrl);
            list.add(fileVO);
        }
        return list;
    }


    @Override
    public Map<Integer, FileEntity> map(Set<Integer> fileIdSet) {
        if (CollUtil.isNotEmpty(fileIdSet)) {
            List<FileEntity> list = this.listByIds(fileIdSet);
            if (CollUtil.isNotEmpty(list)) {
                return list.stream().collect(Collectors.toMap(FileEntity::getId, Function.identity()));
            }
        }
        return Map.of();
    }

    private void deleteFileObject(FileEntity entity) {
        if (entity == null || StrUtil.isBlank(entity.getFileKey())) {
            return;
        }
        // deleteByKey 会先删对象存储，再由 recorder 删除文件记录；这里不重复逻辑删记录
        objectStoragePort.deleteByKey(entity.getFileKey());
    }

    private void deleteBizAssociation(Integer fileId, Integer bizId, String bizCode) {
        fileBizService.deleteByBizCode(fileId, bizId, bizCode);
    }

    private List<String> collectFileKeys(List<Integer> fileIdList) {
        if (CollUtil.isEmpty(fileIdList)) {
            return List.of();
        }
        return this.listByIds(fileIdList).stream()
                .map(FileEntity::getFileKey)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
    }

    public void remove(Integer fileId, Integer bizId, Class<?> clazz) {
        String tableName = this.getTableName(clazz);
        Map<Integer, List<Integer>> listMap = fileBizService.get(tableName);
        if (MapUtil.isNotEmpty(listMap)) {
            List<Integer> fileIdList = listMap.get(bizId);
            if (CollUtil.isNotEmpty(fileIdList)) {
                if (fileIdList.contains(fileId)) {
                    this.deleteFileObject(super.getById(fileId));
                }
            }
            fileBizService.deleteByBizCode(fileId, bizId, tableName);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void remove(Integer bizId, Class<?> clazz) {
        String tableName = this.getTableName(clazz);
        Map<Integer, List<Integer>> listMap = fileBizService.get(tableName);
        if (MapUtil.isNotEmpty(listMap)) {
            List<Integer> fileIdList = listMap.get(bizId);
            if (CollUtil.isNotEmpty(fileIdList)) {
                objectStoragePort.deleteByKeys(this.collectFileKeys(fileIdList));
            }
            fileBizService.deleteByBizCode(bizId, tableName);
        }
    }

    @Override
    public Map<Integer, List<FileEntity>> get(List<Integer> bizIdList, Class<?> aClass) {
        String tableName = this.getTableName(aClass);
        Map<Integer, List<Integer>> bizFileMap = fileBizService.get(tableName);
        if (MapUtil.isNotEmpty(bizFileMap)) {
            List<Integer> fileIdList = bizFileMap.values().stream().flatMap(Collection::stream).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(fileIdList)) {
                List<FileEntity> list = this.listByIds(fileIdList);
                if (CollUtil.isNotEmpty(list)) {
                    Map<Integer, List<FileEntity>> map = new HashMap<>();
                    for (Map.Entry<Integer, List<Integer>> entry : bizFileMap.entrySet()) {
                        Integer bizId = entry.getKey();
                        if (bizIdList.contains(bizId)) {
                            List<Integer> fileList = entry.getValue();
                            List<FileEntity> collect = list.stream().filter(fileEntity -> fileList.contains(fileEntity.getId())).collect(Collectors.toList());
                            if (CollUtil.isNotEmpty(collect)) {
                                map.put(bizId, collect);
                            }

                        }
                    }
                    return map;
                }
            }
        }
        return Map.of();
    }

    private String getTableName(Class<?> clazz) {
        // 获取类上的注解值
        TableName annotation = AnnotationUtil.getAnnotation(clazz, TableName.class);
        if (annotation == null) {
            throw new BusinessException("类上没有TableName注解");
        }
        return annotation.value();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void batchUploadByBizType(List<MultipartFile> fileList, Integer bizId, String bizType, List<Integer> deleteFileIdList) {
        if (CollUtil.isNotEmpty(deleteFileIdList)) {
            for (Integer deletedFileId : deleteFileIdList) {
                this.removeFileByBiz(deletedFileId, bizId, bizType);
            }
        }
        if (CollUtil.isNotEmpty(fileList)) {
            Integer systemFolderId = folderService.getSystemFolderId();
            String month = DatePattern.NORM_MONTH_FORMAT.format(new Date());
            Integer bizFolderId = folderService.addIfAbsent(month, systemFolderId);
            for (MultipartFile multipartFile : fileList) {
                FileUploadVO fileUploadVO = this.fileUpload(multipartFile, bizFolderId);
                fileBizService.save(ListUtil.of(fileUploadVO.getFileId()), bizId, bizType);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void removeByBizType(Integer bizId, String bizType) {
        Map<Integer, List<Integer>> listMap = fileBizService.get(bizType);
        if (MapUtil.isNotEmpty(listMap)) {
            List<Integer> fileIdList = listMap.get(bizId);
            if (CollUtil.isNotEmpty(fileIdList)) {
                objectStoragePort.deleteByKeys(this.collectFileKeys(fileIdList));
            }
            fileBizService.deleteByBizCode(bizId, bizType);
        }
    }

    @Override
    public Map<Integer, List<FileEntity>> getByBizType(List<Integer> bizIdList, String bizType) {
        Map<Integer, List<Integer>> bizFileMap = fileBizService.get(bizType);
        if (MapUtil.isEmpty(bizFileMap) || CollUtil.isEmpty(bizIdList)) {
            return Map.of();
        }
        List<Integer> fileIdList = bizFileMap.values().stream().flatMap(Collection::stream).collect(Collectors.toList());
        if (CollUtil.isEmpty(fileIdList)) {
            return Map.of();
        }
        List<FileEntity> list = this.listByIds(fileIdList);
        if (CollUtil.isEmpty(list)) {
            return Map.of();
        }
        Map<Integer, List<FileEntity>> result = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> entry : bizFileMap.entrySet()) {
            Integer bizId = entry.getKey();
            if (bizIdList.contains(bizId)) {
                List<FileEntity> collect = list.stream()
                        .filter(fileEntity -> entry.getValue().contains(fileEntity.getId()))
                        .collect(Collectors.toList());
                if (CollUtil.isNotEmpty(collect)) {
                    result.put(bizId, collect);
                }
            }
        }
        return result;
    }

    private void removeFileByBiz(Integer fileId, Integer bizId, String bizType) {
        Map<Integer, List<Integer>> listMap = fileBizService.get(bizType);
        if (MapUtil.isNotEmpty(listMap)) {
            List<Integer> fileIdList = listMap.get(bizId);
            if (CollUtil.isNotEmpty(fileIdList) && fileIdList.contains(fileId)) {
                this.deleteFileObject(super.getById(fileId));
            }
            fileBizService.deleteByBizCode(fileId, bizId, bizType);
        }
    }


    /**
     * 根据ID获取单条数据
     *
     * @param id 主键
     * @return {@link ConfigEntity}
     */
    public FileEntity getById(Integer id) {
        return baseMapper.selectById(id);
    }

    /**
     * 插入数据
     *
     * @param entity 实体对象
     * @return Integer id
     */
    public Integer insert(FileEntity entity) {
        baseMapper.insert(entity);
        return entity.getId();
    }

    /**
     * 存在
     *
     * @param entity 实体对象
     * @return boolean true/存在 false/不存在
     */
    public boolean exist(FileEntity entity) {
        return !baseMapper.selectList(Wrappers.lambdaQuery(entity)).isEmpty();
    }

    public Page<FileEntity> selectPage(FileQueryDTO dto, List<Integer> userIdList, List<Integer> childerList) {
        LambdaQueryWrapper<FileEntity> lambda = new QueryWrapper<FileEntity>().lambda();
        if (CollUtil.isNotEmpty(userIdList)) {
            lambda.in(BaseEntity::getCreatedBy, userIdList);
        }
        if (CollUtil.isNotEmpty(childerList)) {
            lambda.in(FileEntity::getFolderType, childerList);
        }
        String fileName = dto.getFileName();
        if (CharSequenceUtil.isNotBlank(fileName)) {
            lambda.like(FileEntity::getFileName, fileName);
        }
        String fileKey = dto.getFileKey();
        if (CharSequenceUtil.isNotBlank(fileKey)) {
            lambda.like(FileEntity::getFileKey, fileKey);
        }
        LocalDate startDate = dto.getCreateTimeBegin();
        LocalDate endDate = dto.getCreateTimeEnd();
        if (ObjectUtil.isAllNotEmpty(startDate, endDate)) {
            lambda.between(RelEntity::getCreatedTime, startDate,
                LocalDateTimeUtil.endOfDay(endDate.atStartOfDay()));
        }
        String fileType = dto.getFileType();
        if (CharSequenceUtil.isNotBlank(fileType)) {
            lambda.like(FileEntity::getFileType, fileType);
        }
        lambda.orderByDesc(ListUtil.of(RelEntity::getCreatedTime, RelEntity::getUpdatedTime));
        return baseMapper.selectPage(new Page<>(dto.getPageNum(), dto.getPageSize()), lambda);
    }

    @Override
    public FileEntity getByFileKey(String fileKey) {
        if (CharSequenceUtil.isNotBlank(fileKey)) {
            LambdaQueryWrapper<FileEntity> lambda = new QueryWrapper<FileEntity>().lambda();
            lambda.eq(FileEntity::getFileKey, fileKey);
            return baseMapper.selectOne(lambda);
        }

        return null;
    }

    /**
     * 根据id删除批处理
     *
     * @param ids id集
     */
    public void deleteBatchByIds(List<Integer> ids) {
        baseMapper.deleteByIds(ids);
    }
}
