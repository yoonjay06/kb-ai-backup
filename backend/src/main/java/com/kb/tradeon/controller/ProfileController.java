package com.kb.tradeon.controller;

import com.kb.tradeon.dto.UserDocumentChecklistItemResponse;
import com.kb.tradeon.dto.UserDocumentChecklistUpdateRequest;
import com.kb.tradeon.service.UserDocumentChecklistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Profile", description = "사용자 프로필 관리 API")
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserDocumentChecklistService userDocumentChecklistService;

    public ProfileController(UserDocumentChecklistService userDocumentChecklistService) {
        this.userDocumentChecklistService = userDocumentChecklistService;
    }

    @Operation(summary = "프로필 서류 체크리스트 조회", description = "로그인 사용자의 상품별 서류 준비 체크 상태를 조회합니다.")
    @GetMapping("/document-checklist")
    public List<UserDocumentChecklistItemResponse> getDocumentChecklist(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        return userDocumentChecklistService.findChecklist(authorizationHeader);
    }

    @Operation(summary = "프로필 서류 체크리스트 저장", description = "로그인 사용자의 상품별 서류 준비 체크 상태를 저장합니다.")
    @PutMapping("/document-checklist")
    public UserDocumentChecklistItemResponse updateDocumentChecklist(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @Valid @RequestBody UserDocumentChecklistUpdateRequest request
    ) {
        return userDocumentChecklistService.updateChecklist(authorizationHeader, request);
    }
}
