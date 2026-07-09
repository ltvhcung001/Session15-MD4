package com.example.demo.service;

import com.example.demo.dto.JwtResponse;
import com.example.demo.entity.RefreshToken;
import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.RedisTemplate;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.Date;
import io.jsonwebtoken.Claims;

@Service
public class AuthService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    public JwtResponse login(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (passwordEncoder.matches(password, user.getPassword())) {
                String accessToken = jwtUtil.generateAccessToken(user);
                RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId());
                return new JwtResponse(accessToken, refreshToken.getToken());
            }
        }
        throw new BadCredentialsException("Bad credentials");
    }

    @Transactional
    public JwtResponse refreshToken(String requestToken) {
        RefreshToken refreshToken = refreshTokenService.findByToken(requestToken)
                .orElseThrow(() -> new RuntimeException("Refresh token is not in database!"));

        refreshToken = refreshTokenService.verifyExpiration(refreshToken);
        User user = refreshToken.getUser();
        
        // Rotation: delete old token
        refreshTokenService.deleteByToken(refreshToken);

        String accessToken = jwtUtil.generateAccessToken(user);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user.getId());

        return new JwtResponse(accessToken, newRefreshToken.getToken());
    }

    public void logout(String token) {
        Claims claims = jwtUtil.extractAllClaims(token);
        String jti = claims.getId();
        Date expiration = claims.getExpiration();
        
        if (jti != null && expiration != null) {
            long ttl = expiration.getTime() - System.currentTimeMillis();
            if (ttl > 0) {
                redisTemplate.opsForValue().set("blacklist:" + jti, "revoked", ttl, TimeUnit.MILLISECONDS);
            }
        }
    }
}
