package com.ruralmart.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }

        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<String> handleProductNotFound(ProductNotFoundException ex){

        return new ResponseEntity<>(ex.getMessage(), HttpStatus.NOT_FOUND);

    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<String> handleUserAlreadyExists(UserAlreadyExistsException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }

    @ExceptionHandler(ShopAlreadyExistsException.class)
    public ResponseEntity<String> handleShopAlreadyExistsException(
            ShopAlreadyExistsException ex) {

        return ResponseEntity
                .badRequest()
                .body(ex.getMessage());
    }

    @ExceptionHandler(OtpValidationException.class)
    public ResponseEntity<String> handleOtpValidationException(
            OtpValidationException ex) {

        return ResponseEntity
                .badRequest()
                .body(ex.getMessage());
    }

    // NEW: SMTP/auth failures (e.g. wrong Gmail App Password, host
    // unreachable) surface as a MailException from JavaMailSender. Without
    // this handler they'd fall through as an opaque 500 with no message.
    @ExceptionHandler(MailException.class)
    public ResponseEntity<String> handleMailException(MailException ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Couldn't send the verification email. Please try again in a moment.");
    }

    // NEW: thrown by UserServiceImpl.login() via AuthenticationManager
    // when the account exists but the password is wrong, or the account
    // doesn't exist at all (DaoAuthenticationProvider maps "user not
    // found" to BadCredentialsException too, so this never leaks which
    // case occurred - prevents account enumeration).
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<String> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body("Invalid email or password");
    }

    // NEW: thrown at login when the account's enabled/locked/expired
    // status (checked by DaoAuthenticationProvider) fails.
    @ExceptionHandler({DisabledException.class, LockedException.class})
    public ResponseEntity<String> handleAccountStatus(AuthenticationException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body("This account is disabled or locked. Please contact support.");
    }

    // Catch-all for any other AuthenticationException from login
    // (e.g. AccountExpiredException, CredentialsExpiredException).
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> handleAuthenticationException(AuthenticationException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body("Invalid email or password");
    }

    // NEW: thrown by ProductServiceImpl when an ADMIN tries to
    // update/delete a product belonging to a different shop. Previously
    // unhandled -> fell through as a generic 500 instead of a clean 403.
    @ExceptionHandler(UnauthorizedProductAccessException.class)
    public ResponseEntity<String> handleUnauthorizedProductAccess(
            UnauthorizedProductAccessException ex) {

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ex.getMessage());
    }

    @ExceptionHandler(OrderCancellationException.class)
    public ResponseEntity<String> handleOrderCancellation(
            OrderCancellationException ex) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ex.getMessage());
    }

    @ExceptionHandler(OrderStatusException.class)
    public ResponseEntity<String> handleOrderStatus(
            OrderStatusException ex) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ex.getMessage());
    }
}