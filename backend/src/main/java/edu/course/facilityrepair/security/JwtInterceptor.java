package edu.course.facilityrepair.security;

import edu.course.facilityrepair.common.ResultCode;
import edu.course.facilityrepair.exception.BusinessException;
import edu.course.facilityrepair.service.AuthService;
import edu.course.facilityrepair.vo.UserVO;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AuthService authService;

    public JwtInterceptor(JwtService jwtService, AuthService authService) {
        this.jwtService = jwtService;
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (isPublicRequest(request)) {
            return true;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.regionMatches(
                true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        long userId;
        try {
            userId = jwtService.parseUserId(authorization.substring(BEARER_PREFIX.length()).strip());
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        UserVO account = authService.currentAccount(userId);
        request.setAttribute(CurrentUser.ATTRIBUTE, new CurrentUser(account.id(), account.role()));
        return true;
    }

    private boolean isPublicRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return switch (request.getMethod()) {
            case "GET" -> "/api/health".equals(path);
            case "POST" -> "/api/auth/register".equals(path) || "/api/auth/login".equals(path);
            default -> false;
        };
    }
}
