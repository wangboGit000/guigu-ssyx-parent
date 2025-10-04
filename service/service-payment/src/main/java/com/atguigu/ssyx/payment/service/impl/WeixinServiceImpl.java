package com.atguigu.ssyx.payment.service.impl;

import com.atguigu.ssyx.common.constant.RedisConst;
import com.atguigu.ssyx.model.order.PaymentInfo;
import com.atguigu.ssyx.payment.service.PaymentInfoService;
import com.atguigu.ssyx.payment.service.WeixinService;
import com.atguigu.ssyx.payment.utils.ConstantPropertiesUtils;
import com.atguigu.ssyx.payment.utils.HttpClient;
import com.atguigu.ssyx.vo.user.UserLoginVo;
import com.github.wxpay.sdk.WXPayUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class WeixinServiceImpl implements WeixinService {

    @Autowired
    private PaymentInfoService paymentInfoService;

    @Autowired
    private RedisTemplate redisTemplate;

    //调用微信支付系统生成预付单(未真正付款)
    @Override
    public Map<String, String> createJsapi(String orderNo) {
        //调用paymentInfoService, 通过订单号, 查询预支付订单
        PaymentInfo paymentInfo = paymentInfoService.getPaymentInfoByOrderNo(orderNo);
        //如果查不到, 调用paymentInfoService, 生成预支付订单
        if (paymentInfo == null) paymentInfo = paymentInfoService.savePaymentInfo(orderNo);

        //创建map集合, 封装微信支付系统接口需要的参数
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("appid", ConstantPropertiesUtils.APPID);
        paramMap.put("mch_id", ConstantPropertiesUtils.PARTNER);
        paramMap.put("nonce_str", WXPayUtil.generateNonceStr());
        paramMap.put("body", paymentInfo.getSubject());
        paramMap.put("out_trade_no", paymentInfo.getOrderNo());
        int totalFee = paymentInfo.getTotalAmount().multiply(new BigDecimal(100)).intValue();
        paramMap.put("total_fee", String.valueOf(totalFee));
        paramMap.put("spbill_create_ip", "127.0.0.1");
        paramMap.put("notify_url", ConstantPropertiesUtils.NOTIFYURL);
        paramMap.put("trade_type", "JSAPI");

        //从redis库, 获取当前用户登录信息
        UserLoginVo userLoginVo = (UserLoginVo) redisTemplate.opsForValue()
                .get(RedisConst.USER_LOGIN_KEY_PREFIX + paymentInfo.getUserId());
        //如果能获取到, 且openid是存在的, 封装到paramMap里
        if (userLoginVo != null && !StringUtils.isEmpty(userLoginVo.getOpenId())) {
            paramMap.put("openid", userLoginVo.getOpenId());
        } else {
            //获取不到, 封装管理员的openid
            paramMap.put("openid", "odo3j4q2KskkbbW-krfE-cAxUnzU1");
        }

        //创建自定义的HttpClient, 设置微信支付的调用接口的url
        HttpClient client = new HttpClient("https://api.mch.weixin.qq.com/pay/unifiedorder");
        try {
            //设置paramMap参数(将paramMap转成xml格式传入HttpClient)
            client.setXmlParam(WXPayUtil.generateSignedXml(paramMap, ConstantPropertiesUtils.PARTNERKEY));
            //支持Https
            client.setHttps(true);
            //发送请求
            client.post();

            //获取调用微信支付系统接口之后，返回结果的预付单标识prepay_id(xml格式)
            String xml = client.getContent();
            //将xml格式转成Map集合
            Map<String, String> resultMap = WXPayUtil.xmlToMap(xml);

            //创建map集合, 封装需要数据, 包含预付单标识prepay_id
            Map<String, String> parameterMap = new HashMap<>();
            String prepayId = String.valueOf(resultMap.get("prepay_id"));
            String packages = "prepay_id=" + prepayId;
            parameterMap.put("appId", ConstantPropertiesUtils.APPID);
            parameterMap.put("nonceStr", resultMap.get("nonce_str"));
            parameterMap.put("package", packages);
            parameterMap.put("signType", "MD5");
            parameterMap.put("timeStamp", String.valueOf(new Date().getTime()));

            //通过工具, 将封装完的parameterMap集合, 生成一个签名
            String sign = WXPayUtil.generateSignature(parameterMap, ConstantPropertiesUtils.PARTNERKEY);

            //创建最终返回的集合
            Map<String, String> result = new HashMap<>();
            //封装生成的签名
            result.put("paySign", sign);
            //封装其他属性参数
            result.put("timeStamp", parameterMap.get("timeStamp"));
            result.put("nonceStr", parameterMap.get("nonceStr"));
            result.put("signType", "MD5");
            result.put("package", packages);

            //结果返回
            return result;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    //调用微信支付系统接口查询订单支付状态
    @Override
    public Map<String, String> queryPayStatus(String orderNo) {
        //创建map集合, 封装各种数据
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("appid", ConstantPropertiesUtils.APPID);
        paramMap.put("mch_id", ConstantPropertiesUtils.PARTNER);
        paramMap.put("out_trade_no", orderNo);
        paramMap.put("nonce_str", WXPayUtil.generateNonceStr());

        //创建自定义的HttpClient, 设置微信支付调用接口的url
        HttpClient client = new HttpClient("https://api.mch.weixin.qq.com/pay/orderquery");
        try {
            //将封装的paramMap, 转成xml, 设置到HttpClient
            client.setXmlParam(WXPayUtil.generateSignedXml(paramMap, ConstantPropertiesUtils.PARTNERKEY));
            //支持Https
            client.setHttps(true);
            //发送请求
            client.post();

            //得到返回结果
            String xml = client.getContent();
            //将得到结果xml转成map集合, 并返回
            return WXPayUtil.xmlToMap(xml);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
