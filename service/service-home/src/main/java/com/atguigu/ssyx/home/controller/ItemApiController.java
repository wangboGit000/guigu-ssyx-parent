package com.atguigu.ssyx.home.controller;

import com.atguigu.ssyx.common.auth.AuthContextHolder;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.home.service.ItemService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Api(tags = "商品详情")
@RestController
@RequestMapping("api/home")
public class ItemApiController {

    @Autowired
    private ItemService itemService;

    @ApiOperation("查询当前用户的当前商品详情信息")
    @GetMapping("item/{id}")
    public Result<Map<String, Object>> index(@PathVariable Long id) {
        //从threadlocal中获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 获取详情信息
        Map<String, Object> map = itemService.item(id, userId);

        //结果返回前端
        return Result.ok(map);
    }
}
