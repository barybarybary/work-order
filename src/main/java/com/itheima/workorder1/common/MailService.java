package com.itheima.workorder1.common;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 邮件发送工具类
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    /**
     * 发送纯文本邮件
     */
    @Async
    public void sendText(String to, String subject, String content) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(content);
        mailSender.send(message);
        log.info("文本邮件发送成功: to={}, subject={}", to, subject);
    }

    /**
     * 发送 HTML 邮件
     */
    @Async
    public void sendHtml(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            mailSender.send(message);
            log.info("HTML邮件发送成功: to={}, subject={}", to, subject);
        } catch (MessagingException e) {
            log.error("邮件发送失败: to={}", to, e);
            throw new RuntimeException("邮件发送失败", e);
        }
    }

    /**
     * 发送账号创建通知邮件（管理员创建账号后通知用户）
     */
    @Async
    public void sendAccountCreated(String to, String username, String initialPassword) {
        String html = """
                <div style="padding:20px;font-family:Arial,sans-serif;max-width:480px;margin:0 auto;">
                    <h2 style="color:#333;border-bottom:2px solid #1890ff;padding-bottom:12px;">企协 OfficeHub</h2>
                    <p>您好，<b>%s</b>：</p>
                    <p>管理员已为您创建了企协 OfficeHub 账号，请使用以下信息登录：</p>
                    <table style="width:100%%;border-collapse:collapse;margin:16px 0;">
                        <tr><td style="padding:8px;background:#f5f5f5;width:80px;">用户名</td>
                            <td style="padding:8px;"><b>%s</b></td></tr>
                        <tr><td style="padding:8px;background:#f5f5f5;">初始密码</td>
                            <td style="padding:8px;"><b style="color:#e74c3c;">%s</b></td></tr>
                    </table>
                    <p style="color:#e74c3c;font-weight:bold;">⚠ 请登录后立即修改密码！</p>
                    <p style="color:#999;font-size:13px;margin-top:24px;border-top:1px solid #eee;padding-top:12px;">
                        此邮件由系统自动发送，请勿回复。</p>
                </div>
                """.formatted(username, username, initialPassword);
        sendHtml(to, "企协 OfficeHub - 账号已开通", html);
    }
}
