package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Goods category entity mapped to `goods_category`.
 */
public class GoodsCategory {
    private Integer categoryId;
    private String categoryName;
    private Integer parentId;
    private Byte sortOrder;
    private LocalDateTime createTime;

    public Integer getCategoryId() { return categoryId; }
    public void setCategoryId(Integer categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public Integer getParentId() { return parentId; }
    public void setParentId(Integer parentId) { this.parentId = parentId; }
    public Byte getSortOrder() { return sortOrder; }
    public void setSortOrder(Byte sortOrder) { this.sortOrder = sortOrder; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}


