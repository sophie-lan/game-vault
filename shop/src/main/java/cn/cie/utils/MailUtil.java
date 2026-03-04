package cn.cie.utils;

import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.SimpleEmail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Created by lh2 on 2023/6/2.
 * 邮件工具（Spring Boot 版：从 application.yml 读取凭据）
 */
@Component
public class MailUtil {

    @Value("${mail.username}")
    private String username;

    @Value("${mail.password}")
    private String password;

    @Value("${mail.host}")
    private String host;

    public void sendMail(String user, String title, String content) {
        SimpleEmail email = new SimpleEmail();
        email.setCharset("UTF8");
        email.setHostName(host);
        email.setAuthentication(username, password);
        try {
            email.setFrom(username);
            email.addTo(user);
            email.setSubject(title);
            email.setMsg(content);
            email.send();
        } catch (EmailException e) {
            e.printStackTrace();
        }
    }

    public void sendValidateMail(String user, String code) {
        String title = "GameVault注册验证码";
        String content = "感谢您注册GameVault，您的验证码为 \n" + code + "\n，请注意保存，此验证码有效期为 10分钟 ，并且只能使用一次。";
        sendMail(user, title, content);
    }

    public void sendFetchPwdMail(String user, String code) {
        String title = "GameVault找回密码";
        String content = "这封邮件是在验证您的GameVault邮箱，用来找回密码，如果不是您本人的操作，请忽略此邮件。\n您的验证码为 \n" + code + "\n请注意保存，此验证码有效期为 10分钟 ，并且只能使用一次。";
        sendMail(user, title, content);
    }
}
