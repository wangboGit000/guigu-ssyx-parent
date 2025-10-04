package com.atguigu.ssyx.acl.service.impl;

import com.atguigu.ssyx.acl.mapper.AdminMapper;
import com.atguigu.ssyx.acl.service.AdminService;
import com.atguigu.ssyx.model.acl.Admin;
import com.atguigu.ssyx.vo.acl.AdminQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class AdminServiceImpl extends ServiceImpl<AdminMapper, Admin> implements AdminService {

    //分页查询后台用户列表
    @Override
    public IPage<Admin> selectPageUser(Page<Admin> page, AdminQueryVo adminQueryVo) {
        //获取查询条件: 用户名和姓名
        String username = adminQueryVo.getUsername();
        String name = adminQueryVo.getName();

        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<Admin> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.eq(StringUtils.isNotBlank(username), Admin::getUsername, username);
        wrapper.eq(StringUtils.isNotBlank(name), Admin::getName, name);

        //调用mapper, 分页查询, 返回查到的结果
        return baseMapper.selectPage(page, wrapper);
    }
}
