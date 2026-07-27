package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeDocumentChecklistItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "거래별 상품 서류 체크 상태")
public record TradeDocumentChecklistItemResponse(
        Long id,
        Long tradeId,
        String productKey,
        String productName,
        String documentName,
        boolean checked,
        LocalDateTime updatedAt
) {
    public static TradeDocumentChecklistItemResponse from(TradeDocumentChecklistItem item) {
        return new TradeDocumentChecklistItemResponse(
                item.getId(),
                item.getTrade().getId(),
                item.getProductKey(),
                item.getProductName(),
                item.getDocumentName(),
                item.isChecked(),
                item.getUpdatedAt()
        );
    }
}
