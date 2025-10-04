package com.atguigu.ssyx.activity.controller;

import com.atguigu.ssyx.activity.service.ActivityInfoService;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.activity.ActivityInfo;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.vo.activity.ActivityRuleVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 活动表 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-07
 */
@RestController
@RequestMapping("/admin/activity/activityInfo")
//@CrossOrigin
public class ActivityInfoController {

    @Autowired
    private ActivityInfoService activityInfoService;

    @ApiOperation("分页查询优惠券")
    @GetMapping("{current}/{limit}")
    public Result<IPage<ActivityInfo>> getPageList(@PathVariable Long current, //当前页码
                                                   @PathVariable Long limit //每页条数)
    ) {
        //创建page对象, 传入分页信息
        Page<ActivityInfo> page = new Page<>(current, limit);
        //调用service, 分页查询优惠券信息
        IPage<ActivityInfo> result = activityInfoService.getPageActivity(page);

        //将结果返回前端
        return Result.ok(result);
    }

    @ApiOperation("查询优惠券")
    @GetMapping("get/{id}")
    public Result<ActivityInfo> get(@PathVariable Long id) {
        //调用mp, 查询优惠券, 结果返回
        return Result.ok(activityInfoService.getById(id));
    }

    @ApiOperation("添加优惠券")
    @PostMapping("save")
    //前端传来json对象(除get请求), 必须加@RequestBody注解, 让json转换成字符串, 再由boot转成对应的对象
    public Result<Boolean> save(@RequestBody ActivityInfo activityInfo) {
        //调用mp, 添加优惠券
        boolean isSuccess = activityInfoService.save(activityInfo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新优惠券")
    @PutMapping("update")
    public Result<Boolean> updateById(@RequestBody ActivityInfo activityInfo) {
        //调用mp, 更新优惠券
        boolean isSuccess = activityInfoService.updateById(activityInfo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除优惠券")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> removeById(@PathVariable Long id) {
        //调用mp, 删除优惠券
        boolean isSuccess = activityInfoService.removeById(id);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除优惠券")
    @DeleteMapping("batchRemove")
    public Result<Boolean> removeRows(@RequestBody List<Long> ids) {
        //调用mp, 批量删除优惠券
        boolean isSuccess = activityInfoService.removeByIds(ids);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("查找优惠券的规则和影响的商品")
    @GetMapping("findActivityRuleList/{id}")
    public Result<Map<String, Object>> findActivityRuleList(@PathVariable Long id) {
        //调用service, 传入优惠券id, 查询该优惠券的规则和影响的商品列表
        Map<String, Object> resultMap = activityInfoService.findActivityRuleList(id);

        //查询结果返回
        return Result.ok(resultMap);
    }

    @ApiOperation("添加活动规则和活动影响的商品")
    @PostMapping("saveActivityRule")
    public Result<Boolean> saveActivityRule(@RequestBody ActivityRuleVo activityRuleVo) {
        //调用service, 添加活动规则和活动影响的商品
        Boolean isSuccess = activityInfoService.saveActivityRule(activityRuleVo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("模糊查询可添加活动的商品")
    @GetMapping("findSkuInfoByKeyword/{keyword}")
    public Result<List<SkuInfo>> findSkuInfoByKeyword(@PathVariable String keyword) {
        //调用service, 模糊查询能够添加活动的商品信息
        List<SkuInfo> result = activityInfoService.findSkuInfoByKeyword(keyword);

        //查到结果返回
        return Result.ok(result);
    }
}