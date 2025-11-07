package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * UserAddress entity mapped to table `user_address`.
 */
public class UserAddress {
    private Integer addressId;
    private Integer userId;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Byte isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Integer getAddressId() { return addressId; }
    public void setAddressId(Integer addressId) { this.addressId = addressId; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public String getReceiverPhone() { return receiverPhone; }
    public void setReceiverPhone(String receiverPhone) { this.receiverPhone = receiverPhone; }
    public String getReceiverAddress() { return receiverAddress; }
    public void setReceiverAddress(String receiverAddress) { this.receiverAddress = receiverAddress; }
    public Byte getIsDefault() { return isDefault; }
    public void setIsDefault(Byte isDefault) { this.isDefault = isDefault; }
    public void setIsDefault(Integer isDefault) {
        if (isDefault != null) {
            this.isDefault = isDefault.byteValue();
        } else {
            this.isDefault = null;
        }
    }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}

