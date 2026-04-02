package com.secondhand.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Goods category entity mapped to `goods_category`.
 */
@Data
@NoArgsConstructor
public class GoodsCategory {
    private Integer categoryId;
    private String categoryName;
    private Integer parentId;
    private Byte sortOrder;
    private LocalDateTime createTime;
}
