package com.atguigu.ssyx.sys.service.impl;

import com.atguigu.ssyx.model.sys.Region;
import com.atguigu.ssyx.sys.mapper.RegionMapper;
import com.atguigu.ssyx.sys.service.RegionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 地区表 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-03
 */
@Service
public class RegionServiceImpl extends ServiceImpl<RegionMapper, Region> implements RegionService {

    //根据区域关键字, 查询区域列表
    @Override
    public List<Region> findRegionList(String keyword) {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<Region> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.like(Region::getName, keyword);

        //查询sql, 返回结果
        return baseMapper.selectList(wrapper);
    }
}
