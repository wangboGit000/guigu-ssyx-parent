package com.atguigu.ssyx.acl.controller;

import com.atguigu.ssyx.common.result.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;

@Api(tags = "登录接口")
@RestController
@RequestMapping("/admin/acl/index")
//@CrossOrigin //跨域
public class IndexController {

    @ApiOperation("登录")
    @PostMapping("login")
    public Result<HashMap<String, String>> login() {
        //创建map集合
        HashMap<String, String> map = new HashMap<>();
        //设置token
        map.put("token", "token-admin");

        //返回前端
        return Result.ok(map);
    }

    @ApiOperation("获取信息")
    @GetMapping("info")
    public Result<HashMap<String, String>> info() {
        //创建map集合
        HashMap<String, String> map = new HashMap<>();
        //设置名字和头像(这里固定设置, 头像为一个动图)
        map.put("name", "admin");
        map.put("avatar", "https://wpimg.wallstcn.com/f778738c-e4f8-4870-b634-56703b4acafe.gif");

        //返回前端
        return Result.ok(map);
    }

    @ApiOperation("退出登录")
    @PostMapping("logout")
    public Result logout() {
        return Result.ok();
    }
}
