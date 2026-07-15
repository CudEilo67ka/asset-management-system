package com.asset.service.impl;

import com.asset.common.PageResult;
import com.asset.dto.sys.SysLogLoginQueryDTO;
import com.asset.entity.sys.SysLogLogin;
import com.asset.mapper.sys.SysLogLoginMapper;
import com.asset.service.sys.SysLogLoginService;
import com.asset.vo.sys.SysLogLoginVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysLogLoginServiceImpl extends ServiceImpl<SysLogLoginMapper, SysLogLogin> implements SysLogLoginService {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public PageResult<SysLogLoginVO> pageLogins(SysLogLoginQueryDTO query) {
        Page<SysLogLogin> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), new LambdaQueryWrapper<SysLogLogin>()
            .like(StringUtils.hasText(query.getUsername()), SysLogLogin::getUsername, query.getUsername())
            .eq(query.getStatus() != null, SysLogLogin::getStatus, query.getStatus())
            .ge(StringUtils.hasText(query.getStartTime()), SysLogLogin::getCreateTime, parseTime(query.getStartTime()))
            .le(StringUtils.hasText(query.getEndTime()), SysLogLogin::getCreateTime, parseTime(query.getEndTime()))
            .orderByDesc(SysLogLogin::getCreateTime));
        List<SysLogLoginVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    private SysLogLoginVO toVO(SysLogLogin log) {
        SysLogLoginVO vo = new SysLogLoginVO();
        BeanUtils.copyProperties(log, vo);
        return vo;
    }

    private LocalDateTime parseTime(String time) {
        return StringUtils.hasText(time) ? LocalDateTime.parse(time, FORMATTER) : null;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
