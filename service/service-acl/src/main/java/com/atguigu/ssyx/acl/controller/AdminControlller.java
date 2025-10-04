package com.atguigu.ssyx.acl.controller;

import com.atguigu.ssyx.acl.service.AdminRoleService;
import com.atguigu.ssyx.acl.service.AdminService;
import com.atguigu.ssyx.acl.service.RoleService;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.common.utils.MD5;
import com.atguigu.ssyx.model.acl.Admin;
import com.atguigu.ssyx.model.acl.Role;
import com.atguigu.ssyx.vo.acl.AdminQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Api(tags = "用户接口")
/*@RestController这个注解 = @Controller注解＋@ResponseBody注解, 也就是在这个类下所有的方法都自动添加@ResponseBody注解*/
/*当方法上有@ResponseBody注解的时候, return返回的就不再是逻辑字符名称, 而是普通的字符串*/
@RestController
@RequestMapping("/admin/acl/user")
//@CrossOrigin //解决跨域问题
public class AdminControlller {

    @Autowired
    private AdminService adminService;

    @Autowired
    private RoleService roleService;

    @Autowired
    private AdminRoleService adminRoleService;

    @ApiOperation("为用户进行角色分配")
    @PostMapping("doAssign")
    public Result<Boolean> doAssign(@RequestParam Long adminId,
                           @RequestParam Long[] roleId) {
        //调用service, 给用户分配角色
        Boolean isSuccess = adminRoleService.saveAdminRole(adminId, roleId);

        //操作结果返回
        return Result.ok(isSuccess);
    }


    @ApiOperation("查询用户所有角色")
    @GetMapping("toAssign/{adminId}")
    public Result<Map<String, List<Role>>> toAssing(@PathVariable Long adminId) {
        //调用service, 查询数据库所有角色和当前用户分配的角色
        Map<String, List<Role>> map = roleService.getRoleByAdminId(adminId);

        //查到结果返回
        return Result.ok(map);
    }

    @ApiOperation("用户列表")
    @GetMapping("{current}/{limit}")
    public Result<IPage<Admin>> list(@PathVariable Long current, //当前页码
                                     @PathVariable Long limit, //每页条数
                                     AdminQueryVo adminQueryVo) {
        //创建page分页对象, 并传入分页信息
        Page<Admin> page = new Page<>(current, limit);
        //调用service, 分页查询, 返回ipage对象
        IPage<Admin> result = adminService.selectPageUser(page, adminQueryVo);

        //查到结果返回
        return Result.ok(result);
    }

    @ApiOperation("根据ID获取用户")
    @GetMapping("get/{id}")
    public Result<Admin> get(@PathVariable Long id) {
        //执行mp, 通过id查询用户
        Admin admin = adminService.getById(id);

        //查到结果返回
        return Result.ok(admin);
    }

    @ApiOperation("保存用户")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody Admin admin) {
        //获取用户密码, 并使用MD5加密
        String passWordMD5 = MD5.encrypt(admin.getPassword());
        //加密好的密码放入admin
        admin.setPassword(passWordMD5);
        //执行mp, 保存新用户
        boolean isSuccess = adminService.save(admin);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新用户")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody Admin admin) {
        //执行mp, 通过id更新用户
        boolean isSuccess = adminService.updateById(admin);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("根据id删除用户")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //执行mp, 通过id删除用户
        boolean isSuccess = adminService.removeById(id);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除")
    @DeleteMapping("batchRemove")
    public Result<Boolean> batchRemove(@RequestBody List<Long> ids) {
        //执行mp, 批量删除多个用户
        boolean isSuccess = adminService.removeByIds(ids);

        //返回操作结果
        return Result.ok(isSuccess);
    }
}
