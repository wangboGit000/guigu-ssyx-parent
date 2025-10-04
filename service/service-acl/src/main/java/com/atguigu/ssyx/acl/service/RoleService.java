package com.atguigu.ssyx.acl.service;

import com.atguigu.ssyx.model.acl.Role;
import com.atguigu.ssyx.vo.acl.RoleQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.atguigu.ssyx.model.acl.Permission;

import java.util.List;
import java.util.Map;

//继承IService<Role>, 则表示该接口的实现类可以使用mp, 泛型里的Role表示使用mp时候, 操作的java对象
public interface RoleService extends IService<Role> {

    IPage<Role> selectRolePage(Page<Role> page, RoleQueryVo roleQueryVo);

    Map<String, List<Role>> getRoleByAdminId(Long adminId);

    List<Permission> toAssign(Long roleId);

    boolean updateAssign(Long roleId, Long[] permissionIds);
}
