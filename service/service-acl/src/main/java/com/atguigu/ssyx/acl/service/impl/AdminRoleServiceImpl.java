package com.atguigu.ssyx.acl.service.impl;

import com.atguigu.ssyx.acl.mapper.AdminRoleMapper;
import com.atguigu.ssyx.acl.service.AdminRoleService;
import com.atguigu.ssyx.model.acl.AdminRole;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminRoleServiceImpl extends ServiceImpl<AdminRoleMapper, AdminRole> implements AdminRoleService {

    //给用户分配角色
    @Override
    @Transactional
    public Boolean saveAdminRole(Long adminId, Long[] roleId) {
        //创建mp条件对象
        LambdaQueryWrapper<AdminRole> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.eq(AdminRole::getAdminId, adminId);

        //执行sql, 删除当前用户分配角色
        baseMapper.delete(wrapper);

        //创建list集合, 存放当前用户分配的角色
        List<AdminRole> list = new ArrayList<>();
        //遍历id集合
        for (Long id : roleId) {
            //创建AdminRole对象, 并封装参数
            AdminRole adminRole = new AdminRole();
            adminRole.setRoleId(id);
            adminRole.setAdminId(adminId);

            //放入集合
            list.add(adminRole);
        }

        //掉用mp, 批量插入sql, 并返回操作结果
        return this.saveBatch(list);
    }
}
