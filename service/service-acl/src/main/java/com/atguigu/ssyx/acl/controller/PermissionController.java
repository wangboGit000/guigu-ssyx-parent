package com.atguigu.ssyx.acl.controller;

import com.atguigu.ssyx.acl.service.PermissionService;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.acl.Permission;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/acl/permission")
@Api(tags = "菜单管理")
//@CrossOrigin //跨域
public class PermissionController {

    @Autowired
    private PermissionService permissionService;

    @ApiOperation("获取菜单列表(层级表示)")
    @GetMapping
    public Result<List<Permission>> list() {
        //调用service, 查询全部菜单, 并层级表示
        List<Permission> list = permissionService.queryAllPermission();

        //查询结果返回
        return Result.ok(list);
    }

    @ApiOperation("保存菜单")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody Permission permission) {
        //调用mp, 将菜单保存数据库
        boolean isSuccess = permissionService.save(permission);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新菜单")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody Permission permission) {
        //调用mp, 通过id, 更新菜单
        boolean isSuccess = permissionService.updateById(permission);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除菜单")
    @DeleteMapping("/remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //调用service, 删除当前菜单和它的子菜单
        boolean isSuccess = permissionService.removeChildById(id);

        //操作结果返回
        return Result.ok(isSuccess);
    }
}
