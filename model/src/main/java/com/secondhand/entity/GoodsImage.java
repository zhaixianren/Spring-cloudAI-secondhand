package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Goods image entity mapped to `goods_image`.
 */
@TableName("goods_image")
@Data
@NoArgsConstructor
public class GoodsImage {
    @TableId(value = "image_id", type = IdType.AUTO)
    private Integer imageId;
    private Integer goodsId;
    private String imageUrl;
    private Byte sortOrder;
    private LocalDateTime createTime;
}
