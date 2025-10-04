package com.atguigu.ssyx.user.service;

import com.atguigu.ssyx.enums.user.User;
import com.atguigu.ssyx.vo.user.LeaderAddressVo;
import com.atguigu.ssyx.vo.user.UserLoginVo;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.Map;

public interface UserService extends IService<User> {

    Map<String, Object> loginWx(String code);

    LeaderAddressVo getUserAddressByUserId(Long userId);
}
