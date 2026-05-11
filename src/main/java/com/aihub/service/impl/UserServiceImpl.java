package com.aihub.service.impl;

import com.aihub.common.exception.BusinessException;
import com.aihub.common.result.ResultCode;
import com.aihub.config.JwtConfig;
import com.aihub.dto.request.LoginRequest;
import com.aihub.dto.request.RegisterRequest;
import com.aihub.dto.response.LoginResponse;
import com.aihub.dto.response.UserProfileResponse;
import com.aihub.entity.User;
import com.aihub.mapper.UserMapper;
import com.aihub.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtConfig jwtConfig;

    /**
     * 用户注册
     * 1. 检查用户名是否已被占用
     * 2. BCrypt 加密密码后入库
     */
    @Override
    public void register(RegisterRequest request) {
        // 用户名唯一性校验
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername())
        );
        if (count > 0) {
            throw new BusinessException(ResultCode.USER_ALREADY_EXISTS);
        }

        User user = new User();
        user.setUsername(request.getUsername());
        // 密码加密存储，避免明文泄露
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setStatus(1); // 默认正常状态
        userMapper.insert(user);
    }

    /**
     * 用户登录
     * 1. 查用户是否存在
     * 2. BCrypt 验证密码
     * 3. 检查账号是否被禁用
     * 4. 生成 JWT token 返回
     */
    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername())
        );
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        // BCrypt 比对明文密码与数据库中的加密密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }
        // 账号被后台禁用
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        // 生成 token，payload 中包含 userId 和 username
        String token = jwtConfig.generateToken(user.getId(), user.getUsername());
        return new LoginResponse(user.getId(), user.getUsername(), user.getEmail(), token);
    }

    /**
     * 获取用户基本信息（用于侧边栏展示）
     */
    @Override
    public UserProfileResponse getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return new UserProfileResponse(user.getId(), user.getUsername(), user.getEmail());
    }
}
