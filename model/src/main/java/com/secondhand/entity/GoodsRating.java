package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * GoodsRating entity mapped to table `goods_rating`.
 */
@TableName("goods_rating")
@Data
@NoArgsConstructor
public class GoodsRating {
    @TableId(value = "rating_id", type = IdType.AUTO)
    private Integer ratingId;
    private Integer orderId;
    private Integer goodsId;
    private Integer buyerId;
    private Integer sellerId;
    private Byte rating;
    private String comment;
    private Byte isAuto;
    private LocalDateTime createTime;

    public void setRating(Integer rating) {
        if (rating != null) {
            this.rating = rating.byteValue();
        } else {
            this.rating = null;
        }
    }

    public void setIsAuto(Integer isAuto) {
        if (isAuto != null) {
            this.isAuto = isAuto.byteValue();
        } else {
            this.isAuto = null;
        }
    }
}
