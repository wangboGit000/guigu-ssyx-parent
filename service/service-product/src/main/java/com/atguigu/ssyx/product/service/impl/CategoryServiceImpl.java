package com.atguigu.ssyx.product.service.impl;

import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.product.mapper.CategoryMapper;
import com.atguigu.ssyx.product.service.CategoryService;
import com.atguigu.ssyx.vo.product.CategoryQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 商品三级分类 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    //商品分类列表
    @Override
    public IPage<Category> selectPageCategory(Page<Category> page, CategoryQueryVo categoryQueryVo) {
        //获取用户输入的值
        String msg = categoryQueryVo.getName();

        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.like(StringUtils.isNotBlank(msg), Category::getName, msg);

        //调用mp执行sql, 并返回查询结果
        return baseMapper.selectPage(page, wrapper);
    }
}
