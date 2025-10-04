package com.atguigu.ssyx.search.repository;

import com.atguigu.ssyx.model.search.SkuEs;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

//指定Elasticsearch的java类SkuEs和主键类型Long
public interface SkuRepository extends ElasticsearchRepository<SkuEs,Long> {

    Page<SkuEs> findByOrderByHotScoreDesc(PageRequest pageRequest);

    Page<SkuEs> findByKeywordAndWareId(String keyword, Long wareId, Pageable pageable);

    Page<SkuEs> findByCategoryIdAndWareId(Long categoryId, Long wareId, Pageable pageable);
}
