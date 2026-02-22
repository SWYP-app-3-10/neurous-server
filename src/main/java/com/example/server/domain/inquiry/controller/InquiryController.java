package com.example.server.domain.inquiry.controller;

import com.example.server.domain.inquiry.dto.InquiryRequest;
import com.example.server.domain.inquiry.service.InquiryService;
import com.example.server.global.annotation.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inquiry")
@RequiredArgsConstructor
@Tag(name = "Inquiry", description = "문의하기 API")
public class InquiryController {

    private final InquiryService inquiryService;

    @Operation(
            summary = "문의 등록",
            description = "문의 내용과 답변받을 이메일을 입력받아 문의를 등록합니다."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "문의 등록 성공"),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 요청",
                    content = @Content(schema = @Schema(implementation = String.class))
            )
    })
    @PostMapping("/ask")
    @ResponseStatus(HttpStatus.CREATED)
    public void createInquiry(@CurrentUserId Long userId, @RequestBody InquiryRequest request) {
        inquiryService.createInquiry(userId, request);
    }
}
