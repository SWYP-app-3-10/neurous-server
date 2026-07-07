package com.example.server.domain.inquiry.service;

import com.example.server.domain.inquiry.dto.InquiryRequest;
import com.example.server.domain.inquiry.entity.Inquiry;
import com.example.server.domain.inquiry.repository.InquiryRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class InquiryService {

    private final InquiryRepository inquiryRepository;

    public void createInquiry(Long userId, InquiryRequest request) {
        Inquiry inquiry = Inquiry.builder()
                .userId(userId)
                .content(request.content())
                .replyEmail(request.replyEmail())
                .build();

        inquiryRepository.save(inquiry);
    }
}
