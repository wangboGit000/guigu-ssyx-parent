package com.atguigu.ssyx.activity.service.impl;

import com.atguigu.ssyx.activity.mapper.ActivityRuleMapper;
import com.atguigu.ssyx.activity.mapper.ActivitySkuMapper;
import com.atguigu.ssyx.activity.service.ActivityRuleService;
import com.atguigu.ssyx.activity.service.ActivitySkuService;
import com.atguigu.ssyx.activity.service.CouponInfoService;
import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.enums.ActivityType;
import com.atguigu.ssyx.model.activity.ActivityInfo;
import com.atguigu.ssyx.activity.mapper.ActivityInfoMapper;
import com.atguigu.ssyx.activity.service.ActivityInfoService;
import com.atguigu.ssyx.model.activity.ActivityRule;
import com.atguigu.ssyx.model.activity.ActivitySku;
import com.atguigu.ssyx.model.activity.CouponInfo;
import com.atguigu.ssyx.model.order.CartInfo;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.vo.activity.ActivityRuleVo;
import com.atguigu.ssyx.vo.order.CartInfoVo;
import com.atguigu.ssyx.vo.order.OrderConfirmVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 活动表 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-07
 */
@Service
public class ActivityInfoServiceImpl extends ServiceImpl<ActivityInfoMapper, ActivityInfo> implements ActivityInfoService {

    @Autowired
    private ActivityRuleMapper activityRuleMapper;

    @Autowired
    private ActivitySkuMapper activitySkuMapper;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private ActivityRuleService activityRuleService;

    @Autowired
    private ActivitySkuService activitySkuService;

    @Autowired
    private CouponInfoService couponInfoService;

