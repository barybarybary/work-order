package com.itheima.workorder1.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 添加留言请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddCommentDTO {

    @NotBlank(message = "留言内容不能为空")
    private String content;
}
