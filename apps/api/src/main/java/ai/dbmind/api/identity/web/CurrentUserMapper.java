package ai.dbmind.api.identity.web;

import ai.dbmind.api.identity.domain.User;
import ai.dbmind.contract.model.CurrentUser;

final class CurrentUserMapper {

    private CurrentUserMapper() {}

    static CurrentUser toDto(User user) {
        return new CurrentUser(user.id(), user.email().value(), user.displayName());
    }
}
