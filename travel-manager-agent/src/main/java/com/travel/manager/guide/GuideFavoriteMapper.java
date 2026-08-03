package com.travel.manager.guide;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface GuideFavoriteMapper extends BaseMapper<GuideFavoriteEntity> {
    @Insert("INSERT IGNORE INTO travel_guide_favorite(user_id, guide_id, created_at) VALUES(#{userId}, #{guideId}, NOW())")
    int insertIgnore(Long userId, Long guideId);
}
