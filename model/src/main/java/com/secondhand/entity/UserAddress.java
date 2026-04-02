package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * UserAddress entity mapped to table `user_address`.
 */
@TableName("user_address")
@Data
@NoArgsConstructor
public class UserAddress {
    @TableId(value = "address_id", type = IdType.AUTO)
    private Integer addressId;
    private Integer userId;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Byte isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public void setIsDefault(Integer isDefault) {
        if (isDefault != null) {
            this.isDefault = isDefault.byteValue();
        } else {
            this.isDefault = null;
        }
    }
}
