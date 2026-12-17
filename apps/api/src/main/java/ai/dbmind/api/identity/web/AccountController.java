package ai.dbmind.api.identity.web;

import ai.dbmind.api.identity.application.GetCurrentUser;
import ai.dbmind.api.shared.security.CurrentUser;
import ai.dbmind.contract.api.AccountApi;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AccountController implements AccountApi {

    private final GetCurrentUser getCurrentUser;
    private final CurrentUser currentUser;

    AccountController(GetCurrentUser getCurrentUser, CurrentUser currentUser) {
        this.getCurrentUser = getCurrentUser;
        this.currentUser = currentUser;
    }

    @Override
    public ResponseEntity<ai.dbmind.contract.model.CurrentUser> getCurrentUser() {
        return ResponseEntity.ok(CurrentUserMapper.toDto(getCurrentUser.handle(currentUser.id())));
    }
}
