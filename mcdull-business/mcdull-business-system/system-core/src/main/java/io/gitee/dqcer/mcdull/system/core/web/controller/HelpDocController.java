package io.gitee.dqcer.mcdull.system.core.web.controller;

import cn.dev33.satoken.annotation.SaCheckEL;
import io.gitee.dqcer.mcdull.framework.base.constants.GlobalConstant;
import io.gitee.dqcer.mcdull.framework.base.vo.PagedVO;
import io.gitee.dqcer.mcdull.framework.base.wrapper.Result;
import io.gitee.dqcer.mcdull.framework.web.basic.BasicController;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocAddDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocUpdateDTO;
import io.gitee.dqcer.mcdull.system.core.model.dto.HelpDocViewRecordQueryDTO;
import io.gitee.dqcer.mcdull.system.core.model.vo.HelpDocDetailVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.HelpDocVO;
import io.gitee.dqcer.mcdull.system.core.model.vo.HelpDocViewRecordVO;
import io.gitee.dqcer.mcdull.system.core.web.service.IHelpDocService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 *
 * @author dqcer
 */
@Tag(name = "帮助文档")
@RestController
@RequestMapping({"", GlobalConstant.ADMINISTRATOR_PATH})
public class HelpDocController extends BasicController {

    @Resource
    private IHelpDocService helpDocService;

    @Operation(summary = "【用户】-查看详情")
    @GetMapping("/helpDoc/user/view/{helpDocId}")
//    @RepeatSubmit
    public Result<HelpDocDetailVO> view(@PathVariable(value = "helpDocId") Integer helpDocId) {
        return Result.success(helpDocService.view(helpDocId));
    }

    @Operation(summary = "【用户】-查询全部")
    @GetMapping("/helpDoc/user/queryAllHelpDocList")
//    @RepeatSubmit
    public Result<List<HelpDocVO>> queryAllHelpDocList() {
        return Result.success(helpDocService.queryAllHelpDocList());
    }


    @Operation(summary = "【用户】-查询 查看记录")
    @PostMapping("/helpDoc/user/queryViewRecord")
//    @RepeatSubmit
    public Result<PagedVO<HelpDocViewRecordVO>> queryViewRecord(@RequestBody @Valid HelpDocViewRecordQueryDTO dto) {
        return Result.success(helpDocService.queryViewRecord(dto));
    }

    @Operation(summary = "【管理】-分页查询")
    @PostMapping("/helpDoc/query")
    @SaCheckEL("stp.hasPermission('platform:support:helpDoc:query') or stpAdmin.hasPermission('platform:support:helpDoc:query')")
    public Result<PagedVO<HelpDocVO>> query(@RequestBody @Valid HelpDocQueryDTO queryForm) {
        return Result.success(helpDocService.query(queryForm));
    }

    @Operation(summary = "【管理】-获取详情")
    @GetMapping("/helpDoc/getDetail/{helpDocId}")
    @SaCheckEL("stp.hasPermission('platform:support:helpDoc:add') or stpAdmin.hasPermission('platform:support:helpDoc:add')")
    public Result<HelpDocDetailVO> getDetail(@PathVariable(value = "helpDocId") Integer helpDocId) {
        return Result.success(helpDocService.getDetail(helpDocId));
    }

    @Operation(summary = "【管理】-添加")
    @PostMapping("/helpDoc/add")
//    @RepeatSubmit
    public Result<Boolean> add(@RequestBody @Valid HelpDocAddDTO addForm) {
         helpDocService.add(addForm);
         return Result.success(true);
    }

    @Operation(summary = "【管理】-更新")
    @PostMapping("/helpDoc/update")
//    @RepeatSubmit
    public Result<Boolean> update(@RequestBody @Valid HelpDocUpdateDTO updateForm) {
         helpDocService.update(updateForm);
        return Result.success(true);
    }

    @Operation(summary = "【管理】-删除")
    @GetMapping("/helpDoc/delete/{helpDocId}")
    public Result<Boolean> delete(@PathVariable(value = "helpDocId") Integer helpDocId) {
        helpDocService.delete(helpDocId);
        return Result.success(true);
    }

    @Operation(summary = "【管理】-根据关联id查询")
    @GetMapping("/helpDoc/queryHelpDocByRelationId/{relationId}")
    public Result<List<HelpDocVO>> queryHelpDocByRelationId(@PathVariable(value = "relationId") Integer relationId) {
        return Result.success(helpDocService.queryHelpDocByRelationId(relationId));
    }

}
