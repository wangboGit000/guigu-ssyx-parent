package com.atguigu.ssyx.product.service.impl;

import com.atguigu.ssyx.common.constant.RedisConst;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.model.product.SkuAttrValue;
import com.atguigu.ssyx.model.product.SkuImage;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.model.product.SkuPoster;
import com.atguigu.ssyx.mq.constant.MqConst;
import com.atguigu.ssyx.mq.service.RabbitService;
import com.atguigu.ssyx.product.mapper.SkuInfoMapper;
import com.atguigu.ssyx.product.service.SkuAttrValueService;
import com.atguigu.ssyx.product.service.SkuImageService;
import com.atguigu.ssyx.product.service.SkuInfoService;
import com.atguigu.ssyx.product.service.SkuPosterService;
import com.atguigu.ssyx.vo.product.SkuInfoQueryVo;
import com.atguigu.ssyx.vo.product.SkuInfoVo;
import com.atguigu.ssyx.vo.product.SkuStockLockVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * sku信息 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@Service
public class SkuInfoServiceImpl extends ServiceImpl<SkuInfoMapper, SkuInfo> implements SkuInfoService {

    @Autowired
    private SkuPosterService skuPosterService;

    @Autowired
    private SkuAttrValueService skuAttrValueService;

    @Autowired
    private SkuImageService skuImageService;

    @Autowired
    private RabbitService rabbitService;

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private RedisTemplate redisTemplate;

    //扣减库存
    @Override
    public void minusStock(String orderNo) {
        //从redis库中, 获取当前用户锁定的库存
        List<SkuStockLockVo> skuStockLockVos =
                (List<SkuStockLockVo>) redisTemplate.opsForValue().get(RedisConst.SROCK_INFO + orderNo);

        //如果skuStockLockVos集合不是空的, 调用mybatis, 执行sql, 批量扣减库存
        if (!CollectionUtils.isEmpty(skuStockLockVos)) baseMapper.minusStocks(skuStockLockVos);

        //删除redis库锁定的当前用户的库存记录
        redisTemplate.delete(RedisConst.SROCK_INFO + orderNo);
    }

    //验证和锁定库存
    @Override
    @Transactional
    public Boolean checkAndLock(List<SkuStockLockVo> skuStockLockVoList, String orderNo) {
        //如果传来的需要验证的商品不存在, 抛出异常
        if (CollectionUtils.isEmpty(skuStockLockVoList)) throw new SsyxException(ResultCodeEnum.DATA_ERROR);
        //遍历所有商品, 每件商品调用私有方法, 验证和锁定库存
        for (SkuStockLockVo skuStockLockVo : skuStockLockVoList) this.checkLock(skuStockLockVo);

        //如果有一个商品, 库存数量或其他原因无法购买, 返回true
        boolean flag = skuStockLockVoList.stream()
                .anyMatch(skuStockLockVo -> !skuStockLockVo.getIsLock());
        //如果无法购买, 将所有已经锁定的商品数量, 全部解锁
        if (flag) {
            //筛选出所有已经锁定的商品集合
            List<SkuStockLockVo> isLockSkuVoList = skuStockLockVoList.stream()
                    .filter(vo -> Boolean.TRUE.equals(vo.getIsLock()))
                    .collect(Collectors.toList());

            //如果isLockSkuVoList不是空的, 调用mybatis, 执行sql, 消除之前所有锁定的商品
            if (!CollectionUtils.isEmpty(isLockSkuVoList)) baseMapper.unlockStocks(isLockSkuVoList);

            //返回失败
            return false;
        }

        //如果库存数量足够, 将商品集合放入redis库, 用于后续处理, 并返回成功
        redisTemplate.opsForValue().set(RedisConst.SROCK_INFO + orderNo, skuStockLockVoList);
        return true;
    }