    //获取购物车里面满足条件优惠卷和活动的信息
    @Override
    public OrderConfirmVo findCartActivityAndCoupon(List<CartInfo> cartInfoList, Long userId) {
        //调用私有方法, 获取当前购物车中, 商品最优活动规则
        List<CartInfoVo> cartInfoVoList = this.findCartActivityList(cartInfoList);
        //获取当前购物车商品, 进行最优活动后, 一共减少的钱(最优活动规则减少的金额)
        BigDecimal activityReduceAmount = cartInfoVoList.stream()
                .filter(cartInfoVo -> cartInfoVo.getActivityRule() != null)
                .map(cartInfoVo -> cartInfoVo.getActivityRule().getReduceAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        //调用couponInfoService, 查询当前用户所有优惠券列表, 并标记优惠券哪些可用, 哪张是最优优惠券
        List<CouponInfo> couponInfoList = couponInfoService.findCartCouponInfo(cartInfoList, userId);

        //定义最优优惠券减少的金额
        BigDecimal couponReduceAmount = new BigDecimal(0);
        //如果当前用户拥有优惠券(couponInfoList集合不为空)
        if (!CollectionUtils.isEmpty(couponInfoList)) {
            //得到最优优惠券的那张减免金额(一次购物车购物只用一张优惠券)
            couponReduceAmount = couponInfoList.stream()
                    .filter(couponInfo -> couponInfo.getIsOptimal() == 1)
                    .map(CouponInfo::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        //计算购物车商品原始总金额
        BigDecimal originalTotalAmount = cartInfoList.stream()
                .filter(cartInfo -> cartInfo.getIsChecked() == 1) //这个属性IsChecked = 1, 表示当前商品默认是结算的
                .map(cartInfo -> cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        //计算当前购物车, 参加最优活动和使用最优优惠券后的金额
        BigDecimal resultAmount = originalTotalAmount
                .subtract(activityReduceAmount)
                .subtract(couponReduceAmount);
        if (resultAmount.doubleValue() < 0) resultAmount = new BigDecimal(0);

        //创建最终返回的vo对象
        OrderConfirmVo orderConfirmVo = new OrderConfirmVo();
        //封装各种值
        orderConfirmVo.setCarInfoVoList(cartInfoVoList);
        orderConfirmVo.setActivityReduceAmount(activityReduceAmount);
        orderConfirmVo.setCouponInfoList(couponInfoList);
        orderConfirmVo.setCouponReduceAmount(couponReduceAmount);
        orderConfirmVo.setOriginalTotalAmount(originalTotalAmount);
        orderConfirmVo.setTotalAmount(resultAmount);

        //将vo返回
        return orderConfirmVo;
    }

    //获取购物车中商品对应的活动规则
    @Override
    public List<CartInfoVo> findCartInfoVoList(List<CartInfo> cartInfoList) {
        //调用私有方法, 获取购物车中商品对应的活动规则, 并返回
        return this.findCartActivityList(cartInfoList);
    }

    //私有方法, 获取购物车中商品对应的活动规则(CartInfoVo对象, 一个属性存规则, 一个属性存规则影响的商品;
    //有的商品没有活动规则)
    private List<CartInfoVo> findCartActivityList(List<CartInfo> cartInfoList) {
        //创建list集合, 用于最终返回的集合
        List<CartInfoVo> cartInfoVoList = new ArrayList<>();

        //获取购物车中, 所有的商品skuId
        List<Long> skuIds = cartInfoList.stream()
                .map(CartInfo::getSkuId)
                .collect(Collectors.toList());
        //如果购物车中没有商品, 直接返回空集合
        if (CollectionUtils.isEmpty(skuIds)) return cartInfoVoList;

        //调用mybatis, 查询当前所有商品对应的活动id信息(购物车的商品有的参加活动, 有的没有,
        //这里筛选出所有参加活动的商品的skuId和对应的活动activityId封装成ActivitySku对象)
        List<ActivitySku> activitySkuList = baseMapper.selectCartActivity(skuIds);

        //如果参加活动的商品是存在的
        if (!CollectionUtils.isEmpty(activitySkuList)) {
            //将得到的结果, 通过活动id进行分组(每个活动对应的商品skuId集合)
            Map<Long, Set<Long>> activityIdToSkuIdsMap = activitySkuList.stream()
                    .collect(Collectors.groupingBy(
                            ActivitySku::getActivityId,
                            Collectors.mapping(ActivitySku::getSkuId, Collectors.toSet())
                    ));

            //获取活动id集合
            Set<Long> activityIdSet = activityIdToSkuIdsMap.keySet();
            //创建mp条件对象
            LambdaQueryWrapper<ActivityRule> activityRuleWrapper = new LambdaQueryWrapper<>();
            //封装条件
            activityRuleWrapper.in(ActivityRule::getActivityId, activityIdSet)
                    .orderByDesc(ActivityRule::getConditionAmount)
                    .orderByDesc(ActivityRule::getConditionNum);

            //调用mp, 查询所有活动对应的规则信息(一个活动可能有多个规则)
            List<ActivityRule> activityRuleList = activityRuleMapper.selectList(activityRuleWrapper);
            //将得到的结果, 通过活动id进行分组(每个活动对应的规则集合)
            Map<Long, List<ActivityRule>> activityIdToActivityRulesMap = activityRuleList.stream()
                    .collect(Collectors.groupingBy(
                            ActivityRule::getActivityId));

            //遍历activityIdToSkuIdsMap(活动id和对应的商品集合的map集合)集合
            for (Map.Entry<Long, Set<Long>> entry : activityIdToSkuIdsMap.entrySet()) {
                //获取当前活动id
                Long activityId = entry.getKey();
                //获取当前活动对应的商品skuId集合
                Set<Long> currentSkuIds = entry.getValue();

                //通过currentSkuIds, 从购物车中, 获取对应的当前活动的商品信息的集合
                List<CartInfo> activityCartInfoList = cartInfoList.stream()
                        .filter(cartInfo ->
                                currentSkuIds.contains(cartInfo.getSkuId())).collect(Collectors.toList());
                //调用私有方法, 传入当前活动商品信息的集合, 获取当前活动的商品总金额
                BigDecimal amount = this.computeTotalAmount(activityCartInfoList);
                //调用私有方法, 获取当前活动对应的商品总数量
                int number = this.computeCartNum(activityCartInfoList);

                //获取当前活动对应的规则集合
                List<ActivityRule> currentRuleList = activityIdToActivityRulesMap.get(activityId);
                //获取当前活动的规则类型(获取第一个规则, 取出规则类型就是当前活动的规则类型)
                ActivityType activityType = currentRuleList.get(0).getActivityType();

                //定义当前活动, 满减最优结果对象ActivityRule
                ActivityRule activityRule = null;
                //获取当前活动最优规则
                //如果当前活动是满减类型
                if (activityType == ActivityType.FULL_REDUCTION) {
                    //调用私有方法, 传入总金额和当前活动规则, 获取满减最优规则
                    activityRule = this.computeFullReduction(amount, currentRuleList);
                } else {
                    //如果当前活动是满量类型
                    //调用私有方法, 获取满量最优规则
                    activityRule = this.computeFullDiscount(number, amount, currentRuleList);
                }

                //创建CartInfoVo对象
                CartInfoVo cartInfoVo = new CartInfoVo();
                //封装当前活动最优规则
                cartInfoVo.setActivityRule(activityRule);
                //封装当前活动, 对应购物车中的商品信息
                cartInfoVo.setCartInfoList(activityCartInfoList);

                //将vo放入最终的list集合
                cartInfoVoList.add(cartInfoVo);
            }
        }

        //获取所有参加活动的商品skuId的set集合
        Set<Long> skuIdSet = activitySkuList.stream()
                .map(ActivitySku::getSkuId)
                .collect(Collectors.toSet());
        //用购物车中全部商品的id集合 - skuIdSet(上边集合) = 未参加活动的商品id集合
        skuIds.removeAll(skuIdSet);

        //如果未参加活动商品是存在的
        if (!CollectionUtils.isEmpty(skuIds)) {
            //从购物车中, 筛选出未参加活动的商品信息
            List<CartInfo> noActivityCartInfoList = cartInfoList.stream()
                    .filter(cartInfo ->
                            skuIds.contains(cartInfo.getSkuId())).collect(Collectors.toList());

            //创建CartInfoVo对象
            CartInfoVo cartInfoVo = new CartInfoVo();
            //设置活动最优规则为null(没有规则)
            cartInfoVo.setActivityRule(null);
            //设置无规则购物车中, 对应的商品信息
            cartInfoVo.setCartInfoList(noActivityCartInfoList);

            //将vo放入最终的list集合
            cartInfoVoList.add(cartInfoVo);
        }

        //将存放活动规则和对应的商品信息的集合返回
        return cartInfoVoList;
    }

    //分页查询优惠券信息
    @Override
    public IPage<ActivityInfo> getPageActivity(Page<ActivityInfo> page) {
        //调用mp, 分页查询优惠券信息
        IPage<ActivityInfo> activityInfoPage = baseMapper.selectPage(page, null);
        //将ipge转换成list, 赋值优惠券类型名称
        for (ActivityInfo record : activityInfoPage.getRecords()) {
            //取出每个优惠券的类型, 赋值给activityTypeString属性
            record.setActivityTypeString(record.getActivityType().getComment());
        }

        //将分页结果ipage返回
        return activityInfoPage;
    }

    //查找当前活动的规则和影响的商品
    @Override
    public Map<String, Object> findActivityRuleList(Long id) {
        //定义map集合
        Map<String, Object> resultMap = new HashMap<>();

        //创建mp条件对象
        LambdaQueryWrapper<ActivityRule> activityRuleWrapper = new LambdaQueryWrapper<>();
        //封装条件
        activityRuleWrapper.eq(ActivityRule::getActivityId, id);

        //调用mp, 查询当前活动的所有规则
        List<ActivityRule> activityRules = activityRuleMapper.selectList(activityRuleWrapper);
        //查询到的活动规则放入map集合
        resultMap.put("activityRuleList", activityRules);

        //创建mp条件对象
        LambdaQueryWrapper<ActivitySku> ActivitySkuWrapper = new LambdaQueryWrapper<>();
        //封装条件
        ActivitySkuWrapper.select(ActivitySku::getSkuId)
                .eq(ActivitySku::getActivityId, id);

        //调用mp查询优惠券对应的商品id集合
        List<Long> skuIds = activitySkuMapper.selectList(ActivitySkuWrapper)
                .stream()
                .map(ActivitySku::getSkuId)
                .collect(Collectors.toList());
        //通过商品id集合, 远程调用, 查询当前商品信息
        List<SkuInfo> skuInfoList = productFeignClient.findSkuInfoList(skuIds);
        //查到的商品信息放入map集合
        resultMap.put("skuInfoList", skuInfoList);

        //将封装好的map返回
        return resultMap;
    }

    //查询营销数据和优惠卷
    @Override
    public Map<String, Object> findActivityAndCoupon(Long skuId, Long userId) {
        //调用mybatis, 查询当前商品对应活动的所有规则(一个商品对应多个活动, 一个活动对应多个规则, 所以一个商品对应多个规则)
        List<ActivityRule> activityRuleList = activityRuleMapper.selectBySkuIdActivityRules(skuId);

        //调用service, 通过商品id和用户id, 查询当前用户拥有当前商品的优惠券信息
        List<CouponInfo> couponInfoList = couponInfoService.findCouponInfoList(skuId, userId);

        //创建map集合
        Map<String, Object> resultMap = new HashMap<>();
        //将查到的信息放入map集合
        resultMap.put("activityRuleList", activityRuleList);
        resultMap.put("couponInfoList", couponInfoList);

        //封装好的map返回
        return resultMap;
    }

    //添加活动规则和活动影响的商品
    @Override
    @Transactional
    public Boolean saveActivityRule(ActivityRuleVo activityRuleVo) {
        //获取当前活动的id
        Long activityId = activityRuleVo.getActivityId();

        //创建mp条件对象, 并设置条件, 执行sql(删除当前活动id对应的规则)
        activityRuleMapper.delete(new LambdaQueryWrapper<ActivityRule>().eq(ActivityRule::getActivityId, activityId));
        //创建mp条件对象, 并设置条件, 执行sql(删除当前活动id对应的商品)
        activitySkuMapper.delete(new LambdaQueryWrapper<ActivitySku>().eq(ActivitySku::getActivityId, activityId));

        //调用mp, 获取当前活动的类型
        ActivityInfo activityInfo = baseMapper.selectById(activityId);
        //获取不到, 抛出异常
        if (activityInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);
        //获取当前活动类型
        ActivityType activityType = activityInfo.getActivityType();

        //获取要添加的活动的规则集合
        List<ActivityRule> activityRuleList = activityRuleVo.getActivityRuleList();
        //遍历集合, 设置活动id和活动类型
        for (ActivityRule activityRule : activityRuleList) {
            activityRule.setActivityId(activityId);
            activityRule.setActivityType(activityType);
        }

        //调用mp, 批量插入规则(如果插入集合是空的, mp会先判断集合是不是空, 如果是空的直接返回true)
        //mp插入失败会自动抛出异常
        activityRuleService.saveBatch(activityRuleList);

        //获取要添加的活动影响的商品集合
        List<ActivitySku> activitySkuList = activityRuleVo.getActivitySkuList();
        //遍历集合, 设置活动id
        for (ActivitySku activitySku : activitySkuList) {
            activitySku.setActivityId(activityId);
        }

        //调用mp, 批量插入活动影响的商品关系列表
        activitySkuService.saveBatch(activitySkuList);

        return true;
    }

    //模糊查询可添加活动的商品
    @Override
    public List<SkuInfo> findSkuInfoByKeyword(String keyword) {
        //远程调用, 模糊查询全部商品
        List<SkuInfo> skuInfoByKeyword = productFeignClient.findSkuInfoByKeyword(keyword);
        //如果查到集合是空的, 直接返回(CollectionUtils.isEmpty()这个方法判断集合是空的或者不存在返回true)
        if (CollectionUtils.isEmpty(skuInfoByKeyword)) return skuInfoByKeyword;

        //获取查询到的商品全部id
        List<Long> skuIdList = skuInfoByKeyword.stream()
                .map(SkuInfo::getId)
                .collect(Collectors.toList());

        //创建最终可添加活动的商品集合
        List<SkuInfo> resultList = new ArrayList<>();

        //调用mapper, 查询已经添加过活动的商品id, 并转成set集合
        Set<Long> existSkuIdSet = new HashSet<>(baseMapper.existSkuIds(skuIdList));
        //遍历skuInfoByKeyword, 全部商品
        for (SkuInfo skuInfo : skuInfoByKeyword) {
            //将existSkuIdSet集合不存在的商品, 放入最终集合
            if (!existSkuIdSet.contains(skuInfo.getId())) resultList.add(skuInfo);
        }

        //返回最终集合
        return resultList;
    }

    //查询每件商品对应的规则信息集合
    @Override
    public Map<Long, List<String>> findActivity(List<Long> skuIdList) {
        //创建map集合, 用于封装最终返回的结果
        Map<Long, List<String>> result = new HashMap<>();
        //遍历商品id集合
        for (Long skuId : skuIdList) {
            //调用mapper, 通过商品id, 查询对应的规则集合
            List<ActivityRule> activityRule = baseMapper.findActivityRule(skuId);
            //如果当前商品查询规则是空的, 跳过这次循环, 查询下一个商品
            if (CollectionUtils.isEmpty(activityRule)) continue;

            //将activityRule集合转成, 只存有规则描述的集合
            List<String> ruleDescList = activityRule
                    .stream()
                    .map(this::getRuleDesc) //通过私有方法, 设置每个规则描述
                    .collect(Collectors.toList());

            //将当前商品和对应的规则描述, 放入map集合
            result.put(skuId, ruleDescList);
        }

        //将map返回
        return result;
    }

    //私有方法, 计算满量打折最优规则
    private ActivityRule computeFullDiscount(Integer totalNum, BigDecimal totalAmount, List<ActivityRule> activityRuleList) {
        ActivityRule optimalActivityRule = null;
        //该活动规则skuActivityRuleList数据，已经按照优惠金额从大到小排序了
        for (ActivityRule activityRule : activityRuleList) {
            //如果订单项购买个数大于等于满减件数，则优化打折
            if (totalNum.intValue() >= activityRule.getConditionNum()) {
                BigDecimal skuDiscountTotalAmount = totalAmount.multiply(activityRule.getBenefitDiscount().divide(new BigDecimal("10")));
                BigDecimal reduceAmount = totalAmount.subtract(skuDiscountTotalAmount);
                activityRule.setReduceAmount(reduceAmount);
                optimalActivityRule = activityRule;
                break;
            }
        }
        if (null == optimalActivityRule) {
            //如果没有满足条件的取最小满足条件的一项
            optimalActivityRule = activityRuleList.get(activityRuleList.size() - 1);
            optimalActivityRule.setReduceAmount(new BigDecimal("0"));
            optimalActivityRule.setSelectType(1);

            StringBuffer ruleDesc = new StringBuffer()
                    .append("满")
                    .append(optimalActivityRule.getConditionNum())
                    .append("元打")
                    .append(optimalActivityRule.getBenefitDiscount())
                    .append("折，还差")
                    .append(totalNum - optimalActivityRule.getConditionNum())
                    .append("件");
            optimalActivityRule.setRuleDesc(ruleDesc.toString());
        } else {
            StringBuffer ruleDesc = new StringBuffer()
                    .append("满")
                    .append(optimalActivityRule.getConditionNum())
                    .append("元打")
                    .append(optimalActivityRule.getBenefitDiscount())
                    .append("折，已减")
                    .append(optimalActivityRule.getReduceAmount())
                    .append("元");
            optimalActivityRule.setRuleDesc(ruleDesc.toString());
            optimalActivityRule.setSelectType(2);
        }
        return optimalActivityRule;
    }

    //私有方法, 计算满减最优规则
    private ActivityRule computeFullReduction(BigDecimal totalAmount, List<ActivityRule> activityRuleList) {
        ActivityRule optimalActivityRule = null;
        //该活动规则skuActivityRuleList数据，已经按照优惠金额从大到小排序了
        for (ActivityRule activityRule : activityRuleList) {
            //如果订单项金额大于等于满减金额，则优惠金额
            if (totalAmount.compareTo(activityRule.getConditionAmount()) > -1) {
                //优惠后减少金额
                activityRule.setReduceAmount(activityRule.getBenefitAmount());
                optimalActivityRule = activityRule;
                break;
            }
        }
        if (null == optimalActivityRule) {
            //如果没有满足条件的取最小满足条件的一项
            optimalActivityRule = activityRuleList.get(activityRuleList.size() - 1);
            optimalActivityRule.setReduceAmount(new BigDecimal("0"));
            optimalActivityRule.setSelectType(1);

            StringBuffer ruleDesc = new StringBuffer()
                    .append("满")
                    .append(optimalActivityRule.getConditionAmount())
                    .append("元减")
                    .append(optimalActivityRule.getBenefitAmount())
                    .append("元，还差")
                    .append(totalAmount.subtract(optimalActivityRule.getConditionAmount()))
                    .append("元");
            optimalActivityRule.setRuleDesc(ruleDesc.toString());
        } else {
            StringBuffer ruleDesc = new StringBuffer()
                    .append("满")
                    .append(optimalActivityRule.getConditionAmount())
                    .append("元减")
                    .append(optimalActivityRule.getBenefitAmount())
                    .append("元，已减")
                    .append(optimalActivityRule.getReduceAmount())
                    .append("元");
            optimalActivityRule.setRuleDesc(ruleDesc.toString());
            optimalActivityRule.setSelectType(2);
        }
        return optimalActivityRule;
    }

    //私有方法, 计算购物车总金额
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

    //私有方法, 计算购物车商品总数量
    private int computeCartNum(List<CartInfo> cartInfoList) {
        int total = 0;
        for (CartInfo cartInfo : cartInfoList) {
            //是否选中
            if (cartInfo.getIsChecked().intValue() == 1) {
                total += cartInfo.getSkuNum();
            }
        }
        return total;
    }

    //私有方法, 构造规则名称
    private String getRuleDesc(ActivityRule activityRule) {
        ActivityType activityType = activityRule.getActivityType();
        StringBuffer ruleDesc = new StringBuffer();
        if (activityType == ActivityType.FULL_REDUCTION) {
            ruleDesc
                    .append("满")
                    .append(activityRule.getConditionAmount())
                    .append("元减")
                    .append(activityRule.getBenefitAmount())
                    .append("元");
        } else {
            ruleDesc
                    .append("满")
                    .append(activityRule.getConditionNum())
                    .append("元打")
                    .append(activityRule.getBenefitDiscount())
                    .append("折");
        }
        return ruleDesc.toString();
    }
}
