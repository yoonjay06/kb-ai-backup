package com.kb.tradeon.dto;

import com.kb.tradeon.domain.UserDocumentChecklistItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "사용자 프로필 서류 체크 상태")
public record UserDocumentChecklistItemResponse(
        Long id,
        String productKey,
        String productName,
        String documentName,
        boolean checked,
        LocalDateTime updatedAt
) {
    public static UserDocumentChecklistItemResponse from(UserDocumentChecklistItem item) {
        return new UserDocumentChecklistItemResponse(
                item.getId(),
                item.getProductKey(),
                item.getProductName(),
                item.getDocumentName(),
                item.isChecked(),
                item.getUpdatedAt()
        );
    }
}
