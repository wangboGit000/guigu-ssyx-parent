package com.atguigu.ssyx.cart.api;

import com.atguigu.ssyx.cart.service.CartInfoService;
import com.atguigu.ssyx.model.order.CartInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartApiController {

    @Autowired
    private CartInfoService cartInfoService;

    //获取当前用户购物车选中购物项
    @GetMapping("inner/getCartCheckedList/{userId}")
    public List<CartInfo> getCartCheckedList(@PathVariable("userId") Long userId) {
        //调用service, 获取当前用户购物车选中的商品集合, 结果返回
        return cartInfoService.getCartCheckedList(userId);
    }
}
