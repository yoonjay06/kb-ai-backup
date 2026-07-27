package com.kb.tradeon.service;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.UserDocumentChecklistItem;
import com.kb.tradeon.dto.UserDocumentChecklistItemResponse;
import com.kb.tradeon.dto.UserDocumentChecklistUpdateRequest;
import com.kb.tradeon.repository.UserDocumentChecklistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserDocumentChecklistService {

    private final UserDocumentChecklistRepository userDocumentChecklistRepository;
    private final AuthService authService;

    public UserDocumentChecklistService(
            UserDocumentChecklistRepository userDocumentChecklistRepository,
            AuthService authService
    ) {
        this.userDocumentChecklistRepository = userDocumentChecklistRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<UserDocumentChecklistItemResponse> findChecklist(String authorizationHeader) {
        AppUser user = authService.requireUser(authorizationHeader);
        return userDocumentChecklistRepository.findByUserOrderByProductNameAscDocumentNameAsc(user)
                .stream()
                .map(UserDocumentChecklistItemResponse::from)
                .toList();
    }

    @Transactional
    public UserDocumentChecklistItemResponse updateChecklist(
            String authorizationHeader,
            UserDocumentChecklistUpdateRequest request
    ) {
        AppUser user = authService.requireUser(authorizationHeader);
        UserDocumentChecklistItem item = userDocumentChecklistRepository
                .findByUserAndProductKeyAndDocumentName(user, request.productKey(), request.documentName())
                .map(existing -> {
                    existing.update(request.checked(), request.productName());
                    return existing;
                })
                .orElseGet(() -> new UserDocumentChecklistItem(
                        user,
                        request.productKey(),
                        request.productName(),
                        request.documentName(),
                        request.checked()
                ));

        return UserDocumentChecklistItemResponse.from(userDocumentChecklistRepository.save(item));
    }
}
