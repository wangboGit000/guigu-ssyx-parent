package com.atguigu.ssyx.sys.service.impl;

import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.model.sys.RegionWare;
import com.atguigu.ssyx.sys.mapper.RegionWareMapper;
import com.atguigu.ssyx.sys.service.RegionWareService;
import com.atguigu.ssyx.vo.sys.RegionWareQueryVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 城市仓库关联表 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-03
 */
@Service
public class RegionWareServiceImpl extends ServiceImpl<RegionWareMapper, RegionWare> implements RegionWareService {

    //开通区域列表
    @Override
    public IPage<RegionWare> selectPageRegionWare(Page<RegionWare> page,
                                                  RegionWareQueryVo regionWareQueryVo) {
        //获取用户输入的值
        String msg = regionWareQueryVo.getKeyword();

        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<RegionWare> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.like(StringUtils.isNotBlank(msg), RegionWare::getRegionName, msg)
                .or()
                .like(StringUtils.isNotBlank(msg), RegionWare::getWareName, msg);

        //调用mp执行sql, 并返回查询结果
        return baseMapper.selectPage(page, wrapper);
    }

    //添加区域
    @Override
    public boolean saveRegionWare(RegionWare regionWare) {
        //通过开通区域的id, 查询当前区域是否已经添加
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<RegionWare> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.like(RegionWare::getRegionId, regionWare.getRegionId());

        //调用mp查询sql
        Integer count = baseMapper.selectCount(wrapper);
        //如果查到了, 抛出异常(提示该区域已开通)
        if (count > 0) throw new SsyxException(ResultCodeEnum.REGION_OPEN);

        //未开通, 插入数据
        int result = baseMapper.insert(regionWare);
        //返回结果
        return result > 0;
    }

    //更新开通区域状态
    @Override
    public boolean updateStatus(Long id, Integer status) {
        //创建更新wrapper, mp的条件对象
        LambdaUpdateWrapper<RegionWare> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(RegionWare::getId, id)
                .set(RegionWare::getStatus, status);

        //执行更新, 返回操作结果
        return this.update(wrapper);
    }
}
