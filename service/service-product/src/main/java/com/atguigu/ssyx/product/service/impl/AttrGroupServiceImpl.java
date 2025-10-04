package com.atguigu.ssyx.product.service.impl;

import com.atguigu.ssyx.model.product.AttrGroup;
import com.atguigu.ssyx.product.mapper.AttrGroupMapper;
import com.atguigu.ssyx.product.service.AttrGroupService;
import com.atguigu.ssyx.vo.product.AttrGroupQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 属性分组 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@Service
public class AttrGroupServiceImpl extends ServiceImpl<AttrGroupMapper, AttrGroup> implements AttrGroupService {

    //分页查询平台属性列表
    @Override
    public IPage<AttrGroup> selectPageAttrGroup(Page<AttrGroup> page, AttrGroupQueryVo attrGroupQueryVo) {
        //获取查询的条件值(用户输入的值)
        String name = attrGroupQueryVo.getName();

        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<AttrGroup> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.like(StringUtils.isNotBlank(name), AttrGroup::getName, name);

        //执行mp, 查询sql, 并将得到的IPage对象返回
        return baseMapper.selectPage(page, wrapper);
    }

    //查询全部平台属性列表(降序排列)
    @Override
    public List<AttrGroup> findAllList() {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<AttrGroup> wrapper = new LambdaQueryWrapper<>();
        //设置id为降序条件
        wrapper.orderByDesc(AttrGroup::getId);

        //执行查询, 返回结果
        return baseMapper.selectList(wrapper);
    }
}
