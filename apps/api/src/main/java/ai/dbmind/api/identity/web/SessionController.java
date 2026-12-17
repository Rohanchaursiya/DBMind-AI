package ai.dbmind.api.identity.web;

import ai.dbmind.api.identity.application.LoginUser;
import ai.dbmind.api.identity.application.Logout;
import ai.dbmind.api.identity.application.RefreshSession;
import ai.dbmind.api.identity.domain.SessionExpiredException;
import ai.dbmind.api.shared.web.Problems;
import ai.dbmind.contract.api.SessionApi;
import ai.dbmind.contract.model.CurrentUser;
import ai.dbmind.contract.model.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SessionController implements SessionApi {

    private final LoginUser loginUser;
    private final RefreshSession refreshSession;
    private final Logout logout;
    private final SessionCookies cookies;
    private final HttpServletRequest request;

    SessionController(LoginUser loginUser, RefreshSession refreshSession, Logout logout, SessionCookies cookies,
            HttpServletRequest request) {
        this.loginUser = loginUser;
        this.refreshSession = refreshSession;
        this.logout = logout;
        this.cookies = cookies;
        this.request = request;
    }

    @Override
    public ResponseEntity<CurrentUser> login(LoginRequest body) {
        var result = loginUser.handle(new LoginUser.Command(body.email(), body.password(), request.getRemoteAddr()));
        return ResponseEntity.ok().headers(cookies.set(result.session())).body(CurrentUserMapper.toDto(result.user()));
    }

    @Override
    public ResponseEntity<Void> refreshSession(String refreshToken) {
        return ResponseEntity.noContent().headers(cookies.set(refreshSession.handle(refreshToken))).build();
    }

    @Override
    public ResponseEntity<Void> logout(String refreshToken) {
        logout.handle(refreshToken);
        return ResponseEntity.noContent().headers(cookies.clear()).build();
    }

    /** A failed refresh also clears the cookies, so the browser stops sending a dead session. */
    @ExceptionHandler(SessionExpiredException.class)
    ResponseEntity<ProblemDetail> sessionExpired(SessionExpiredException ex) {
        return ResponseEntity.status(Problems.statusOf(ex)).headers(cookies.clear()).body(Problems.from(ex));
    }
}
