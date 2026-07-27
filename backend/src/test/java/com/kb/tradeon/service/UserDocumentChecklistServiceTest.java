package com.kb.tradeon.service;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.UserDocumentChecklistItem;
import com.kb.tradeon.domain.UserRole;
import com.kb.tradeon.dto.UserDocumentChecklistItemResponse;
import com.kb.tradeon.dto.UserDocumentChecklistUpdateRequest;
import com.kb.tradeon.repository.UserDocumentChecklistRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserDocumentChecklistServiceTest {

    private static final String AUTH_HEADER = "Bearer test-token";

    private final UserDocumentChecklistRepository repository = mock(UserDocumentChecklistRepository.class);
    private final AuthService authService = mock(AuthService.class);
    private final UserDocumentChecklistService service = new UserDocumentChecklistService(repository, authService);
    private final AppUser user = new AppUser("testuser", "테스트 사용자", "hash", UserRole.USER);

    @Test
    void createsUserChecklistItemWhenMissing() {
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(repository.findByUserAndProductKeyAndDocumentName(user, "fx-insurance", "사업자등록증"))
                .thenReturn(Optional.empty());
        when(repository.save(any(UserDocumentChecklistItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDocumentChecklistItemResponse response = service.updateChecklist(
                AUTH_HEADER,
                new UserDocumentChecklistUpdateRequest("fx-insurance", "환변동보험", "사업자등록증", true)
        );

        assertThat(response.productKey()).isEqualTo("fx-insurance");
        assertThat(response.productName()).isEqualTo("환변동보험");
        assertThat(response.documentName()).isEqualTo("사업자등록증");
        assertThat(response.checked()).isTrue();
    }

    @Test
    void updatesExistingUserChecklistItem() {
        UserDocumentChecklistItem existing = new UserDocumentChecklistItem(
                user,
                "fx-insurance",
                "Fx Insurance",
                "Business Registration",
                true
        );
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(repository.findByUserAndProductKeyAndDocumentName(user, "fx-insurance", "Business Registration"))
                .thenReturn(Optional.of(existing));
        when(repository.save(any(UserDocumentChecklistItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDocumentChecklistItemResponse response = service.updateChecklist(
                AUTH_HEADER,
                new UserDocumentChecklistUpdateRequest("fx-insurance", "Fx Insurance", "Business Registration", false)
        );

        assertThat(response.productKey()).isEqualTo("fx-insurance");
        assertThat(response.checked()).isFalse();
        verify(repository).save(existing);
    }

    @Test
    void listsUserChecklistItems() {
        UserDocumentChecklistItem item = new UserDocumentChecklistItem(
                user,
                "fx-insurance",
                "환변동보험",
                "사업자등록증",
                true
        );
        when(authService.requireUser(AUTH_HEADER)).thenReturn(user);
        when(repository.findByUserOrderByProductNameAscDocumentNameAsc(user)).thenReturn(List.of(item));

        List<UserDocumentChecklistItemResponse> response = service.findChecklist(AUTH_HEADER);

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().productKey()).isEqualTo("fx-insurance");
        assertThat(response.getFirst().checked()).isTrue();
    }
}
