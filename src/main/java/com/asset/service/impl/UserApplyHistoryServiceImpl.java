package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.common.PageResult;
import com.asset.dto.asset.AssetApplyQueryDTO;
import com.asset.dto.asset.AssetRepairQueryDTO;
import com.asset.dto.asset.AssetReturnQueryDTO;
import com.asset.dto.asset.UserApplyHistoryQueryDTO;
import com.asset.service.asset.AssetApplyService;
import com.asset.service.asset.AssetRepairService;
import com.asset.service.asset.AssetReturnService;
import com.asset.service.asset.UserApplyHistoryService;
import com.asset.vo.asset.AssetApplyVO;
import com.asset.vo.asset.AssetRepairVO;
import com.asset.vo.asset.AssetReturnVO;
import com.asset.vo.asset.UserApplyHistoryVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserApplyHistoryServiceImpl implements UserApplyHistoryService {
    private static final String TYPE_APPLY = "apply";
    private static final String TYPE_RETURN = "return";
    private static final String TYPE_REPAIR = "repair";
    private static final int MERGE_LIMIT = 1000;

    private final AssetApplyService assetApplyService;
    private final AssetReturnService assetReturnService;
    private final AssetRepairService assetRepairService;

    @Override
    public PageResult<UserApplyHistoryVO> pageHistory(UserApplyHistoryQueryDTO query) {
        String type = query.getApplyType();
        if (StringUtils.hasText(type)) {
            return switch (type) {
                case TYPE_APPLY -> pageApply(query);
                case TYPE_RETURN -> pageReturn(query);
                case TYPE_REPAIR -> pageRepair(query);
                default -> throw new BusinessException("申请历史类型不允许");
            };
        }
        return pageMerged(query);
    }

    private PageResult<UserApplyHistoryVO> pageApply(UserApplyHistoryQueryDTO query) {
        AssetApplyQueryDTO applyQuery = new AssetApplyQueryDTO();
        applyQuery.setPage(page(query.getPage()));
        applyQuery.setPageSize(size(query.getPageSize()));
        applyQuery.setKeyword(query.getKeyword());
        applyQuery.setStatus(query.getStatus());
        PageResult<AssetApplyVO> page = assetApplyService.pageMyApplies(applyQuery);
        return new PageResult<>(page.getRecords().stream().map(this::fromApply).toList(), page.getTotal(), page.getPage(), page.getPageSize());
    }

    private PageResult<UserApplyHistoryVO> pageReturn(UserApplyHistoryQueryDTO query) {
        AssetReturnQueryDTO returnQuery = new AssetReturnQueryDTO();
        returnQuery.setPage(page(query.getPage()));
        returnQuery.setPageSize(size(query.getPageSize()));
        returnQuery.setKeyword(query.getKeyword());
        returnQuery.setStatus(query.getStatus());
        PageResult<AssetReturnVO> page = assetReturnService.pageMyReturns(returnQuery);
        return new PageResult<>(page.getRecords().stream().map(this::fromReturn).toList(), page.getTotal(), page.getPage(), page.getPageSize());
    }

    private PageResult<UserApplyHistoryVO> pageRepair(UserApplyHistoryQueryDTO query) {
        AssetRepairQueryDTO repairQuery = new AssetRepairQueryDTO();
        repairQuery.setPage(page(query.getPage()));
        repairQuery.setPageSize(size(query.getPageSize()));
        repairQuery.setKeyword(query.getKeyword());
        repairQuery.setStatus(query.getStatus());
        PageResult<AssetRepairVO> page = assetRepairService.pageMyRepairs(repairQuery);
        return new PageResult<>(page.getRecords().stream().map(this::fromRepair).toList(), page.getTotal(), page.getPage(), page.getPageSize());
    }

    private PageResult<UserApplyHistoryVO> pageMerged(UserApplyHistoryQueryDTO query) {
        List<UserApplyHistoryVO> records = new ArrayList<>();
        records.addAll(allApplies(query.getStatus(), query.getKeyword()));
        records.addAll(allReturns(query.getStatus(), query.getKeyword()));
        records.addAll(allRepairs(query.getStatus(), query.getKeyword()));
        records.sort(Comparator.comparing(UserApplyHistoryVO::getCreateTime, Comparator.nullsLast(LocalDateTime::compareTo)).reversed());
        int page = page(query.getPage());
        int size = size(query.getPageSize());
        int from = Math.min((page - 1) * size, records.size());
        int to = Math.min(from + size, records.size());
        return new PageResult<>(records.subList(from, to), (long) records.size(), page, size);
    }

    private List<UserApplyHistoryVO> allApplies(Integer status, String keyword) {
        AssetApplyQueryDTO query = new AssetApplyQueryDTO();
        query.setPage(1);
        query.setPageSize(MERGE_LIMIT);
        query.setKeyword(keyword);
        query.setStatus(status);
        return assetApplyService.pageMyApplies(query).getRecords().stream().map(this::fromApply).toList();
    }

    private List<UserApplyHistoryVO> allReturns(Integer status, String keyword) {
        AssetReturnQueryDTO query = new AssetReturnQueryDTO();
        query.setPage(1);
        query.setPageSize(MERGE_LIMIT);
        query.setKeyword(keyword);
        query.setStatus(status);
        return assetReturnService.pageMyReturns(query).getRecords().stream().map(this::fromReturn).toList();
    }

    private List<UserApplyHistoryVO> allRepairs(Integer status, String keyword) {
        AssetRepairQueryDTO query = new AssetRepairQueryDTO();
        query.setPage(1);
        query.setPageSize(MERGE_LIMIT);
        query.setKeyword(keyword);
        query.setStatus(status);
        return assetRepairService.pageMyRepairs(query).getRecords().stream().map(this::fromRepair).toList();
    }

    private UserApplyHistoryVO fromApply(AssetApplyVO apply) {
        UserApplyHistoryVO vo = new UserApplyHistoryVO();
        vo.setId(apply.getApplyId());
        vo.setType(TYPE_APPLY);
        vo.setNo(apply.getApplyNo());
        vo.setAssetId(apply.getAssetId());
        vo.setAssetName(apply.getAssetName());
        vo.setTitle(apply.getCategoryName());
        vo.setReason(apply.getReason());
        vo.setStatus(apply.getStatus());
        vo.setCreateTime(apply.getCreateTime());
        vo.setUpdateTime(apply.getUpdateTime());
        return vo;
    }

    private UserApplyHistoryVO fromReturn(AssetReturnVO assetReturn) {
        UserApplyHistoryVO vo = new UserApplyHistoryVO();
        vo.setId(assetReturn.getReturnId());
        vo.setType(TYPE_RETURN);
        vo.setNo(assetReturn.getReturnNo());
        vo.setAssetId(assetReturn.getAssetId());
        vo.setAssetName(assetReturn.getAssetName());
        vo.setAssetCode(assetReturn.getAssetCode());
        vo.setTitle(assetReturn.getAssetName());
        vo.setReason(assetReturn.getReason());
        vo.setStatus(assetReturn.getStatus());
        vo.setCreateTime(assetReturn.getCreateTime());
        vo.setUpdateTime(assetReturn.getUpdateTime());
        return vo;
    }

    private UserApplyHistoryVO fromRepair(AssetRepairVO repair) {
        UserApplyHistoryVO vo = new UserApplyHistoryVO();
        vo.setId(repair.getRepairId());
        vo.setType(TYPE_REPAIR);
        vo.setNo(repair.getRepairNo());
        vo.setAssetId(repair.getAssetId());
        vo.setAssetName(repair.getAssetName());
        vo.setAssetCode(repair.getAssetCode());
        vo.setTitle(repair.getAssetName());
        vo.setReason(repair.getFaultDesc());
        vo.setStatus(repair.getStatus());
        vo.setCreateTime(repair.getCreateTime());
        vo.setUpdateTime(repair.getUpdateTime());
        return vo;
    }

    private int page(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private int size(Integer size) {
        return size == null || size < 1 ? 10 : size;
    }
}
