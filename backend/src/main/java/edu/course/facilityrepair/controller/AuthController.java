package edu.course.facilityrepair.controller;

import edu.course.facilityrepair.common.Result;
import edu.course.facilityrepair.dto.UserLoginDTO;
import edu.course.facilityrepair.dto.UserRegisterDTO;
import edu.course.facilityrepair.security.CurrentUser;
import edu.course.facilityrepair.service.AuthService;
import edu.course.facilityrepair.vo.LoginVO;
import edu.course.facilityrepair.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "账户认证")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "注册报修人账号")
    public Result<UserVO> register(@Valid @RequestBody UserRegisterDTO dto) {
        return Result.ok(authService.register(dto));
    }

    @PostMapping("/login")
    @Operation(summary = "登录并获取 JWT")
    public Result<LoginVO> login(@Valid @RequestBody UserLoginDTO dto) {
        return Result.ok(authService.login(dto));
    }

    @GetMapping("/me")
    @Operation(summary = "查询当前登录账号")
    public Result<UserVO> me(@RequestAttribute(name = CurrentUser.ATTRIBUTE, required = false) CurrentUser user) {
        return Result.ok(authService.currentAccount(CurrentUser.require(user).id()));
    }
}