    //验证和锁定当前商品的库存
    private void checkLock(SkuStockLockVo skuStockLockVo) {
        //定义一个当前商品的公平锁(公平锁的特点就是, 等待时间最长的最先获取锁), 这里只是定义锁, 还未获取锁
        RLock fairLock = redissonClient.getFairLock(RedisConst.SKUKEY_PREFIX + skuStockLockVo.getSkuId());
        //调用方法, 获取并上锁, 如果获取不到就等待
        fairLock.lock();

        try {
            //调用mybatis, 验证当前购买数量是否符合库存数量, 传入当前商品id和数量, 执行sql验证
            SkuInfo skuInfo = baseMapper.checkStock(skuStockLockVo.getSkuId(), skuStockLockVo.getSkuNum());
            //获取不到当前商品信息, 说明当前商品在库存中数量不满足, 直接结束方法
            if (skuInfo == null) return;

            //如果有满足库存, 调用mybatis, 将当前用户购买的商品数量记录在锁定库存里, 执行sql, 返回成功更新的条数
            Integer count = baseMapper.lockStock(skuStockLockVo.getSkuId(), skuStockLockVo.getSkuNum());
            //更新成功, 设置商品IsLock属性为true
            if (count == 1) skuStockLockVo.setIsLock(true);
        } finally {
            //不管是否有异常, 都将锁释放
            fairLock.unlock();
        }
    }

    //sku列表分页查询
    @Override
    public IPage<SkuInfo> selectPageSkuInfo(Page<SkuInfo> page, SkuInfoQueryVo skuInfoQueryVo) {
        //获取用户输入的值
        String skuType = skuInfoQueryVo.getSkuType();
        String keyword = skuInfoQueryVo.getKeyword();
        Long categoryId = skuInfoQueryVo.getCategoryId();

        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<SkuInfo> wrapper = new LambdaQueryWrapper<>();
        //封装查询属性
        wrapper.like(com.baomidou.mybatisplus.core.toolkit.StringUtils.isNotBlank(skuType), SkuInfo::getSkuType, skuType)
                .like(StringUtils.isNotBlank(keyword), SkuInfo::getSkuName, keyword)
                .eq(ObjectUtils.isNotNull(categoryId), SkuInfo::getCategoryId, categoryId);

        //调用mp, 查询sql, 返回结果
        return baseMapper.selectPage(page, wrapper);
    }

    //保存sku信息(保存4张表)
    @Override
    @Transactional
    public boolean saveSkuInfo(SkuInfoVo skuInfoVo) {
        //创建SkuInfo对象
        SkuInfo skuInfo = new SkuInfo();
        //通过工具, 拷贝skuInfoVo到skuInfo
        BeanUtils.copyProperties(skuInfoVo, skuInfo);

        //调用mp, 插入sql
        int count = baseMapper.insert(skuInfo);
        if (count <= 0) throw new SsyxException(ResultCodeEnum.FAIL);

        //添加sku属性内容
        this.saveSkuInfoProperty(skuInfoVo);
        //全部执行成功返回true
        return true;
    }

    //获取sku信息
    @Override
    public SkuInfoVo getSkuInfoVo(Long id) {
        //调用mp. 通过id, 获取SkuInfo对象
        SkuInfo skuInfo = baseMapper.selectById(id);

        //调用service, 获取sku海报列表
        List<SkuPoster> skuPosterList = skuPosterService.getSkuPosterList(id);
        //调用service, 获取sku属性值列表
        List<SkuAttrValue> skuAttrValueList = skuAttrValueService.getSkuAttrValueList(id);
        //调用service, 获取sku图片列表
        List<SkuImage> skuImageList = skuImageService.getSkuImagesList(id);

        //创建vo对象, 并封装
        SkuInfoVo skuInfoVo = new SkuInfoVo();
        BeanUtils.copyProperties(skuInfo, skuInfoVo);

        skuInfoVo.setSkuPosterList(skuPosterList);
        skuInfoVo.setSkuAttrValueList(skuAttrValueList);
        skuInfoVo.setSkuImagesList(skuImageList);

        //返回vo对象
        return skuInfoVo;
    }

