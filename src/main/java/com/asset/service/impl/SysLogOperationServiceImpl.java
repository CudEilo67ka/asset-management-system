package com.asset.service.impl;

import com.asset.common.PageResult;
import com.asset.dto.sys.SysLogOperationQueryDTO;
import com.asset.entity.sys.SysLogOperation;
import com.asset.mapper.sys.SysLogOperationMapper;
import com.asset.service.sys.SysLogOperationService;
import com.asset.vo.sys.SysLogOperationVO;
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
public class SysLogOperationServiceImpl extends ServiceImpl<SysLogOperationMapper, SysLogOperation> implements SysLogOperationService {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public PageResult<SysLogOperationVO> pageOperations(SysLogOperationQueryDTO query) {
        LambdaQueryWrapper<SysLogOperation> wrapper = new LambdaQueryWrapper<SysLogOperation>()
            .ge(StringUtils.hasText(query.getStartTime()), SysLogOperation::getCreateTime, parseTime(query.getStartTime()))
            .le(StringUtils.hasText(query.getEndTime()), SysLogOperation::getCreateTime, parseTime(query.getEndTime()))
            .orderByDesc(SysLogOperation::getCreateTime);
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w
                .like(SysLogOperation::getUsername, query.getKeyword())
                .or()
                .like(SysLogOperation::getOperation, query.getKeyword()));
        } else {
            wrapper
                .like(StringUtils.hasText(query.getUsername()), SysLogOperation::getUsername, query.getUsername())
                .like(StringUtils.hasText(query.getOperation()), SysLogOperation::getOperation, query.getOperation());
        }
        Page<SysLogOperation> page = page(new Page<>(page(query.getPage()), size(query.getPageSize())), wrapper);
        List<SysLogOperationVO> records = page.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(records, page.getTotal(), page(query.getPage()), size(query.getPageSize()));
    }

    private SysLogOperationVO toVO(SysLogOperation log) {
        SysLogOperationVO vo = new SysLogOperationVO();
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
