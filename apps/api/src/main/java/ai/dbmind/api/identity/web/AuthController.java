package ai.dbmind.api.identity.web;

import ai.dbmind.api.identity.application.RegisterUser;
import ai.dbmind.api.identity.application.RequestPasswordReset;
import ai.dbmind.api.identity.application.ResendVerificationEmail;
import ai.dbmind.api.identity.application.ResetPassword;
import ai.dbmind.api.identity.application.VerifyEmail;
import ai.dbmind.contract.api.AuthApi;
import ai.dbmind.contract.model.ForgotPasswordRequest;
import ai.dbmind.contract.model.RegisterRequest;
import ai.dbmind.contract.model.ResendVerificationRequest;
import ai.dbmind.contract.model.ResetPasswordRequest;
import ai.dbmind.contract.model.VerifyEmailRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Thin adapter: maps contract DTOs to use-case input. No business logic here. */
@RestController
class AuthController implements AuthApi {

    private final RegisterUser registerUser;
    private final VerifyEmail verifyEmail;
    private final ResendVerificationEmail resendVerificationEmail;
    private final RequestPasswordReset requestPasswordReset;
    private final ResetPassword resetPassword;

    AuthController(RegisterUser registerUser, VerifyEmail verifyEmail,
            ResendVerificationEmail resendVerificationEmail, RequestPasswordReset requestPasswordReset,
            ResetPassword resetPassword) {
        this.registerUser = registerUser;
        this.verifyEmail = verifyEmail;
        this.resendVerificationEmail = resendVerificationEmail;
        this.requestPasswordReset = requestPasswordReset;
        this.resetPassword = resetPassword;
    }

    @Override
    public ResponseEntity<Void> register(RegisterRequest request) {
        registerUser.handle(new RegisterUser.Command(request.email(), request.displayName(), request.password()));
        return ResponseEntity.accepted().build();
    }

    @Override
    public ResponseEntity<Void> verifyEmail(VerifyEmailRequest request) {
        verifyEmail.handle(request.token());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> resendVerificationEmail(ResendVerificationRequest request) {
        resendVerificationEmail.handle(request.email());
        return ResponseEntity.accepted().build();
    }

    @Override
    public ResponseEntity<Void> forgotPassword(ForgotPasswordRequest request) {
        requestPasswordReset.handle(request.email());
        return ResponseEntity.accepted().build();
    }

    @Override
    public ResponseEntity<Void> resetPassword(ResetPasswordRequest request) {
        resetPassword.handle(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }
}