    //删除sku信息
    @Override
    public boolean removeSkuInfo(Long id) {
        //调用mp, 删除sql(没数据无需删除)
        int count = baseMapper.deleteById(id);
        if (count <= 0) throw new SsyxException(ResultCodeEnum.FAIL);

        //通过skuId, 删除当前sku信息的其他属性
        this.removeSkuInfoProperty(id);

        //返回true
        return true;
    }

    //批量删除sku信息
    @Override
    public boolean batchRemove(List<Long> ids) {
        //批量删除SkuInfo, 如果没删除的内容返回false即可
        if (!this.removeByIds(ids)) return false;

        //调用service, 批量删除sku的属性列表
        //调用mp, 批量删除sku海报列表(传入wrapper, mp的条件对象)
        skuPosterService.remove(new LambdaQueryWrapper<SkuPoster>().in(SkuPoster::getSkuId, ids));
        //调用mp, 批量删除sku属性值列表(传入wrapper, mp的条件对象)
        skuAttrValueService.remove(new LambdaQueryWrapper<SkuAttrValue>().in(SkuAttrValue::getSkuId, ids));
        //调用mp, 批量删除sku图片列表(传入wrapper, mp的条件对象)
        skuImageService.remove(new LambdaQueryWrapper<SkuImage>().in(SkuImage::getSkuId, ids));

        return true;
    }

    //商品上架
    @Override
    public boolean publish(Long id, Integer status) {
        //创建更新wrapper, mp的条件对象
        LambdaUpdateWrapper<SkuInfo> wrapper = new LambdaUpdateWrapper<>();
        //封装条件
        wrapper.eq(SkuInfo::getId, id)
                .set(SkuInfo::getPublishStatus, status);

        //mq处理
        //判断商品上架或者下架, 调用mq
        if (status == 1) {
            //如果status = 1, 商品上架(交给mq处理)
            rabbitService.sendMessage(MqConst.EXCHANGE_GOODS_DIRECT,
                    MqConst.ROUTING_GOODS_UPPER,
                    id);
        } else {
            //商品下架(交给mq处理)
            rabbitService.sendMessage(MqConst.EXCHANGE_GOODS_DIRECT,
                    MqConst.ROUTING_GOODS_LOWER,
                    id);
        }

        //更新sql商品状态, 返回结果
        return this.update(wrapper);
    }

    //审核商品
    @Override
    public boolean check(Long id, Integer status) {
        //创建更新wrapper, mp的条件对象
        LambdaUpdateWrapper<SkuInfo> wrapper = new LambdaUpdateWrapper<>();
        //封装条件
        wrapper.eq(SkuInfo::getId, id)
                .set(SkuInfo::getCheckStatus, status);

        //更新sql,返回结果
        return this.update(wrapper);
    }

    //新人专享
    @Override
    public boolean isNewPerson(Long id, Integer status) {
        //创建更新wrapper, mp的条件对象
        LambdaUpdateWrapper<SkuInfo> wrapper = new LambdaUpdateWrapper<>();
        //封装条件
        wrapper.eq(SkuInfo::getId, id)
                .set(SkuInfo::getIsNewPerson, status);

        //更新sql,返回结果
        return this.update(wrapper);
    }

    //模糊查询商品信息
    @Override
    public List<SkuInfo> findSkuInfoByKeyword(String keyword) {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<SkuInfo> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.like(SkuInfo::getSkuName, keyword);

        //调用mp, 查询sql, 并返回
        return baseMapper.selectList(wrapper);
    }

    //获取新人专享商品列表(获取前三个)
    @Override
    public List<SkuInfo> findNewPersonSkuInfoList() {
        //创建wrapper, mp的条件对象
        LambdaQueryWrapper<SkuInfo> wrapper = new LambdaQueryWrapper<>();
        //封装条件
        wrapper.eq(SkuInfo::getIsNewPerson, 1) //这里IsNewPerson为1, 表示是新人专享商品
                .eq(SkuInfo::getPublishStatus, 1) //这里PublishStatus为1, 表示当前商品已上架
                .orderByDesc(SkuInfo::getStock);  //这里按照库存降序排列

        //创建page分页对象, 指定第1页, 每页3条数据(查前三条)
        Page<SkuInfo> page = new Page<>(1, 3);
        //调用mp, 查询sql, 查询新人专享商品库存最多的前三件, 得到结果转成list集合返回
        return baseMapper.selectPage(page, wrapper).getRecords();
    }

