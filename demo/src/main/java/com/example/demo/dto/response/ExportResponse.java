package com.example.demo.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ExportResponse {
    private String fileName;
    private String contentType;
    private String content;
}
