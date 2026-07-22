package com.itheima.workorder1.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 图形验证码响应
 */
@Data
@AllArgsConstructor
public class CaptchaVO {
    /** 验证码唯一标识，登录时回传 */
    private String captchaKey;
    /** Base64 编码的验证码图片 */
    private String captchaImage;
}
