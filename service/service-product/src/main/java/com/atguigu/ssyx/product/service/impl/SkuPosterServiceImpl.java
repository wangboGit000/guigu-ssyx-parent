package com.atguigu.ssyx.product.service.impl;

import com.atguigu.ssyx.model.product.SkuPoster;
import com.atguigu.ssyx.product.mapper.SkuPosterMapper;
import com.atguigu.ssyx.product.service.SkuPosterService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 商品海报表 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@Service
public class SkuPosterServiceImpl extends ServiceImpl<SkuPosterMapper, SkuPoster> implements SkuPosterService {

    //获取sku海报列表
    @Override
    public List<SkuPoster> getSkuPosterList(Long skuId) {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<SkuPoster> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.eq(SkuPoster::getSkuId, skuId);

        //查询sql. 结果返回
        return baseMapper.selectList(wrapper);
    }
}
