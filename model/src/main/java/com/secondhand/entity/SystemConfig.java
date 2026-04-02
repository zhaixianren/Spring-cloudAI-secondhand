package com.secondhand.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * System configuration key-value entries, mapped to `system_config`.
 */
@Data
@NoArgsConstructor
public class SystemConfig {
    private Integer configId;
    private String configKey;
    private String configValue;
    private String configDesc;
    private LocalDateTime updateTime;
}
