package com.asset.service.impl;

import com.asset.common.BusinessException;
import com.asset.config.AiProperties;
import com.asset.ai.runtime.AiRunStateManager;
import com.asset.ai.security.AiDataSanitizer;
import com.asset.dto.ai.AiMessageCreateDTO;
import com.asset.dto.ai.AiSessionCreateDTO;
import com.asset.entity.ai.AiMessage;
import com.asset.entity.ai.AiPlan;
import com.asset.entity.ai.AiRun;
import com.asset.entity.ai.AiRunEvent;
import com.asset.entity.ai.AiSession;
import com.asset.infra.redis.RedisCoordinator;
import com.asset.mapper.ai.AiMessageMapper;
import com.asset.mapper.ai.AiPlanMapper;
import com.asset.mapper.ai.AiRunMapper;
import com.asset.mapper.ai.AiSessionMapper;
import com.asset.service.ai.AiAssistantService;
import com.asset.util.NoGenerator;
import com.asset.util.SecurityUtils;
import com.asset.vo.ai.AiMessageVO;
import com.asset.vo.ai.AiPlanVO;
import com.asset.vo.ai.AiRunCreatedVO;
import com.asset.vo.ai.AiRunVO;
import com.asset.vo.ai.AiSessionVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
@RequiredArgsConstructor
public class AiAssistantServiceImpl implements AiAssistantService {
    private final AiSessionMapper sessionMapper;
    private final AiMessageMapper messageMapper;
    private final AiRunMapper runMapper;
    private final AiPlanMapper planMapper;
    private final AiRunDispatcher runDispatcher;
    private final AiPlanTransactionService planTransactionService;
    private final com.asset.ai.runtime.AiRunEventPublisher eventPublisher;
    private final RedisCoordinator redisCoordinator;
    private final AiProperties properties;
    private final AiDataSanitizer sanitizer;
    private final AiRunStateManager runStateManager;

    @Override
    public AiSessionVO createSession(AiSessionCreateDTO dto) {
        AiSession session = new AiSession();
        session.setSessionNo(NoGenerator.next("AIS"));
        session.setUserId(SecurityUtils.currentUserId());
        session.setTitle(dto == null || dto.getTitle() == null || dto.getTitle().isBlank() ? "新会话" : dto.getTitle());
        session.setStatus("ACTIVE");
        sessionMapper.insert(session);
        return sessionVO(session);
    }

    @Override
    public AiSessionVO getSession(Long sessionId) {
        return sessionVO(ownedSession(sessionId));
    }

