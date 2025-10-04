package com.atguigu.ssyx.activity.mapper;

import com.atguigu.ssyx.model.activity.ActivityRule;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * 优惠规则 Mapper 接口
 * </p>
 *
 * @author atguigu
 * @since 2023-04-07
 */
public interface ActivityRuleMapper extends BaseMapper<ActivityRule> {

    List<ActivityRule> selectBySkuIdActivityRules(@Param("skuId") Long skuId);
}
