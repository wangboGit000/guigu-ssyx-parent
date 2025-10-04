package com.atguigu.ssyx.activity.service.impl;

import com.atguigu.ssyx.activity.mapper.CouponRangeMapper;
import com.atguigu.ssyx.activity.mapper.CouponUseMapper;
import com.atguigu.ssyx.activity.service.CouponRangeService;
import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.enums.CouponRangeType;
import com.atguigu.ssyx.enums.CouponStatus;
import com.atguigu.ssyx.model.activity.CouponInfo;
import com.atguigu.ssyx.activity.mapper.CouponInfoMapper;
import com.atguigu.ssyx.activity.service.CouponInfoService;
import com.atguigu.ssyx.model.activity.CouponRange;
import com.atguigu.ssyx.model.activity.CouponUse;
import com.atguigu.ssyx.model.order.CartInfo;
import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.vo.activity.CouponRuleVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 优惠券信息 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-07
 */
@Service
public class CouponInfoServiceImpl extends ServiceImpl<CouponInfoMapper, CouponInfo> implements CouponInfoService {

    @Autowired
    private CouponRangeMapper couponRangeMapper;

    @Autowired
    private CouponRangeService couponRangeService;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private CouponUseMapper couponUseMapper;

    //分页查询优惠券
    @Override
    public IPage<CouponInfo> selectPageCouponInfo(Page<CouponInfo> page) {
        //调用mp, 分页查询sql
        IPage<CouponInfo> couponInfoPage = baseMapper.selectPage(page, null);
        //将ipage转成list集合, 并循环遍历
        for (CouponInfo couponInfo : couponInfoPage.getRecords()) {
            //设置当前优惠券的类型
            couponInfo.setCouponTypeString(couponInfo.getCouponType().getComment());
            //获取当前优惠券的使用范围
            CouponRangeType rangeType = couponInfo.getRangeType();
            //如果当前优惠券有使用范围, 设置参数
            if (rangeType != null) couponInfo.setRangeTypeString(rangeType.getComment());
        }

        //返回查询结果
        return couponInfoPage;
    }

