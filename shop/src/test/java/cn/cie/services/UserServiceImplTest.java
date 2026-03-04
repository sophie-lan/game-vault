package cn.cie.services;

import cn.cie.entity.Token;
import cn.cie.entity.User;
import cn.cie.event.EventProducer;
import cn.cie.mapper.TokenMapper;
import cn.cie.mapper.UserMapper;
import cn.cie.services.impl.UserServiceImpl;
import cn.cie.utils.MsgCenter;
import cn.cie.utils.PasswordUtil;
import cn.cie.utils.RedisUtil;
import cn.cie.utils.Result;
import cn.cie.utils.UserHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * UserServiceImpl 单元测试
 * 使用 Mockito mock 所有外部依赖，不启动 Spring 容器，运行速度快
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock private UserMapper userMapper;
    @Mock private TokenMapper tokenMapper;
    @Mock private UserHolder userHolder;
    @Mock private RedisUtil redisUtil;
    @Mock private EventProducer eventProducer;

    @InjectMocks
    private UserServiceImpl userService;

    // ─── 构建合法用户的工厂方法 ─────────────────────────────

    private User buildValidUser() {
        User user = new User();
        user.setUsername("testuser");
        user.setNickname("测试昵称");
        user.setPassword("pass123");
        user.setEmail("test@example.com");
        user.setPhone(13812345678L);
        return user;
    }

    // ═══════════════════ register() ═══════════════════

    @Test
    void register_emptyUsername_fails() {
        User user = buildValidUser();
        user.setUsername("");

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.EMPTY_USERNAME, result.getMsg());
    }

    @Test
    void register_emptyNickname_fails() {
        User user = buildValidUser();
        user.setNickname("");

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.EMPTY_NICKNAME, result.getMsg());
    }

    @Test
    void register_nicknameTooLong_fails() {
        User user = buildValidUser();
        user.setNickname("超过十个字符的昵称abcdef");

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_NICINAME, result.getMsg());
    }

    @Test
    void register_passwordTooShort_fails() {
        User user = buildValidUser();
        user.setPassword("ab");

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PASSWORD_FORMAT, result.getMsg());
    }

    @Test
    void register_invalidEmail_fails() {
        User user = buildValidUser();
        user.setEmail("not-an-email");

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_EMAIL, result.getMsg());
    }

    @Test
    void register_invalidPhone_fails() {
        User user = buildValidUser();
        user.setPhone(12345L);

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PHONE, result.getMsg());
    }

    @Test
    void register_duplicateUsername_fails() {
        User user = buildValidUser();
        when(userMapper.selectByName("testuser")).thenReturn(new User());

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.USER_USERNAME_EXISTS, result.getMsg());
    }

    @Test
    void register_duplicateEmail_fails() {
        User user = buildValidUser();
        when(userMapper.selectByName("testuser")).thenReturn(null);
        when(userMapper.selectByEmail("test@example.com")).thenReturn(new User());

        Result result = userService.register(user);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.EMAIL_REGISTERED, result.getMsg());
    }

    @Test
    void register_success() {
        User user = buildValidUser();
        when(userMapper.selectByName("testuser")).thenReturn(null);
        when(userMapper.selectByEmail("test@example.com")).thenReturn(null);
        when(userMapper.insert(any(User.class))).thenReturn(1);

        Result result = userService.register(user);

        assertTrue(result.isSuccess());
        // 密码应已被 MD5 加密（不再是明文）
        assertNotEquals("pass123", user.getPassword());
        // 应触发发送验证邮件事件
        verify(eventProducer, times(1)).product(any());
    }

    // ═══════════════════ login() ═══════════════════

    @Test
    void login_nullInputs_fails() {
        Result result = userService.login(null, null, false, "127.0.0.1", "chrome");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.EMPTY_LOGIN, result.getMsg());
    }

    @Test
    void login_userNotFound_fails() {
        when(userMapper.selectByName("unknown")).thenReturn(null);

        Result result = userService.login("unknown", "pass123", false, "127.0.0.1", "chrome");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_LOGIN, result.getMsg());
    }

    @Test
    void login_wrongPassword_fails() {
        User user = new User();
        user.setPassword(PasswordUtil.pwd2Md5("correctpass"));
        user.setStat(User.STAT_OK);
        when(userMapper.selectByName("testuser")).thenReturn(user);

        Result result = userService.login("testuser", "wrongpass", false, "127.0.0.1", "chrome");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_LOGIN, result.getMsg());
    }

    @Test
    void login_restrictedUser_fails() {
        User user = new User();
        user.setPassword(PasswordUtil.pwd2Md5("pass123"));
        user.setStat(User.STAT_RESTRICT);
        when(userMapper.selectByName("testuser")).thenReturn(user);

        Result result = userService.login("testuser", "pass123", false, "127.0.0.1", "chrome");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.USER_RESTRICT, result.getMsg());
    }

    @Test
    void login_deletedUser_fails() {
        User user = new User();
        user.setPassword(PasswordUtil.pwd2Md5("pass123"));
        user.setStat(User.STAT_DEL);
        when(userMapper.selectByName("testuser")).thenReturn(user);

        Result result = userService.login("testuser", "pass123", false, "127.0.0.1", "chrome");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_LOGIN, result.getMsg());
    }

    @Test
    void login_success_returnsToken() {
        User user = new User();
        user.setId(1);
        user.setPassword(PasswordUtil.pwd2Md5("pass123"));
        user.setStat(User.STAT_OK);
        when(userMapper.selectByName("testuser")).thenReturn(user);
        when(tokenMapper.insert(any(Token.class))).thenReturn(1);

        Result result = userService.login("testuser", "pass123", false, "127.0.0.1", "chrome");

        assertTrue(result.isSuccess());
        assertNotNull(result.getData());
        // token 应为 32 位（UUID 去掉 -）
        assertEquals(32, result.getData().toString().length());
    }

    @Test
    void login_rememberMe_setsLongerExpiry() {
        User user = new User();
        user.setId(1);
        user.setPassword(PasswordUtil.pwd2Md5("pass123"));
        user.setStat(User.STAT_OK);
        when(userMapper.selectByName("testuser")).thenReturn(user);

        userService.login("testuser", "pass123", true, "127.0.0.1", "chrome");

        // 验证插入的 token 过期时间大约为 7 天（而非 1 天）
        verify(tokenMapper).insert(argThat(token ->
                token.getExpiredTime().getTime() - System.currentTimeMillis() > 6L * 24 * 60 * 60 * 1000
        ));
    }

    // ═══════════════════ validate() ═══════════════════

    @Test
    void validate_wrongCode_fails() {
        when(redisUtil.get("validatecode_1")).thenReturn("correct-uuid");

        Result result = userService.validate(1, "wrong-uuid-1234-1234-1234-123456789012");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.CODE_ERROR, result.getMsg());
    }

    @Test
    void validate_nullCode_fails() {
        when(redisUtil.get("validatecode_1")).thenReturn("some-uuid");

        Result result = userService.validate(1, null);

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.CODE_ERROR, result.getMsg());
    }

    @Test
    void validate_correctCode_success() {
        String uuid = "12345678-1234-1234-1234-123456789012";
        when(redisUtil.get("validatecode_1")).thenReturn(uuid);

        User user = new User();
        user.setId(1);
        user.setStat(User.STAT_NOT_VALIDATE);
        when(userHolder.getUser()).thenReturn(user);
        when(userMapper.update(any(User.class))).thenReturn(1);

        Result result = userService.validate(1, uuid);

        assertTrue(result.isSuccess());
        assertEquals(User.STAT_OK, user.getStat());
        verify(redisUtil).delete("validatecode_1");
    }

    // ═══════════════════ logout() ═══════════════════

    @Test
    void logout_invalidToken_fails() {
        Result result = userService.logout("short");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.ERROR_PARAMS, result.getMsg());
    }

    @Test
    void logout_validToken_success() {
        String token = "a".repeat(32);
        Result result = userService.logout(token);

        assertTrue(result.isSuccess());
        verify(redisUtil).delete(token);
        verify(tokenMapper).updateStatByToken(Token.STAT_EXPIRED, token);
    }

    // ═══════════════════ sendFetchPwdMail() ═══════════════════

    @Test
    void sendFetchPwdMail_emptyEmail_fails() {
        Result result = userService.sendFetchPwdMail("");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.EMPTY_EMAIL, result.getMsg());
    }

    @Test
    void sendFetchPwdMail_emailNotRegistered_fails() {
        when(userMapper.selectByEmail("nobody@example.com")).thenReturn(null);

        Result result = userService.sendFetchPwdMail("nobody@example.com");

        assertFalse(result.isSuccess());
        assertEquals(MsgCenter.EMAIL_NOT_REGISTERED, result.getMsg());
    }

    @Test
    void sendFetchPwdMail_success_triggersEvent() {
        User user = new User();
        user.setEmail("found@example.com");
        when(userMapper.selectByEmail("found@example.com")).thenReturn(user);

        Result result = userService.sendFetchPwdMail("found@example.com");

        assertTrue(result.isSuccess());
        verify(eventProducer, times(1)).product(any());
        verify(redisUtil, times(1)).putEx(anyString(), anyString(), anyInt());
    }
}
