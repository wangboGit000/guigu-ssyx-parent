package com.atguigu.ssyx.acl.controller;

import com.atguigu.ssyx.acl.service.RoleService;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.acl.Role;
import com.atguigu.ssyx.vo.acl.RoleQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.atguigu.ssyx.model.acl.Permission;

import java.util.List;

@Api(tags = "角色接口")
@RestController
@RequestMapping("/admin/acl/role")
//@CrossOrigin //跨域
public class RoleController {

    @Autowired
    private RoleService roleService;

    @ApiOperation("角色分页查询")
    @GetMapping("{current}/{limit}")
    //这里用的get请求, 因此RoleQueryVo对象前面不需要添加@RequestBody注解
    public Result<IPage<Role>> pageList(@PathVariable Long current, //当前页码
                                        @PathVariable Long limit, //每页条数
                                        RoleQueryVo roleQueryVo) {
        //创建mp的分页对象page, 传入当前页码和每页条数
        Page<Role> page = new Page<>(current, limit);
        //调用service, 传入page对象和roleQueryVo条件对象吗分页查询
        IPage<Role> roleIPage = roleService.selectRolePage(page, roleQueryVo);

        //查询结果返回
        return Result.ok(roleIPage);
    }

    @ApiOperation("保存新角色")
    @PostMapping("save")
    //前端传来json对象(除get请求), 必须加@RequestBody注解, 让json转换成字符串, 再由boot转成对应的对象
    public Result<Boolean> save(@RequestBody Role role) {
        //调用service, 通过mp执行新增sql(虽然service调用, 实际也是mapper执行), 返回执行结果
        boolean isSuccess = roleService.save(role);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("通过id, 获取角色")
    @GetMapping("get/{id}")
    public Result<Role> get(@PathVariable Long id) {
        //执行mp的通过id查询Role对象sql
        Role role = roleService.getById(id);

        //结果返回
        return Result.ok(role);
    }

    @ApiOperation("更新角色")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody Role role) {
        //执行mp的通过id更新Role对象sql
        boolean isSuccess = roleService.updateById(role);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除角色")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //执行mp的通过id删除Role对象sql
        boolean isSuccess = roleService.removeById(id);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除角色")
    @DeleteMapping("batchRemove")
    public Result<Boolean> batchRemove(@RequestBody List<Long> ids) {
        //执行mp的通过ids批量删除Role对象sql
        boolean isSuccess = roleService.removeByIds(ids);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("获取角色分配的菜单")
    @GetMapping("toAssign/{roleId}")
    public Result<List<Permission>> toAssign(@PathVariable Long roleId) {
        //调用service, 查询当前角色分配的菜单
        List<Permission> rolePermissionList = roleService.toAssign(roleId);

        //返回查询结果
        return Result.ok(rolePermissionList);
    }

    @ApiOperation("更新角色分配的菜单")
    @PutMapping("updateAssign")
    public Result<Boolean> updateAssign(@RequestParam Long roleId,
                                        @RequestParam Long[] permissionIds) {
        //调用service, 更新当前角色分配的菜单
        boolean isSuccess = roleService.updateAssign(roleId, permissionIds);

        //返回操作结果
        return Result.ok(isSuccess);
    }
}
