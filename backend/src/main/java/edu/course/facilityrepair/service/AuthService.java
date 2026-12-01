package edu.course.facilityrepair.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import edu.course.facilityrepair.common.ResultCode;
import edu.course.facilityrepair.dto.UserLoginDTO;
import edu.course.facilityrepair.dto.UserRegisterDTO;
import edu.course.facilityrepair.entity.Role;
import edu.course.facilityrepair.entity.User;
import edu.course.facilityrepair.exception.BusinessException;
import edu.course.facilityrepair.mapper.UserMapper;
import edu.course.facilityrepair.security.JwtService;
import edu.course.facilityrepair.vo.LoginVO;
import edu.course.facilityrepair.vo.UserVO;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserVO register(UserRegisterDTO dto) {
        validatePasswordLength(dto.password());

        User user = new User();
        user.setUsername(dto.username().strip());
        user.setPasswordHash(passwordEncoder.encode(dto.password()));
        user.setDisplayName(dto.displayName().strip());
        user.setRole(Role.REQUESTER);
        user.setEnabled(true);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ResultCode.DUPLICATE_KEY, "用户名已存在");
        }

        LOG.info("注册成功，用户 ID={}", user.getId());
        return toUserVO(user);
    }

    public LoginVO login(UserLoginDTO dto) {
        validatePasswordLength(dto.password());

        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, dto.username().strip()));
        if (!isEnabled(user) || !passwordEncoder.matches(dto.password(), user.getPasswordHash())) {
            LOG.warn("登录失败");
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号或密码错误");
        }

        JwtService.IssuedToken token = jwtService.issue(user.getId());
        LOG.info("登录成功，用户 ID={}", user.getId());
        return new LoginVO(token.value(), token.expiresAt(), toUserVO(user));
    }

    public UserVO currentAccount(long userId) {
        User user = userMapper.selectById(userId);
        if (!isEnabled(user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return toUserVO(user);
    }

    private static boolean isEnabled(User user) {
        return user != null && Boolean.TRUE.equals(user.getEnabled());
    }

    private static void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "密码不能超过 72 个 UTF-8 字节");
        }
    }

    private static UserVO toUserVO(User user) {
        return new UserVO(user.getId(), user.getUsername(), user.getDisplayName(),
                user.getRole(), Boolean.TRUE.equals(user.getEnabled()));
    }
}
