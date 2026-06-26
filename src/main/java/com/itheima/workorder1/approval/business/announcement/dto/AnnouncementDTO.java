package com.itheima.workorder1.approval.business.announcement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class AnnouncementDTO {
    @NotBlank @Size(max = 200) private String title;
    @NotBlank private String content;
    private Boolean isTop;
}
