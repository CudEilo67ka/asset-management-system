package com.asset.mapper.sys;

import com.asset.entity.sys.SysOutboxEvent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysOutboxEventMapper extends BaseMapper<SysOutboxEvent> {
}
