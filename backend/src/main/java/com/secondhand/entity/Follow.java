package com.secondhand.entity;

import java.time.LocalDateTime;

/**
 * Follow entity mapped to `follow` table.
 */
public class Follow {
    private Integer followId;
    private Integer followerId; // 关注者ID
    private Integer followingId; // 被关注者ID（卖家）
    private LocalDateTime createTime;

    public Integer getFollowId() { return followId; }
    public void setFollowId(Integer followId) { this.followId = followId; }
    public Integer getFollowerId() { return followerId; }
    public void setFollowerId(Integer followerId) { this.followerId = followerId; }
    public Integer getFollowingId() { return followingId; }
    public void setFollowingId(Integer followingId) { this.followingId = followingId; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}

