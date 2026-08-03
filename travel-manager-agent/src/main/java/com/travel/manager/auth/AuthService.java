package com.travel.manager.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.travel.manager.auth.AuthModels.LoginRequest;
import com.travel.manager.auth.AuthModels.RegisterRequest;
import com.travel.manager.auth.AuthModels.UserResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {
    private final TravelUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(TravelUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public TravelUserEntity register(RegisterRequest request) {
        String username = normalizeUsername(request.username());
        if (findByUsername(username) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }
        TravelUserEntity user = new TravelUserEntity();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        String displayName = request.displayName() == null ? "" : request.displayName().trim();
        user.setDisplayName(displayName.isBlank() ? username : displayName);
        user.setCreatedAt(LocalDateTime.now());
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("用户名已存在");
        }
        return user;
    }

    public TravelUserEntity login(LoginRequest request) {
        TravelUserEntity user = findByUsername(normalizeUsername(request.username()));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        return user;
    }

    public TravelUserEntity requireById(Long id) {
        TravelUserEntity user = userMapper.selectById(id);
        if (user == null) throw new IllegalArgumentException("用户不存在");
        return user;
    }

    public UserResponse response(TravelUserEntity user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName());
    }

    private TravelUserEntity findByUsername(String username) {
        return userMapper.selectOne(Wrappers.<TravelUserEntity>lambdaQuery()
                .eq(TravelUserEntity::getUsername, username));
    }

    private static String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