    @Override
    public List<AiMessageVO> messages(Long sessionId) {
        ownedSession(sessionId);
        return messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
            .eq(AiMessage::getSessionId, sessionId).orderByAsc(AiMessage::getCreateTime))
            .stream().map(this::messageVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AiRunCreatedVO sendMessage(Long sessionId, AiMessageCreateDTO dto) {
        AiSession session = ownedSession(sessionId);
        redisCoordinator.requireRateLimit("rate:" + session.getUserId() + ":ai-assistant",
            properties.getRateLimitPerMinute(), Duration.ofMinutes(1));
        long count = messageMapper.selectCount(new LambdaQueryWrapper<AiMessage>().eq(AiMessage::getSessionId, sessionId));
        if (count >= properties.getSessionMessageLimit()) throw new BusinessException(409, "会话消息数量已达到上限");
        AiMessage message = new AiMessage();
        message.setSessionId(sessionId);
        message.setRole("user");
        message.setContent(dto.getContent());
        message.setContentSummary(sanitizer.sanitizeText(limit(dto.getContent(), 1000)));
        messageMapper.insert(message);
        AiRun run = new AiRun();
        run.setRunNo(NoGenerator.next("RUN"));
        run.setSessionId(sessionId);
        run.setUserId(session.getUserId());
        run.setModel(properties.getModel());
        run.setStatus("QUEUED");
        runMapper.insert(run);
        message.setRunId(run.getRunId());
        messageMapper.updateById(message);
        runDispatcher.dispatchAfterCommit(run.getRunId(), SecurityUtils.currentLoginUser(), dto.getContent());
        return new AiRunCreatedVO(run.getRunId(), run.getRunNo(), run.getStatus());
    }

    @Override
    public AiRunVO getRun(Long runId) {
        return runVO(ownedRun(runId));
    }

    @Override
    public List<AiRunEvent> events(Long runId) {
        ownedRun(runId);
        return eventPublisher.events(runId);
    }

    @Override
    public SseEmitter stream(Long runId) {
        ownedRun(runId);
        return eventPublisher.subscribe(runId);
    }

    @Override
    public void cancelRun(Long runId) {
        ownedRun(runId);
        if (runStateManager.markCancelled(runId)) {
            eventPublisher.publish(runId, "run.cancelled", Map.of("message", "运行已取消"));
        }
    }

    @Override
    public AiPlanVO getPlan(Long planId) {
        return planVO(ownedPlan(planId));
    }

    @Override
    public AiPlanVO confirmPlan(Long planId) {
        requireAuthority("asset:apply:approve");
        Long userId = SecurityUtils.currentUserId();
        return redisCoordinator.withRequiredLock("lock:ai-plan:" + planId, Duration.ofMinutes(1), () -> {
            AiPlanTransactionService.ConfirmationResult result = planTransactionService.confirm(planId, userId);
            if (result.conflictMessage() != null) {
                throw new BusinessException(409, result.conflictMessage());
            }
            return result.plan();
        });
    }

    @Override
    public AiPlanVO cancelPlan(Long planId) {
        AiPlan plan = ownedPlan(planId);
        if ("SUCCEEDED".equals(plan.getStatus())) throw new BusinessException(409, "已执行计划不可取消");
        if (!List.of("CANCELLED", "EXPIRED").contains(plan.getStatus())) {
            plan.setStatus("CANCELLED");
            planMapper.updateById(plan);
        }
        return planVO(plan);
    }

    private AiSession ownedSession(Long id) {
        AiSession value = sessionMapper.selectById(id);
        if (value == null) throw new BusinessException(404, "AI 会话不存在");
        if (!SecurityUtils.currentUserId().equals(value.getUserId())) throw new BusinessException(403, "无权访问该会话");
        return value;
    }

    private AiRun ownedRun(Long id) {
        AiRun value = runMapper.selectById(id);
        if (value == null) throw new BusinessException(404, "AI 运行不存在");
        if (!SecurityUtils.currentUserId().equals(value.getUserId())) throw new BusinessException(403, "无权访问该运行");
        return value;
    }

    private AiPlan ownedPlan(Long id) {
        AiPlan value = planMapper.selectById(id);
        if (value == null) throw new BusinessException(404, "AI 计划不存在");
        if (!SecurityUtils.currentUserId().equals(value.getUserId())) throw new BusinessException(403, "无权访问该计划");
        return value;
    }

    private void requireAuthority(String authority) {
        boolean allowed = SecurityUtils.currentLoginUser().getAuthorities().stream()
            .anyMatch(value -> authority.equals(value.getAuthority()));
        if (!allowed) throw new BusinessException(403, "缺少领域执行权限");
    }

    private String limit(String value, int max) { return value == null || value.length() <= max ? value : value.substring(0, max); }
    private AiSessionVO sessionVO(AiSession value) { AiSessionVO vo = new AiSessionVO(); BeanUtils.copyProperties(value, vo); return vo; }
    private AiMessageVO messageVO(AiMessage value) { AiMessageVO vo = new AiMessageVO(); BeanUtils.copyProperties(value, vo); return vo; }
    private AiRunVO runVO(AiRun value) { AiRunVO vo = new AiRunVO(); BeanUtils.copyProperties(value, vo); return vo; }
    private AiPlanVO planVO(AiPlan value) { AiPlanVO vo = new AiPlanVO(); BeanUtils.copyProperties(value, vo); return vo; }
}
