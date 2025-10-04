package com.atguigu.ssyx.user.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.atguigu.ssyx.common.constant.RedisConst;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.common.utils.JwtHelper;
import com.atguigu.ssyx.enums.UserType;
import com.atguigu.ssyx.enums.user.Leader;
import com.atguigu.ssyx.enums.user.User;
import com.atguigu.ssyx.enums.user.UserDelivery;
import com.atguigu.ssyx.user.mapper.LeaderMapper;
import com.atguigu.ssyx.user.mapper.UserDeliveryMapper;
import com.atguigu.ssyx.user.mapper.UserMapper;
import com.atguigu.ssyx.user.service.UserService;
import com.atguigu.ssyx.user.utils.ConstantPropertiesUtil;
import com.atguigu.ssyx.user.utils.HttpClientUtils;
import com.atguigu.ssyx.vo.user.LeaderAddressVo;
import com.atguigu.ssyx.vo.user.UserLoginVo;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private UserDeliveryMapper userDeliveryMapper;

    @Autowired
    private LeaderMapper leaderMapper;

    @Autowired
    private RedisTemplate redisTemplate;

    //微信登录小程序
    @Override
    public Map<String, Object> loginWx(String code) {
        //获取微信的id和密钥
        String wxOpenAppId = ConstantPropertiesUtil.WX_OPEN_APP_ID;
        String wxOpenAppSecret = ConstantPropertiesUtil.WX_OPEN_APP_SECRET;

        //设置访问微信, get请求的url地址
        StringBuffer sbUrl = new StringBuffer()
                .append("https://api.weixin.qq.com/sns/jscode2session")
                .append("?appid=%s")
                .append("&secret=%s")
                .append("&js_code=%s")
                .append("&grant_type=authorization_code");
        //给%s占位符设置值, 分别是: 微信小程序id, 密钥和用户的临时code
        String tokenUrl = String.format(sbUrl.toString(),
                wxOpenAppId,
                wxOpenAppSecret,
                code);

        //定义result变量, 用于接收微信返回的session_key和openid的字符串
        String result = null;
        try {
            //调用HttpClientUtils工具类方法, 传入tokenUrl访问微信, 返回当前用户session_key和openid的字符串
            result = HttpClientUtils.get(tokenUrl);
        } catch (Exception e) {
            //有异常, 抛出自定义异常
            throw new SsyxException(ResultCodeEnum.FETCH_ACCESSTOKEN_FAILD);
        }

        //将返回的result字符串, 转成json对象后, 获取当前用户的唯一openid
        String openid = JSONObject.parseObject(result).getString("openid");

        //调用mp, 通过当前用户唯一openid, 查询当前用户
        User user = baseMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getOpenId, openid));
        //如果查不到当前用户, 则注册用户, 并放入数据库
        if (user == null) {
            //创建User对象
            user = new User();
            //设置唯一openid, 昵称, 头像地址, 用户类型和新用户, 并存入数据库
            user.setOpenId(openid);
            user.setNickName(openid);
            user.setPhotoUrl("");
            user.setUserType(UserType.USER);
            user.setIsNew(0);
            baseMapper.insert(user);
        }

        //获取当前用户id
        Long userId = user.getId();
        //调用私有方法, 查询用户对应默认的团长关系信息(一个用户有多个团长, 但只有一个默认的团长)
        UserDelivery userDelivery = this.getUserDelivery(userId);

        //调用私有方法, 传入userid和userDelivery, 查找对应默认团长信息
        LeaderAddressVo leaderAddressVo = this.getLeaderAddressByUserId(userId, userDelivery);

        //调用私有方法, 传入user和userDelivery, 获取当前登录用户信息
        UserLoginVo userLoginVo = this.getUserLoginVo(user, userDelivery);
        //将得到的用户信息，存入redis库
        redisTemplate.opsForValue()
                .set(RedisConst.USER_LOGIN_KEY_PREFIX + userId,
                        userLoginVo,
                        RedisConst.USERKEY_TIMEOUT,
                        TimeUnit.DAYS);

        //通过工具JwtHelper, 创建token令牌, 设置当前用户id和昵称为令牌载荷部分
        String token = JwtHelper.createToken(userId, user.getNickName());

        //创建map集合, 并封装user, token和leaderAddressVo用户的默认团长信息
        Map<String, Object> map = new HashMap<>();
        map.put("user", user);
        map.put("token", token);
        map.put("leaderAddressVo", leaderAddressVo);

        //将map返回
        return map;
    }

    //根据userId查询提货点和团长信息
    @Override
    public LeaderAddressVo getUserAddressByUserId(Long userId) {
        //调用私有方法, 查询UserDelivery对象
        UserDelivery userDelivery = this.getUserDelivery(userId);

        //调用私有方法, 根据userId查询提货点和团长信息, 结果返回
        return this.getLeaderAddressByUserId(userId, userDelivery);
    }

    //获取当前登录用户信息
    private UserLoginVo getUserLoginVo(User user, UserDelivery userDelivery) {
        //创建vo对象
        UserLoginVo userLoginVo = new UserLoginVo();
        //封装user属性到vo对象
        userLoginVo.setUserId(user.getId());
        userLoginVo.setNickName(user.getNickName());
        userLoginVo.setPhotoUrl(user.getPhotoUrl());
        userLoginVo.setIsNew(user.getIsNew());
        userLoginVo.setOpenId(user.getOpenId());

        //如果有默认团长
        if (userDelivery != null) {
            //设置默认团长id和默认仓库id
            userLoginVo.setLeaderId(userDelivery.getLeaderId());
            userLoginVo.setWareId(userDelivery.getWareId());
        } else {
            //如果没有默认团长, 设置团长id和默认仓库id为1
            userLoginVo.setLeaderId(1L);
            userLoginVo.setWareId(1L);
        }

        //将vo对象返回
        return userLoginVo;
    }

    //根据当前用户id, 查找对应默认团长信息
    private LeaderAddressVo getLeaderAddressByUserId(Long userId, UserDelivery userDelivery) {
        //查不到, 返回空
        if (userDelivery == null) return null;

        //调用mp, 通过团长id, 查询团长信息
        Leader leader = leaderMapper.selectById(userDelivery.getLeaderId());
        //查不到, 返回空
        if (leader == null) return null;

        //创建vo对象, 并拷贝团长信息到vo对象
        LeaderAddressVo leaderAddressVo = new LeaderAddressVo();
        BeanUtils.copyProperties(leader, leaderAddressVo);
        //设置团长其他属性
        leaderAddressVo.setUserId(userId);
        leaderAddressVo.setLeaderId(leader.getId());
        leaderAddressVo.setLeaderName(leader.getName());
        leaderAddressVo.setLeaderPhone(leader.getPhone());
        leaderAddressVo.setWareId(userDelivery.getWareId());
        leaderAddressVo.setStorePath(leader.getStorePath());

        //将封装团长信息的vo对象返回
        return leaderAddressVo;
    }

    //根据用户id, 查询用户对应默认的团长关系信息(一个用户有多个团长, 但只有一个默认的团长)
    private UserDelivery getUserDelivery(Long userId) {
        //调用mp, 根据用户id, 查询用户对应默认的团长关系信息(一个用户有多个团长, 但只有一个默认的团长)
        return userDeliveryMapper.selectOne(
                new LambdaQueryWrapper<UserDelivery>()
                        .eq(UserDelivery::getUserId, userId)
                        .eq(UserDelivery::getIsDefault, 1)
        );
    }
}
