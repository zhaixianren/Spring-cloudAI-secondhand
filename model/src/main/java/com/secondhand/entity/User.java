package com.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * User entity mapped to table `user`.
 */
@TableName("`user`")
@Data
@NoArgsConstructor
public class User {
    @TableId(value = "user_id", type = IdType.AUTO)
    private Integer userId;
    private String phone;
    private String password;
    private String nickname;
    private String avatarUrl;
    private String address;
    private Byte role;
    private Byte status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
