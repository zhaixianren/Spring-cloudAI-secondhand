package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Goods entity mapped to table `goods`.
 */
@TableName("goods")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Goods {
    @TableId(value = "goods_id", type = IdType.AUTO)
    private Integer goodsId;
    private Integer userId;
    private Integer categoryId;
    private String title;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Byte status;
    private String auditReason;
    private Integer viewCount;
    private Integer collectCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 重载：MyBatis 可能映射为 Integer。 */
    public void setStatus(Integer status) {
        if (status != null) {
            this.status = status.byteValue();
        } else {
            this.status = null;
        }
    }

    /**
     * 发布商品：待审核（status=0）。MyBatis-Plus 只负责 insert，字段组装集中在此处。
     */
    public static Goods pendingPublish(Integer userId, Integer categoryId, String title,
                                       String description, BigDecimal price, BigDecimal originalPrice) {
        return Goods.builder()
                .userId(userId)
                .categoryId(categoryId)
                .title(title)
                .description(description)
                .price(price)
                .originalPrice(originalPrice == null ? BigDecimal.ZERO : originalPrice)
                .status((byte) 0)
                .build();
    }
}
