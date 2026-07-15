package com.asset.dto.ai;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiSessionCreateDTO {
    @Size(max = 200)
    private String title;
}
