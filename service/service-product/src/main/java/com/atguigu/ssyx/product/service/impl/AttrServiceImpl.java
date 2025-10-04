package com.atguigu.ssyx.product.service.impl;

import com.atguigu.ssyx.model.product.Attr;
import com.atguigu.ssyx.product.mapper.AttrMapper;
import com.atguigu.ssyx.product.service.AttrService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 商品属性 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@Service
public class AttrServiceImpl extends ServiceImpl<AttrMapper, Attr> implements AttrService {

    //根据分组id查询属性列表
    @Override
    public List<Attr> getListByGroupId(Long groupId) {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<Attr> wrapper = new LambdaQueryWrapper<>();
        //设置查询条件
        wrapper.eq(Attr::getAttrGroupId, groupId);

        //执行mp查询sql, 返回结果
        return baseMapper.selectList(wrapper);
    }
}
