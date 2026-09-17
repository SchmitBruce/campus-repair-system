package com.repair.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.entity.SysUser;
import com.repair.mapper.SysUserMapper;
import com.repair.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements ISysUserService {

    private final JwtUtil jwtUtil;

    @Override
    public String login(String username, String password) {
        SysUser user = this.getOne(
            new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .eq(SysUser::getStatus, 1)
                .eq(SysUser::getDeleted, 0)
        );
        if (user == null || !BCrypt.checkpw(password, user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        // 更新最后登录时间
        user.setLastLoginTime(LocalDateTime.now());
        this.updateById(user);
        // 生成Token
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("role", user.getRole());
        return jwtUtil.generateToken(claims);
    }

    @Override
    public void register(SysUser user) {
        // 检查用户名是否存在
        long count = this.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, user.getUsername()));
        if (count > 0) {
            throw new RuntimeException("用户名已存在");
        }
        // BCrypt加密密码
        user.setPassword(BCrypt.hashpw(user.getPassword()));
        user.setStatus(1);
        if (user.getRole() == null) {
            user.setRole("STUDENT");
        }
        this.save(user);
    }

    @Override
    public SysUser getCurrentUser(Long userId) {
        return this.getById(userId);
    }

    @Override
    public PageResult<SysUser> pageUsers(int current, int size, String role) {
        Page<SysUser> page = new Page<>(current, size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
            .eq(role != null && !role.isEmpty(), SysUser::getRole, role)
            .eq(SysUser::getDeleted, 0)
            .orderByDesc(SysUser::getCreateTime);
        Page<SysUser> result = this.page(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public void updateProfile(Long userId, Map<String, Object> data) {
        SysUser user = this.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (data.containsKey("realName")) user.setRealName((String) data.get("realName"));
        if (data.containsKey("phone")) user.setPhone((String) data.get("phone"));
        if (data.containsKey("email")) user.setEmail((String) data.get("email"));
        if (data.containsKey("avatar")) user.setAvatar((String) data.get("avatar"));
        if (data.containsKey("gender")) user.setGender((Integer) data.get("gender"));
        this.updateById(user);
    }
}

