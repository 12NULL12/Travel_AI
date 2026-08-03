package com.travel.manager.guide;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface GuideMapper extends BaseMapper<GuideEntity> {
    @Update("UPDATE travel_guide SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViews(Long id);

    @Update("UPDATE travel_guide SET favorite_count = favorite_count + 1 WHERE id = #{id}")
    int incrementFavorites(Long id);

    @Update("UPDATE travel_guide SET favorite_count = GREATEST(favorite_count - 1, 0) WHERE id = #{id}")
    int decrementFavorites(Long id);
}