    //通过id查询优惠券信息
    @Override
    public CouponInfo getCouponInfo(Long id) {
        //调用mp, 查询优惠券
        CouponInfo couponInfo = baseMapper.selectById(id);
        //如果查不到, 抛出自定义异常
        if (couponInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //设置优惠券的类型
        couponInfo.setCouponTypeString(couponInfo.getCouponType().getComment());
        //获取当前优惠券的使用范围
        CouponRangeType rangeType = couponInfo.getRangeType();
        //如果当前优惠券有使用范围, 设置参数
        if (rangeType != null) couponInfo.setRangeTypeString(rangeType.getComment());

        //返回结果
        return couponInfo;
    }

    //查询优惠券的规则数据
    @Override
    public Map<String, Object> findCouponRuleList(Long id) {
        //调用mp, 查询优惠券
        CouponInfo couponInfo = baseMapper.selectById(id);
        //如果查不到, 抛出自定义异常
        if (couponInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //调用mp, 通过当前优惠券id, 查询优惠券的rangeId集合
        List<Long> rangeIdList = couponRangeMapper.selectObjs(new LambdaQueryWrapper<CouponRange>()
                        .select(CouponRange::getRangeId)
                        .eq(CouponRange::getCouponId, id))
                .stream()
                .map(obj -> (Long) obj)
                .collect(Collectors.toList());

        //创建map集合
        Map<String, Object> map = new HashMap<>();
        //如果rangeIdList是空(没查到), 返回空的map集合
        if (CollectionUtils.isEmpty(rangeIdList)) return map;

        //如果当前优惠券是sku
        if (couponInfo.getRangeType() == CouponRangeType.SKU) {
            //远程调用, 传入rangeIdList集合(如果是sku, 这里的rangeId就是skuId), 获取商品信息列表
            List<SkuInfo> skuInfoList = productFeignClient.findSkuInfoList(rangeIdList);
            //查询结果, 存入map集合
            map.put("skuInfoList", skuInfoList);
        } else if (couponInfo.getRangeType() == CouponRangeType.CATEGORY) {
            //如果当前优惠券是分类
            //远程调用, 传入rangeIdList集合(如果优惠券是分类, 这里的rangeId就是分类Id), 获取分类信息列表
            List<Category> categoryList = productFeignClient.findCategoryList(rangeIdList);
            //查询结果, 存入map集合
            map.put("categoryList", categoryList);
        }

        //返回当前优惠券的规则数据map(如果当前优惠券是sku, 返回sku信息; 如果是分类, 返回分类信息)
        return map;
    }

    //添加优惠券的规则数据
    @Override
    @Transactional
    public boolean saveCouponRule(CouponRuleVo couponRuleVo) {
        //获取要添加规则的优惠券id
        Long couponId = couponRuleVo.getCouponId();

        //创建优惠券对象
        CouponInfo couponInfo = new CouponInfo();
        //设置id, 并拷贝其他属性(用mp拷贝属性, 未考被的属性不会参与更新sql)
        couponInfo.setId(couponId);
        BeanUtils.copyProperties(couponRuleVo, couponInfo);

        //调用mp, 更新sql
        baseMapper.update(couponInfo, null);

        //调用mp, 删除当前优惠券以前的规则信息
        couponRangeMapper.delete(new LambdaQueryWrapper<CouponRange>()
                .eq(CouponRange::getCouponId, couponId));

        //添加当前优惠券新规则
        //获取当前优惠券要添加的新规则
        List<CouponRange> couponRangeList = couponRuleVo.getCouponRangeList();
        //遍历集合, 设置当前优惠券id属性
        for (CouponRange couponRange : couponRangeList) {
            couponRange.setCouponId(couponId);
        }

        //调用mp, 批量添加规则
        couponRangeService.saveBatch(couponRangeList);

        return true;
    }

    //通过商品id和用户id, 查询当前用户拥有当前商品的优惠券信息
    //(一个商品对应一种优惠券, 一种优惠券被多个用户拥有)
    @Override
    public List<CouponInfo> findCouponInfoList(Long skuId, Long userId) {
        //远程调用, 查询当前商品信息(商品信息有优惠券id)
        SkuInfo skuInfo = productFeignClient.getSkuInfo(skuId);
        //查不到, 返回null
        if (skuInfo == null) return null;

        //调用mybatis, 传入优惠券id, 商品id和当前用户id, 查询当前用户拥有当前商品的优惠券信息, 并将查到结果返回
        return baseMapper.selectCouponInfoList(skuId, skuInfo.getCategoryId(), userId);
    }

    //查询当前用户的购物车中的商品对应的优惠券列表
    @Override
    public List<CouponInfo> findCartCouponInfo(List<CartInfo> cartInfoList, Long userId) {
        //通过mybatis, 查询当前用户全部优惠券信息
        List<CouponInfo> couponInfoList = baseMapper.selectCartCouponInfoList(userId);
        //如果当前没有优惠券, 返回空集合
        if (CollectionUtils.isEmpty(couponInfoList)) return new ArrayList<>();

        //获取用户全部优惠券id集合
        List<Long> couponInfoIdList = couponInfoList.stream()
                .map(CouponInfo::getId)
                .collect(Collectors.toList());

        //调用mp, 查询用户拥有优惠券的全部规则
        List<CouponRange> couponRangeList = couponRangeMapper.selectList(new LambdaQueryWrapper<CouponRange>()
                .in(CouponRange::getCouponId, couponInfoIdList));
        //调用私有方法, 获取优惠券id, 对应的所有能够优惠的商品skuId(获取当前用户拥有的优惠券对应的能够优惠购物车的所有商品skuId)
        Map<Long, List<Long>> couponIdToSkuIdMap = this.findCouponIdToSkuIdMap(cartInfoList, couponRangeList);

        //定义一个变量, 用于记录最优选择的优惠券的金额
        BigDecimal reduceAmount = new BigDecimal(0);
        //定义一个优惠券信息, 用于记录优惠券最优选择
        CouponInfo maxCouponInfo = null;
        //遍历当前用户所有优惠券
        for (CouponInfo couponInfo : couponInfoList) {
            //如果当前优惠券是全场通用
            if (couponInfo.getRangeType() == CouponRangeType.ALL) {
                //调用私有方法, 获取购物车所有商品总金额
                BigDecimal cartInfoTotalAmount = this.computeTotalAmount(cartInfoList);

                //如果当前优惠券小于等于这个金额, 标记当前优惠券可以使用
                if (cartInfoTotalAmount.subtract(couponInfo.getAmount()).doubleValue() >= 0) couponInfo.setIsSelect(1);
            } else {
                //不是全场通用
                //通过优惠券id, 获取当前优惠券对应的所有可用商品skuId集合
                List<Long> currentSkuId = couponIdToSkuIdMap.get(couponInfo.getId());
                //通过优惠券skuId, 在购物车中筛选出这些商品信息
                List<CartInfo> currentCartInfoList = cartInfoList.stream()
                        .filter(cartInfo -> currentSkuId.contains(cartInfo.getSkuId()))
                        .collect(Collectors.toList());

                //调用私有方法, 计算这个优惠券对应商品的全部金额总和
                BigDecimal currentAmount = this.computeTotalAmount(currentCartInfoList);
                //如果当前优惠券金额小于等于这些商品总金额(商品总金额大于等于优惠券), 标记当前优惠券可以使用
                if (currentAmount.subtract(couponInfo.getAmount()).doubleValue() >= 0) couponInfo.setIsSelect(1);
            }

            //经过计算后, 查看当前优惠券是否可以使用, 如果可以使用, 判断当前优惠券减少的金额是否最大
            //(只要当前优惠券 - 之前最大的优惠券的值 > 0, 就说明当前优惠券是最优优惠券)
            if (couponInfo.getIsSelect() == 1 &&
                    couponInfo.getAmount().subtract(reduceAmount).doubleValue() > 0) {
                //将当前优惠券的值赋值给临时变量
                reduceAmount = couponInfo.getAmount();
                //记录当前优惠券为最优优惠券
                maxCouponInfo = couponInfo;
            }
        }
        //如果存在最优优惠券, 将这个优惠券最优属性设置为1
        if (maxCouponInfo != null) maxCouponInfo.setIsOptimal(1);

        //将当前标记完成的, 当前用户所有优惠券信息返回
        return couponInfoList;
    }

    //获取当前优惠券的信息, 能够优惠当前购物车的商品集合
    @Override
    public CouponInfo findRangeSkuIdList(List<CartInfo> cartInfoList, Long couponId) {
        //调用mp, 查询当前优惠券信息
        CouponInfo couponInfo = baseMapper.selectById(couponId);
        //查不到, 抛出自定义异常
        if (couponInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //调用mp, 查询当前优惠券的规则集合
        List<CouponRange> couponRangeList = couponRangeMapper.selectList(new LambdaQueryWrapper<CouponRange>()
                .eq(CouponRange::getCouponId, couponId));
        //调用私有方法, 查询这些规则, 对应的能够优惠购物车商品的集合
        //得到的map集合, key存放优惠券id, value存放能够优惠的对应购物车中商品的id
        Map<Long, List<Long>> couponIdToSkuIdMap = this.findCouponIdToSkuIdMap(cartInfoList, couponRangeList);

        //获取当前优惠券, 优惠的商品skuId集合
        List<Long> skuIdList = couponIdToSkuIdMap.get(couponId);
        //封装couponInfo优惠券对象里
        couponInfo.setSkuIdList(skuIdList);

        //封装完的优惠券对象返回
        return couponInfo;
    }

    //更新优惠券使用状态
    @Override
    public Boolean updateCouponInfoUseStatus(Long couponId, Long userId, Long orderId) {
        //调用mp, 通过优惠券id, 用户id, 查询当前用户优惠券信息
        CouponUse couponUse = couponUseMapper.selectOne(new LambdaQueryWrapper<CouponUse>()
                .eq(CouponUse::getCouponId, couponId)
                .eq(CouponUse::getUserId, userId)
                .eq(CouponUse::getCouponStatus, CouponStatus.NOT_USED));
        //如果找不到优惠券, 返回false
        if (couponUse == null) return false;

        //找到优惠券, 设置使用的订单id和状态为已使用
        couponUse.setOrderId(orderId);
        couponUse.setCouponStatus(CouponStatus.USED);

        //更新用户优惠券状态, 返回更新结果
        return couponUseMapper.updateById(couponUse) == 1;
    }

    //私有方法, 计算购物车所有商品的总金额
    private BigDecimal computeTotalAmount(List<CartInfo> cartInfoList) {
        BigDecimal total = new BigDecimal("0");
        for (CartInfo cartInfo : cartInfoList) {
            //是否选中
            if (cartInfo.getIsChecked().intValue() == 1) {
                BigDecimal itemTotal = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));
                total = total.add(itemTotal);
            }
        }
        return total;
    }

    //私有方法, 获取优惠券id, 对应购物车所有能够优惠的商品skuId
    private Map<Long, List<Long>> findCouponIdToSkuIdMap(List<CartInfo> cartInfoList,
                                                         List<CouponRange> couponRangeList) {
        //定义map集合, 用于返回的最终集合
        Map<Long, List<Long>> resultMap = new HashMap<>();

        //分组couponRangeList集合, 分成key为优惠券id, value为优惠券规则的map集合(一个优惠券对应一个或多个规则)
        Map<Long, List<CouponRange>> groupedMap = couponRangeList.stream()
                .collect(Collectors.groupingBy(CouponRange::getId));

        //遍历groupedMap集合
        for (Map.Entry<Long, List<CouponRange>> entry : groupedMap.entrySet()) {
            //获取当前的优惠券id
            Long couponId = entry.getKey();
            //获取当前优惠券对应的规则集合
            List<CouponRange> rangeList = entry.getValue();

            //定义set集合, 用于存放购物车中, 能够使用当前用户优惠券的商品id
            Set<Long> skuIdSet = new HashSet<>();
            //遍历购物车中所有商品
            for (CartInfo cartInfo : cartInfoList) {
                //遍历当前优惠券所有规则
                for (CouponRange couponRange : rangeList) {
                    //如果当前优惠券规则对应类型是商品(表示规则的rangeId是商品id), 那么规则的rangeId和当前商品skuId相等, 说明规则满足当前商品
                    if (couponRange.getRangeType() == CouponRangeType.SKU &&
                            couponRange.getRangeId().longValue() == cartInfo.getSkuId().longValue()) {
                        //当前商品具备当前用户优惠券使用条件, 将商品id放入set集合
                        skuIdSet.add(cartInfo.getSkuId());
                    } else if (couponRange.getRangeType() == CouponRangeType.CATEGORY &&
                            couponRange.getRangeId().longValue() == cartInfo.getCategoryId().longValue()) {
                        //如果规则对应是通用(表示规则的rangeId是分类id), rangeId和当前商品的通用id相等, 说明该规则可使用当前商品
                        //当前商品具备当前用户优惠券使用条件, 将商品id放入set集合
                        skuIdSet.add(cartInfo.getSkuId());
                    } else {
                        //如果当前规则是全场通用, 不用封装
                    }
                }
            }
            //将当前用户的优惠券id和能够优惠的商品id集合放入最终集合
            resultMap.put(couponId, new ArrayList<>(skuIdSet));
        }

        //结果返回
        return resultMap;
    }
}