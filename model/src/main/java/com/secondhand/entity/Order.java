package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Order entity mapped to table `order`.
 */
@TableName("`order`")
@Data
@NoArgsConstructor
public class Order {
    @TableId(value = "order_id", type = IdType.AUTO)
    private Integer orderId;
    private String orderNo;
    private Integer buyerId;
    private Integer sellerId;
    private Integer goodsId;
    private String goodsTitle;
    private BigDecimal goodsPrice;
    private String goodsImage;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Byte orderStatus; // 0-待付款，1-待发货，2-已发货，3-已完成，4-已取消
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public void setOrderStatus(Integer orderStatus) {
        if (orderStatus != null) {
            this.orderStatus = orderStatus.byteValue();
        } else {
            this.orderStatus = null;
        }
    }
}
