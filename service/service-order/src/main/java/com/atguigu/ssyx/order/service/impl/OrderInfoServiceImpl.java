package com.atguigu.ssyx.order.service.impl;

import com.atguigu.ssyx.activity.client.ActivityFeignClient;
import com.atguigu.ssyx.cart.client.CartFeignClient;
import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.client.user.UserFeignClient;
import com.atguigu.ssyx.common.auth.AuthContextHolder;
import com.atguigu.ssyx.common.constant.RedisConst;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.common.utils.DateUtil;
import com.atguigu.ssyx.enums.*;
import com.atguigu.ssyx.model.activity.ActivityRule;
import com.atguigu.ssyx.model.activity.CouponInfo;
import com.atguigu.ssyx.model.order.CartInfo;
import com.atguigu.ssyx.model.order.OrderInfo;
import com.atguigu.ssyx.model.order.OrderItem;
import com.atguigu.ssyx.mq.constant.MqConst;
import com.atguigu.ssyx.mq.service.RabbitService;
import com.atguigu.ssyx.order.mapper.OrderInfoMapper;
import com.atguigu.ssyx.order.service.OrderInfoService;
import com.atguigu.ssyx.order.service.OrderItemService;
import com.atguigu.ssyx.vo.order.CartInfoVo;
import com.atguigu.ssyx.vo.order.OrderConfirmVo;
import com.atguigu.ssyx.vo.order.OrderSubmitVo;
import com.atguigu.ssyx.vo.order.OrderUserQueryVo;
import com.atguigu.ssyx.vo.product.SkuStockLockVo;
import com.atguigu.ssyx.vo.user.LeaderAddressVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundHashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * <p>
 * 订单 服务实现类
 * </p>
 *
 * @author atguigu
 * @since 2023-04-18
 */
@Service
public class OrderInfoServiceImpl extends ServiceImpl<OrderInfoMapper, OrderInfo> implements OrderInfoService {

    @Autowired
    private UserFeignClient userFeignClient;

    @Autowired
    private CartFeignClient cartFeignClient;

    @Autowired
    private ActivityFeignClient activityFeignClient;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private OrderItemService orderItemService;

    @Autowired
    private RedisTemplate redisTemplate;

    @Autowired
    private RabbitService rabbitService;

