package com.atguigu.ssyx.activity.controller;

import com.atguigu.ssyx.activity.service.CouponInfoService;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.activity.CouponInfo;
import com.atguigu.ssyx.vo.activity.CouponRuleVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 优惠券信息 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-07
 */
@RestController
@RequestMapping("/admin/activity/couponInfo")
//@CrossOrigin
public class CouponInfoController {

    @Autowired
    private CouponInfoService couponInfoService;

    @ApiOperation("分页查询优惠券")
    @GetMapping("{current}/{limit}")
    public Result<IPage<CouponInfo>> getPageList(@PathVariable Long current, //当前页码
                                                 @PathVariable Long limit //每页条数
    ) {
        //创建page对象, 传入分页信息
        Page<CouponInfo> page = new Page<>(current, limit);
        //调用service, 分页查询优惠券
        IPage<CouponInfo> result = couponInfoService.selectPageCouponInfo(page);

        //结果返回
        return Result.ok(result);
    }

    @ApiOperation("查询优惠券")
    @GetMapping("get/{id}")
    public Result<CouponInfo> get(@PathVariable Long id) {
        //调用service, 通过id查询优惠券信息
        CouponInfo couponInfo = couponInfoService.getCouponInfo(id);

        //结果返回
        return Result.ok(couponInfo);
    }

    @ApiOperation("保存优惠券")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody CouponInfo couponInfo) {
        //调用mp, 保存优惠券
        boolean isSuccess = couponInfoService.save(couponInfo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新优惠券")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody CouponInfo couponInfo) {
        //调用mp, 更新优惠券
        boolean isSuccess = couponInfoService.updateById(couponInfo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除优惠券")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //调用mp, 删除优惠券
        boolean isSuccess = couponInfoService.removeById(id);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除优惠券")
    @DeleteMapping("batchRemove")
    public Result<Boolean> batchRemove(@RequestBody List<Long> ids) {
        //调用mp, 批量删除优惠券
        boolean isSuccess = couponInfoService.removeByIds(ids);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("查询优惠券的规则数据")
    @GetMapping("findCouponRuleList/{id}")
    public Result<Map<String, Object>> findCouponRuleList(@PathVariable Long id) {
        //调用service, 查询当前优惠券的规则数据
        Map<String, Object> result = couponInfoService.findCouponRuleList(id);

        //查询结果返回
        return Result.ok(result);
    }

    @ApiOperation("添加优惠券的规则数据")
    @PostMapping("saveCouponRule")
    public Result<Boolean> saveCouponRule(@RequestBody CouponRuleVo couponRuleVo) {
        //调用service, 添加优惠券的规则数据
        boolean isSuccess = couponInfoService.saveCouponRule(couponRuleVo);

        //操作结果返回
        return Result.ok(isSuccess);
    }
}

