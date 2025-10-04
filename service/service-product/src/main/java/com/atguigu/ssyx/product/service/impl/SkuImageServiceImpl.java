package com.atguigu.ssyx.product.service.impl;

import com.atguigu.ssyx.model.product.SkuImage;
import com.atguigu.ssyx.product.mapper.SkuImageMapper;
import com.atguigu.ssyx.product.service.SkuImageService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 商品图片 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@Service
public class SkuImageServiceImpl extends ServiceImpl<SkuImageMapper, SkuImage> implements SkuImageService {

    //获取sku图片列表
    @Override
    public List<SkuImage> getSkuImagesList(Long skuId) {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<SkuImage> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.eq(SkuImage::getSkuId, skuId);

        //查询sql. 结果返回
        return baseMapper.selectList(wrapper);
    }
}
