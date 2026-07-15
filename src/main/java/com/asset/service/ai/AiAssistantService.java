package com.asset.service.ai;

import com.asset.dto.ai.AiMessageCreateDTO;
import com.asset.dto.ai.AiSessionCreateDTO;
import com.asset.entity.ai.AiRunEvent;
import com.asset.vo.ai.AiMessageVO;
import com.asset.vo.ai.AiPlanVO;
import com.asset.vo.ai.AiRunCreatedVO;
import com.asset.vo.ai.AiRunVO;
import com.asset.vo.ai.AiSessionVO;
import java.util.List;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface AiAssistantService {
    AiSessionVO createSession(AiSessionCreateDTO dto);
    AiSessionVO getSession(Long sessionId);
    List<AiMessageVO> messages(Long sessionId);
    AiRunCreatedVO sendMessage(Long sessionId, AiMessageCreateDTO dto);
    AiRunVO getRun(Long runId);
    List<AiRunEvent> events(Long runId);
    SseEmitter stream(Long runId);
    void cancelRun(Long runId);
    AiPlanVO getPlan(Long planId);
    AiPlanVO confirmPlan(Long planId);
    AiPlanVO cancelPlan(Long planId);
}
