package com.atguigu.ssyx.acl.service.impl;

import com.atguigu.ssyx.acl.mapper.PermissionMapper;
import com.atguigu.ssyx.acl.mapper.RoleMapper;
import com.atguigu.ssyx.acl.service.AdminRoleService;
import com.atguigu.ssyx.acl.service.RolePermissionService;
import com.atguigu.ssyx.acl.service.RoleService;
import com.atguigu.ssyx.model.acl.AdminRole;
import com.atguigu.ssyx.model.acl.Permission;
import com.atguigu.ssyx.model.acl.Role;
import com.atguigu.ssyx.model.acl.RolePermission;
import com.atguigu.ssyx.vo.acl.RoleQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//继承mp的ServiceImpl<RoleMapper, Role>, 并指定mapper和操作的java对象, 可以减少mp使用时的代码量
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {

    @Autowired
    private AdminRoleService adminRoleService;

    @Autowired
    private PermissionMapper permissionMapper;

    @Autowired
    private RolePermissionService rolePermissionService;

    //通过角色名, 使用mp进行分页模糊查询, 返回IPage查询结果
    @Override
    public IPage<Role> selectRolePage(Page<Role> page, RoleQueryVo roleQueryVo) {
        //获取角色名称(条件的值)
        String roleName = roleQueryVo.getRoleName();

        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();
        //如果传来的roleName不为空, 则作为wrapper条件
        wrapper.like(StringUtils.isNotBlank(roleName), Role::getRoleName, roleName);

        //调用mapper, 传入page和条件wrapper, 查询sql, 并将查询到的IPage对象结果返回
        return baseMapper.selectPage(page, wrapper);
    }

    //查询数据库所有角色和当前用户分配的角色
    @Override
    public Map<String, List<Role>> getRoleByAdminId(Long adminId) {
        //调用mp, 查询数据库所有角色
        List<Role> allRolesList = baseMapper.selectList(null);

        //创建mp条件对象
        LambdaQueryWrapper<AdminRole> wrapper = new LambdaQueryWrapper<>();
        //设置查询的字段和查询条件
        wrapper.select(AdminRole::getRoleId)
                .eq(AdminRole::getAdminId, adminId);

        //调用mp, 查询当前用户分配的角色id
        List<Long> adminRoleIdsList = adminRoleService.listObjs(wrapper, obj -> (Long) obj);

        //创建新的list集合, 保存当前用户分配的角色
        List<Role> assingRolesList = new ArrayList<>();
        //遍历allRolesList所有角色, 将当前用户分配的角色放入list
        for (Role role : allRolesList) {
            if (adminRoleIdsList.contains(role.getId())) assingRolesList.add(role);
        }

        //创建map, 并设置参数
        HashMap<String, List<Role>> map = new HashMap<>();
        map.put("allRolesList", allRolesList);
        map.put("assignRoles", assingRolesList);

        //返回map
        return map;
    }

    //获取角色分配的菜单
    @Override
    public List<Permission> toAssign(Long roleId) {
        //创建mp条件对象
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        //设置参数
        wrapper.inSql(Permission::getId,
                "select permission_id from role_permission where role_id = " + roleId +
                        " and is_deleted = 0");

        //查到结果返回
        return permissionMapper.selectList(wrapper);
    }

    //更新角色分配的菜单
    @Override
    @Transactional
    public boolean updateAssign(Long roleId, Long[] permissionIds) {
        //先删除当前角色分配的菜单
        //创建mp条件对象
        LambdaQueryWrapper<RolePermission> deleteWrapper = new LambdaQueryWrapper<>();
        //设置条件
        deleteWrapper.eq(RolePermission::getRoleId, roleId);

        //执行sql
        rolePermissionService.remove(deleteWrapper);

        //然后插入分配的菜单
        //创建插入的集合
        List<RolePermission> saveList = new ArrayList<>();
        //循环遍历菜单id
        for (Long permissionId : permissionIds) {
            //创建RolePermission对象
            RolePermission rolePermission = new RolePermission();
            //设置参数
            rolePermission.setRoleId(roleId);
            rolePermission.setPermissionId(permissionId);

            //放入集合
            saveList.add(rolePermission);
        }

        //调用mp, 批量插入, 并返回操作结果
        return rolePermissionService.saveBatch(saveList);
    }
}