    //更新sku信息
    @Override
    @Transactional
    public boolean updateSkuInfoVo(SkuInfoVo skuInfoVo) {
        //创建SkuInfo对象, 并拷贝属性
        SkuInfo skuInfo = new SkuInfo();
        BeanUtils.copyProperties(skuInfoVo, skuInfo);

        //调用mp, 更新sql(即便skuInfo的属性和数据库对应值完全一样, 那么执行更新后的count也是1, 除非找不到数据或其他情况才可能是0)
        int count = baseMapper.updateById(skuInfo);
        if (count <= 0) throw new SsyxException(ResultCodeEnum.FAIL);

        //通过skuId, 删除当前sku信息的其他属性
        this.removeSkuInfoProperty(skuInfo.getId());

        //添加sku属性内容
        this.saveSkuInfoProperty(skuInfoVo);

        //全部执行成功返回true
        return true;
    }

    //抽取公共方法, 添加sku属性内容
    private void saveSkuInfoProperty(SkuInfoVo skuInfoVo) {
        //获取skuInfoVo中属性
        //获取海报列表
        List<SkuPoster> skuPosterList = skuInfoVo.getSkuPosterList();
        //获取属性值
        List<SkuAttrValue> skuAttrValueList = skuInfoVo.getSkuAttrValueList();
        //获取图片
        List<SkuImage> skuImagesList = skuInfoVo.getSkuImagesList();

        //获取sku的id
        Long skuId = skuInfoVo.getId();

        //如果skuPosterList不是空, 插入数据库
        if (!CollectionUtils.isEmpty(skuPosterList)) {
            //循环集合, 保存id
            for (SkuPoster skuPoster : skuPosterList) skuPoster.setSkuId(skuId);

            //调用mp, 批量插入数据库
            boolean isSuccess = skuPosterService.saveBatch(skuPosterList);
            if (!isSuccess) throw new SsyxException(ResultCodeEnum.FAIL);
        }

        //如果skuAttrValueList不是空, 插入数据库
        if (!CollectionUtils.isEmpty(skuAttrValueList)) {
            //循环集合, 保存id
            for (SkuAttrValue skuAttrValue : skuAttrValueList) skuAttrValue.setSkuId(skuId);

            //调用mp, 批量插入数据库
            boolean isSuccess = skuAttrValueService.saveBatch(skuAttrValueList);
            if (!isSuccess) throw new SsyxException(ResultCodeEnum.FAIL);
        }

        //如果skuImagesList不是空, 插入数据库
        if (!CollectionUtils.isEmpty(skuImagesList)) {
            //循环集合, 保存id
            for (SkuImage skuImage : skuImagesList) skuImage.setSkuId(skuId);

            //调用mp, 批量插入数据库
            boolean isSuccess = skuImageService.saveBatch(skuImagesList);
            if (!isSuccess) throw new SsyxException(ResultCodeEnum.FAIL);
        }
    }

    //抽取公共方法, 删除sku属性内容
    private void removeSkuInfoProperty(Long skuId) {
        //通过skuId, 删除当前sku信息的其他属性
        //调用mp, 删除sku海报列表(传入wrapper, mp的条件对象)
        skuPosterService.remove(new LambdaQueryWrapper<SkuPoster>().eq(SkuPoster::getSkuId, skuId));
        //调用mp, 删除sku属性值列表(传入wrapper, mp的条件对象)
        skuAttrValueService.remove(new LambdaQueryWrapper<SkuAttrValue>().eq(SkuAttrValue::getSkuId, skuId));
        //调用mp, 删除sku图片列表(传入wrapper, mp的条件对象)
        skuImageService.remove(new LambdaQueryWrapper<SkuImage>().eq(SkuImage::getSkuId, skuId));
    }
}
