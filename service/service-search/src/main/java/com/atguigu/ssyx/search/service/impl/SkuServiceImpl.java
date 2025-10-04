package com.atguigu.ssyx.search.service.impl;

import com.atguigu.ssyx.activity.client.ActivityFeignClient;
import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.common.auth.AuthContextHolder;
import com.atguigu.ssyx.enums.SkuType;
import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.model.search.SkuEs;
import com.atguigu.ssyx.search.repository.SkuRepository;
import com.atguigu.ssyx.search.service.SkuService;
import com.atguigu.ssyx.vo.search.SkuEsQueryVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SkuServiceImpl implements SkuService {

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private ActivityFeignClient activityFeignClient;

    @Autowired
    private RedisTemplate redisTemplate;

    //更新商品热度
    @Override
    public void incrHotScore(Long skuId) {
        //定义一个redis的zset集合的名字key
        String key = "hotScore";
        //通过redis的zset集合, 更新商品热度, 返回更新后的score分数(zset集合会根据第三个参数score分数排序, 排序默认从小到大)
        Double hotScore = redisTemplate.opsForZSet().incrementScore(key, "skuId" + skuId, 1);

        //如果当前商品热度达到10的倍数, 更新es库对应的当前商品热度
        if (hotScore % 10 == 0) {
            //通过商品id, 查找es库中, 当前的商品
            SkuEs skuEs = skuRepository.findById(skuId).get();
            //设置当前商品热度, Math.round(hotScore)表示: 将hotScore四舍五入后, 返回一个long类型的整数(double返回long, float返回int)
            skuEs.setHotScore(Math.round(hotScore));

            //更新es库中的当前商品, save()方法: 当传入的es对象有id, 则是保存; 无id, 更新
            skuRepository.save(skuEs);
        }
    }

    //上架
    @Override
    public Boolean upperSku(Long skuId) {
        //远程调用, 获取sku信息
        SkuInfo skuInfo = productFeignClient.getSkuInfo(skuId);
        //如果查不到, 返回false
        if (skuInfo == null) return false;

        //远程调用, 获取该商品分类信息
        Category category = productFeignClient.getCategory(skuInfo.getCategoryId());

        //创建skuEs对象
        SkuEs skuEs = new SkuEs();
        //如果category能查到, 将查到的值赋值给skuEs
        if (category != null) {
            skuEs.setCategoryId(category.getId());
            skuEs.setCategoryName(category.getName());
        }
        //通过工具拷贝属性
        BeanUtils.copyProperties(skuInfo, skuEs);
        //拷贝其他不同属性名属性
        skuEs.setKeyword(skuInfo.getSkuName() + "," + skuEs.getCategoryName());
        skuEs.setTitle(skuInfo.getSkuName());

        //如果sku上架商品是普通商品
        if (skuInfo.getSkuType().equals(SkuType.COMMON.getCode())) {
            //赋值其他属性
            skuEs.setPrice(skuInfo.getPrice().doubleValue());
        }
        //添加es
        skuRepository.save(skuEs);

        //操作成功
        return true;
    }

    //下架
    @Override
    public Boolean lowerSku(Long skuId) {
        //从es下架商品
        skuRepository.deleteById(skuId);
        return true;
    }

    //获取爆款商品(最火的前10个)
    @Override
    public List<SkuEs> findHotSkuList() {
        //创建springData分页对象, 指定第1页的前10条数据(这里的0表示第一页)
        PageRequest pageRequest = PageRequest.of(0, 10);
        //调用skuRepository, 创建方法, 传入分页对象(springData会根据方法名查询es), 返回查询结果
        //findByOrderByHotScoreDesc()方法表示: 查询全部商品, 并根据商品热度hotScore降序排列
        Page<SkuEs> pageModel = skuRepository.findByOrderByHotScoreDesc(pageRequest);

        //获取查到结果的list集合, 并返回
        return pageModel.getContent();
    }

    //查询分类商品列表(通过springdata分页查询es里面数据)
    @Override
    public Page<SkuEs> search(Pageable pageable, SkuEsQueryVo skuEsQueryVo) {
        //从threadlocal, 获取当前对象的仓库id(仓库id一定能获取, 用户登录时候, 如果查不到默认团长信息,
        //会重新插入团长信息; 且即便团长信息为空, 也会默认设置仓库id和团长id为1, 因此仓库id一定不会为空)
        Long wareId = AuthContextHolder.getWareId();

        //将当前用户仓库id, 封装到vo对象
        skuEsQueryVo.setWareId(wareId);
        //定义分页查询es结果对象
        Page<SkuEs> skuEsPage = null;

        //获取用户搜索的关键字
        String keyword = skuEsQueryVo.getKeyword();
        //如果用户输入了关键字, 则根据关键字和仓库id, 查询es分类商品列表
        if (!StringUtils.isEmpty(keyword)) {
            //调用springdata, 分页查询es
            skuEsPage = skuRepository.findByKeywordAndWareId(keyword, wareId, pageable);
        } else {
            //没输入关键字, 根据分类id和仓库id查询es
            //调用springdata, 分页查询es
            skuEsPage = skuRepository.findByCategoryIdAndWareId(skuEsQueryVo.getCategoryId(), wareId, pageable);
        }

        //获取skuEsPage的list集合
        List<SkuEs> skuEsList = skuEsPage.getContent();
        //如果得skuEsList是空的, 直接将skuEsPage返回
        if (CollectionUtils.isEmpty(skuEsList)) return skuEsPage;

        //将skuEsList转成存放id的list集合(如果查到的skuEsPage是空的, 那么转成的集合也是空的, 不会报错)
        List<Long> skuIdList = skuEsList
                .stream()
                .map(item -> item.getId())
                .collect(Collectors.toList());
        //远程调用, 获取所有商品的规则名称(一个商品对应一个活动, 一个活动对应多个规则, 每个规则有一个规则名称,
        //因此, 一个商品对应多个规则名称; 这里的activity集合, key存放商品id, value存放规则名称的集合)
        Map<Long, List<String>> activity = activityFeignClient.findActivity(skuIdList);
        //如果获取的activity不为空
        if (!activity.isEmpty()) {
            //遍历skuEsList集合, 给每个商品, 设置activity里对应的规则名称描述
            for (SkuEs skuEs : skuEsList) skuEs.setRuleList(activity.get(skuEs.getId()));
        }

        //将skuEsPage返回
        return skuEsPage;
    }
}