    //确认订单
    @Override
    public OrderConfirmVo confirmOrder(Long userId) {
        //远程调用, 查询用户提货点和团长信息
        LeaderAddressVo leaderAddressVo = userFeignClient.getUserAddressByUserId(userId);
        //如果找不到当前用户提货单和团长信息, 抛出异常
        if (leaderAddressVo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //远程调用, 获取购物车里面选中的商品
        List<CartInfo> cartInfoList = cartFeignClient.getCartCheckedList(userId);
        //如果当前用户没有选中商品, 抛出异常
        if (CollectionUtils.isEmpty(cartInfoList)) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //在redis库中, 标记一下当前订单, 设置有效时间24小时(用于避免后续用户重复生成订单)
        String orderNo = System.currentTimeMillis() + userId.toString();
        redisTemplate.opsForValue().set(RedisConst.ORDER_REPEAT + orderNo, orderNo,
                24, TimeUnit.HOURS);

        //远程调用获取购物车满足条件活动和优惠卷等信息
        OrderConfirmVo orderConfirmVo = activityFeignClient.findCartActivityAndCoupon(cartInfoList, userId);
        //封装提货点和团长信息, 和生成的订单号
        orderConfirmVo.setLeaderAddressVo(leaderAddressVo);
        orderConfirmVo.setOrderNo(orderNo);

        //封装完的订单返回
        return orderConfirmVo;
    }

    //生成订单
    @Override
    @Transactional
    public Long submitOrder(OrderSubmitVo orderParamVo) {
        //获取当前订单的orderNo
        String orderNo = orderParamVo.getOrderNo();
        //获取不到, 抛出自定义异常
        if (StringUtils.isEmpty(orderNo)) throw new SsyxException(ResultCodeEnum.ILLEGAL_REQUEST);

        //定义lua脚本, 如果orderNo在redis找的到删除(删除后返回1), 找不到返回0
        String script = "if(redis.call('get', KEYS[1]) == ARGV[1]) then return redis.call('del', KEYS[1]) else return 0 end";
        //执行redis的lua脚本
        Boolean flag = (Boolean) redisTemplate
                .execute(new DefaultRedisScript(script, Boolean.class), //指定执行的lua语句和返回类型
                        Arrays.asList(RedisConst.ORDER_REPEAT + orderNo), orderNo); //指定lua语句KEYS[1]和ARGV[1]的值
        //如果返回false, 说明这个订单已经生成过了, 抛出自定义异常
        if (!flag) throw new SsyxException(ResultCodeEnum.REPEAT_SUBMIT);

        //远程调用, 获取当前用户购物车中选中的商品集合
        List<CartInfo> cartInfoList = cartFeignClient.getCartCheckedList(orderParamVo.getUserId());
        //如果用户没有选中商品, 则不应该下单, 抛出异常
        if (CollectionUtils.isEmpty(cartInfoList)) throw new SsyxException(ResultCodeEnum.DATA_ERROR);
        //获取购物车中选中商品中的普通类型商品集合, 后续处理这些普通商品
        List<CartInfo> commonSkuList = cartInfoList.stream()
                .filter(cartInfo -> cartInfo.getSkuType().intValue() == SkuType.COMMON.getCode().intValue())
                .collect(Collectors.toList());

        //如果普通商品存在, 进行处理
        if (!CollectionUtils.isEmpty(commonSkuList)) {
            //将commonSkuList转成存放SkuStockLockVo的集合, 并设置商品skuId和商品数量
            List<SkuStockLockVo> commonStockLockVoList = commonSkuList.stream()
                    .map(item -> {
                        SkuStockLockVo skuStockLockVo = new SkuStockLockVo();
                        skuStockLockVo.setSkuId(item.getSkuId());
                        skuStockLockVo.setSkuNum(item.getSkuNum());
                        return skuStockLockVo;
                    }).collect(Collectors.toList());

            //远程调用, 判断普通商品是否满足库存数量, 如果不满足抛出自定义异常
            if (!productFeignClient.checkAndLock(commonStockLockVoList, orderNo))
                throw new SsyxException(ResultCodeEnum.ORDER_STOCK_FALL);
        }

        //调用方法, 添加两张表数据, 传入orderParamVo和用户确认商品的cartInfoList购物车
        Long orderId = this.saveOrder(orderParamVo, cartInfoList);

        //下单完成，删除购物车记录
        //发送mq消息
        rabbitService.sendMessage(MqConst.EXCHANGE_ORDER_DIRECT,
                MqConst.ROUTING_DELETE_CART,
                orderParamVo.getUserId());

        //将订单id返回
        return orderId;
    }

    //向两张表添加数据(order_info和order_item)
    @Transactional(rollbackFor = {Exception.class})//开启事务, rollbackFor = {Exception.class}表示任何异常都会触发事务机制
    public Long saveOrder(OrderSubmitVo orderParamVo,
                          List<CartInfo> cartInfoList) {
        //从threadLocal中, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //远程调用, 查询用户提货点和团长信息, 查不到抛出异常
        LeaderAddressVo leaderAddressVo = userFeignClient.getUserAddressByUserId(userId);
        if (leaderAddressVo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //调用私有方法, 计算营销活动后减少的金额
        Map<String, BigDecimal> activitySplitAmount = this.computeActivitySplitAmount(cartInfoList);
        //调用私有方法, 计算使用优惠券后减少的金额
        Map<String, BigDecimal> couponInfoSplitAmount = this.computeCouponInfoSplitAmount(cartInfoList, orderParamVo.getCouponId());

        //封装订单项数据
        //定义list集合
        List<OrderItem> orderItemList = new ArrayList<>();
        //遍历购车所有确认的商品
        for (CartInfo cartInfo : cartInfoList) {
            //创建OrderItem对象, 并封装数据
            OrderItem orderItem = new OrderItem();
            orderItem.setId(null);
            orderItem.setCategoryId(cartInfo.getCategoryId());
            //如果是普通商品, 封装setSkuType为普通; 不是, 封装setSkuType为秒杀
            if (cartInfo.getSkuType().intValue() == SkuType.COMMON.getCode()) {
                orderItem.setSkuType(SkuType.COMMON);
            } else {
                orderItem.setSkuType(SkuType.SECKILL);
            }
            orderItem.setSkuId(cartInfo.getSkuId());
            orderItem.setSkuName(cartInfo.getSkuName());
            orderItem.setSkuPrice(cartInfo.getCartPrice());
            orderItem.setImgUrl(cartInfo.getImgUrl());
            orderItem.setSkuNum(cartInfo.getSkuNum());
            orderItem.setLeaderId(orderParamVo.getLeaderId());

            //获取当前商品, 参与营销活动减免金额
            BigDecimal activityAmount = activitySplitAmount.get("activity:" + orderItem.getSkuId());
            //如果当前商品未见面, 设置减免金额为0, 并将结果封装到orderItem对象
            if (activityAmount == null) activityAmount = new BigDecimal(0);
            orderItem.setSplitActivityAmount(activityAmount);

            //获取当前商品, 使用优惠券后减免金额
            BigDecimal couponAmount = couponInfoSplitAmount.get("coupon:" + orderItem.getSkuId());
            //没有减免, 设置减免金额为0, 并将结果封装到orderItem对象
            if (couponAmount == null) couponAmount = new BigDecimal(0);
            orderItem.setSplitCouponAmount(couponAmount);

            //计算当前商品未使用优惠前的总金额(数量 × 价格)
            BigDecimal skuTotalAmount = orderItem.getSkuPrice().multiply(new BigDecimal(orderItem.getSkuNum()));
            //计算优惠之后金额(总金额 - 活动优惠 - 优惠前优惠), 并将结果封装到orderItem对象
            BigDecimal splitTotalAmount = skuTotalAmount.subtract(activityAmount).subtract(couponAmount);
            orderItem.setSplitTotalAmount(splitTotalAmount);

            //封装好的orderItem, 放入list集合
            orderItemList.add(orderItem);
        }

        //创建OrderInfo对象, 并封装各种属性值
        OrderInfo orderInfo = new OrderInfo();
        orderInfo.setUserId(userId);//用户id
        orderInfo.setOrderNo(orderParamVo.getOrderNo()); //订单号 唯一标识
        orderInfo.setOrderStatus(OrderStatus.UNPAID); //订单状态，生成成功未支付
        orderInfo.setLeaderId(orderParamVo.getLeaderId());//团长id
        orderInfo.setLeaderName(leaderAddressVo.getLeaderName());//团长名称
        orderInfo.setLeaderPhone(leaderAddressVo.getLeaderPhone());
        orderInfo.setTakeName(leaderAddressVo.getTakeName());
        orderInfo.setReceiverName(orderParamVo.getReceiverName());
        orderInfo.setReceiverPhone(orderParamVo.getReceiverPhone());
        orderInfo.setReceiverProvince(leaderAddressVo.getProvince());
        orderInfo.setReceiverCity(leaderAddressVo.getCity());
        orderInfo.setReceiverDistrict(leaderAddressVo.getDistrict());
        orderInfo.setReceiverAddress(leaderAddressVo.getDetailAddress());
        orderInfo.setWareId(cartInfoList.get(0).getWareId());
        orderInfo.setProcessStatus(ProcessStatus.UNPAID);

        //获取营销活动, 优惠的总金额
        BigDecimal activityAmount = activitySplitAmount.get("activity:total");
        if (null == activityAmount) activityAmount = new BigDecimal(0);

        //获取使用优惠前, 优惠的总金额
        BigDecimal couponAmount = couponInfoSplitAmount.get("coupon:total");
        if (null == couponAmount) couponAmount = new BigDecimal(0);

        //调用私有方法, 计算选中商品的总金额
        BigDecimal originalTotalAmount = this.computeTotalAmount(cartInfoList);
        //计算最终实际应该支付的钱
        BigDecimal totalAmount = originalTotalAmount.subtract(activityAmount).subtract(couponAmount);
        if (totalAmount.doubleValue() < 0) totalAmount = new BigDecimal(0);

        //计算团长佣金, 这里设置为0
        BigDecimal profitRate = new BigDecimal(0);
        //BigDecimal commissionAmount = orderInfo.getTotalAmount().multiply(profitRate);

        //封装这些值
        orderInfo.setActivityAmount(activityAmount);
        orderInfo.setCouponAmount(couponAmount);
        orderInfo.setOriginalTotalAmount(originalTotalAmount);
        orderInfo.setTotalAmount(totalAmount);
        orderInfo.setCommissionAmount(profitRate);

        //如果当前订单使用优惠卷，远程调用, 更新优惠卷状态
        if (orderInfo.getCouponId() != null) {
            Boolean flag = activityFeignClient.updateCouponInfoUseStatus(orderInfo.getCouponId(),
                    userId, orderInfo.getId());
            //优惠券使用失败, 抛出自定义异常
            if (!flag) throw new SsyxException(ResultCodeEnum.DATA_ERROR);
        }

        //调用mp, 插入订单到数据库(mp插入执行完, 生成的id, 会自动赋值orderInfo对象)
        baseMapper.insert(orderInfo);

        //给每个订单项, 设置订单id
        orderItemList.forEach(orderItem -> orderItem.setOrderId(orderInfo.getId()));
        //调用mp, 批量添加订单项
        orderItemService.saveBatch(orderItemList);

        //定义在redis库中hashMap的key名(临时存储用户购买的商品, 真正买完后再从临时存储取出放入永久存储, 然后清空临时存储)
        String orderSkuKey = RedisConst.ORDER_SKU_MAP + orderParamVo.getUserId();
        //获取redis库的map集合
        BoundHashOperations<String, String, Integer> hashOperations = redisTemplate.boundHashOps(orderSkuKey);

        //获取redis的hashMap集合中所有内容(查不到会返回空的map)
        Map<String, Integer> currentMap = hashOperations.entries();
        //创建最终存入redis的hashMap内容的集合
        Map<String, Integer> resultMap = new HashMap<>();

        //遍历用户选中的购物车商品
        for (CartInfo cartInfo : cartInfoList) {
            //获取当前商品skuId
            String skuId = cartInfo.getSkuId().toString();
            //获取当前商品已经添加的数量, 获取不到为0
            Integer skuNum = currentMap.getOrDefault(skuId, 0);
            //放入最终resultMap集合
            resultMap.put(cartInfo.getSkuId().toString(), cartInfo.getSkuNum() + skuNum);
        }
        //将物品重新添加redis的hashMap集合
        hashOperations.putAll(resultMap);
        //给当前hashMap, 设置在redis中有效期
        redisTemplate.expire(orderSkuKey, DateUtil.getCurrentExpireTimes(), TimeUnit.SECONDS);

        //返回订单id
        return orderInfo.getId();
    }

    //订单详情
    @Override
    public OrderInfo getOrderInfoById(Long orderId) {
        //执行mp, 根据orderId查询订单基本信息
        OrderInfo orderInfo = baseMapper.selectById(orderId);

        //执行mp, 查询当前订单所有订单项
        List<OrderItem> orderItemList = orderItemService.list(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderInfo.getId())
        );
        //查到的订单项列表, 封装到orderInfo订单对象中
        orderInfo.setOrderItemList(orderItemList);

        //将orderInfo返回
        return orderInfo;
    }

    //根据orderNo查询订单信息
    @Override
    public OrderInfo getOrderInfoByOrderNo(String orderNo) {
        //调用mp, 根据orderNo查询订单信息, 并查询结果返回
        return baseMapper.selectOne(new LambdaQueryWrapper<OrderInfo>()
                .eq(OrderInfo::getOrderNo, orderNo));
    }

    //订单支付成功，更新订单状态，扣减库存
    @Override
    public void orderPay(String orderNo) {
        //调用方法, 根据orderNo查询订单信息
        OrderInfo orderInfo = this.getOrderInfoByOrderNo(orderNo);
        //如果查不到订单信息, 或者订单状态不是待支付, 直接结束方法
        if (orderInfo == null || orderInfo.getOrderStatus() != OrderStatus.UNPAID) return;

        //设置orderInfo的订单状态和进度状态为待发货
        orderInfo.setOrderStatus(OrderStatus.WAITING_DELEVER);
        orderInfo.setProcessStatus(ProcessStatus.WAITING_DELEVER);

        //调用mp, 更新订单信息
        baseMapper.updateById(orderInfo);

        //调用mq, 扣减库存
        rabbitService.sendMessage(MqConst.EXCHANGE_ORDER_DIRECT,
                MqConst.ROUTING_MINUS_STOCK,
                orderNo);
    }

    //分页查询当前用户订单
    @Override
    public IPage<OrderInfo> getOrderInfoByUserIdPage(Page<OrderInfo> pageParam,
                                                     OrderUserQueryVo orderUserQueryVo) {
        //创建mp条件对象
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();
        //封装条件(用户id和订单状态, 查询当前用户当前状态的订单信息)
        wrapper.eq(OrderInfo::getUserId, orderUserQueryVo.getUserId())
                .eq(OrderInfo::getOrderStatus, orderUserQueryVo.getOrderStatus());

        //调用mp, 传入Page对象, 分页查询订单信息
        IPage<OrderInfo> pageModel = baseMapper.selectPage(pageParam, wrapper);

        //获取查询结果的list集合
        List<OrderInfo> orderInfoList = pageModel.getRecords();
        //遍历当前用户当前状态的每个订单
        for (OrderInfo orderInfo : orderInfoList) {
            //调用mp, 通过订单id, 查询当前订单的所有订单项
            List<OrderItem> orderItemList = orderItemService.list(
                    new LambdaQueryWrapper<OrderItem>()
                            .eq(OrderItem::getOrderId, orderInfo.getId())
            );
            //当前订单所有订单项封装到当前订单中
            orderInfo.setOrderItemList(orderItemList);
            //封装订单状态名
            orderInfo.getParam().put("orderStatusName", orderInfo.getOrderStatus().getComment());
        }

        //结果返回
        return pageModel;
    }

    //私有方法, 计算购物车总金额
    private BigDecimal computeTotalAmount(List<CartInfo> cartInfoList) {
        BigDecimal total = new BigDecimal(0);
        for (CartInfo cartInfo : cartInfoList) {
            BigDecimal itemTotal = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));
            total = total.add(itemTotal);
        }
        return total;
    }

    //私有方法, 计算营销活动后减少的金额
    private Map<String, BigDecimal> computeActivitySplitAmount(List<CartInfo> cartInfoParamList) {
        Map<String, BigDecimal> activitySplitAmountMap = new HashMap<>();

        //促销活动相关信息
        List<CartInfoVo> cartInfoVoList = activityFeignClient.findCartActivityList(cartInfoParamList);

        //活动总金额
        BigDecimal activityReduceAmount = new BigDecimal(0);
        if (!CollectionUtils.isEmpty(cartInfoVoList)) {
            for (CartInfoVo cartInfoVo : cartInfoVoList) {
                ActivityRule activityRule = cartInfoVo.getActivityRule();
                List<CartInfo> cartInfoList = cartInfoVo.getCartInfoList();
                if (null != activityRule) {
                    //优惠金额， 按比例分摊
                    BigDecimal reduceAmount = activityRule.getReduceAmount();
                    activityReduceAmount = activityReduceAmount.add(reduceAmount);
                    if (cartInfoList.size() == 1) {
                        activitySplitAmountMap.put("activity:" + cartInfoList.get(0).getSkuId(), reduceAmount);
                    } else {
                        //总金额
                        BigDecimal originalTotalAmount = new BigDecimal(0);
                        for (CartInfo cartInfo : cartInfoList) {
                            BigDecimal skuTotalAmount = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));
                            originalTotalAmount = originalTotalAmount.add(skuTotalAmount);
                        }
                        //记录除最后一项是所有分摊金额， 最后一项=总的 - skuPartReduceAmount
                        BigDecimal skuPartReduceAmount = new BigDecimal(0);
                        if (activityRule.getActivityType() == ActivityType.FULL_REDUCTION) {
                            for (int i = 0, len = cartInfoList.size(); i < len; i++) {
                                CartInfo cartInfo = cartInfoList.get(i);
                                if (i < len - 1) {
                                    BigDecimal skuTotalAmount = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));
                                    //sku分摊金额
                                    BigDecimal skuReduceAmount = skuTotalAmount.divide(originalTotalAmount, 2, RoundingMode.HALF_UP).multiply(reduceAmount);
                                    activitySplitAmountMap.put("activity:" + cartInfo.getSkuId(), skuReduceAmount);

                                    skuPartReduceAmount = skuPartReduceAmount.add(skuReduceAmount);
                                } else {
                                    BigDecimal skuReduceAmount = reduceAmount.subtract(skuPartReduceAmount);
                                    activitySplitAmountMap.put("activity:" + cartInfo.getSkuId(), skuReduceAmount);
                                }
                            }
                        } else {
                            for (int i = 0, len = cartInfoList.size(); i < len; i++) {
                                CartInfo cartInfo = cartInfoList.get(i);
                                if (i < len - 1) {
                                    BigDecimal skuTotalAmount = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));

                                    //sku分摊金额
                                    BigDecimal skuDiscountTotalAmount = skuTotalAmount.multiply(activityRule.getBenefitDiscount().divide(new BigDecimal("10")));
                                    BigDecimal skuReduceAmount = skuTotalAmount.subtract(skuDiscountTotalAmount);
                                    activitySplitAmountMap.put("activity:" + cartInfo.getSkuId(), skuReduceAmount);

                                    skuPartReduceAmount = skuPartReduceAmount.add(skuReduceAmount);
                                } else {
                                    BigDecimal skuReduceAmount = reduceAmount.subtract(skuPartReduceAmount);
                                    activitySplitAmountMap.put("activity:" + cartInfo.getSkuId(), skuReduceAmount);
                                }
                            }
                        }
                    }
                }
            }
        }
        activitySplitAmountMap.put("activity:total", activityReduceAmount);
        return activitySplitAmountMap;
    }

    //私有方法, 计算使用优惠券后减少的金额
    private Map<String, BigDecimal> computeCouponInfoSplitAmount(List<CartInfo> cartInfoList, Long couponId) {
        Map<String, BigDecimal> couponInfoSplitAmountMap = new HashMap<>();

        if (null == couponId) return couponInfoSplitAmountMap;
        CouponInfo couponInfo = activityFeignClient.findRangeSkuIdList(cartInfoList, couponId);

        if (null != couponInfo) {
            //sku对应的订单明细
            Map<Long, CartInfo> skuIdToCartInfoMap = new HashMap<>();
            for (CartInfo cartInfo : cartInfoList) {
                skuIdToCartInfoMap.put(cartInfo.getSkuId(), cartInfo);
            }
            //优惠券对应的skuId列表
            List<Long> skuIdList = couponInfo.getSkuIdList();
            if (CollectionUtils.isEmpty(skuIdList)) {
                return couponInfoSplitAmountMap;
            }
            //优惠券优化总金额
            BigDecimal reduceAmount = couponInfo.getAmount();
            if (skuIdList.size() == 1) {
                //sku的优化金额
                couponInfoSplitAmountMap.put("coupon:" + skuIdToCartInfoMap.get(skuIdList.get(0)).getSkuId(), reduceAmount);
            } else {
                //总金额
                BigDecimal originalTotalAmount = new BigDecimal(0);
                for (Long skuId : skuIdList) {
                    CartInfo cartInfo = skuIdToCartInfoMap.get(skuId);
                    BigDecimal skuTotalAmount = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));
                    originalTotalAmount = originalTotalAmount.add(skuTotalAmount);
                }
                //记录除最后一项是所有分摊金额， 最后一项=总的 - skuPartReduceAmount
                BigDecimal skuPartReduceAmount = new BigDecimal(0);
                if (couponInfo.getCouponType() == CouponType.CASH || couponInfo.getCouponType() == CouponType.FULL_REDUCTION) {
                    for (int i = 0, len = skuIdList.size(); i < len; i++) {
                        CartInfo cartInfo = skuIdToCartInfoMap.get(skuIdList.get(i));
                        if (i < len - 1) {
                            BigDecimal skuTotalAmount = cartInfo.getCartPrice().multiply(new BigDecimal(cartInfo.getSkuNum()));
                            //sku分摊金额
                            BigDecimal skuReduceAmount = skuTotalAmount.divide(originalTotalAmount, 2, RoundingMode.HALF_UP).multiply(reduceAmount);
                            couponInfoSplitAmountMap.put("coupon:" + cartInfo.getSkuId(), skuReduceAmount);

                            skuPartReduceAmount = skuPartReduceAmount.add(skuReduceAmount);
                        } else {
                            BigDecimal skuReduceAmount = reduceAmount.subtract(skuPartReduceAmount);
                            couponInfoSplitAmountMap.put("coupon:" + cartInfo.getSkuId(), skuReduceAmount);
                        }
                    }
                }
            }
            couponInfoSplitAmountMap.put("coupon:total", couponInfo.getAmount());
        }
        return couponInfoSplitAmountMap;
    }
}
