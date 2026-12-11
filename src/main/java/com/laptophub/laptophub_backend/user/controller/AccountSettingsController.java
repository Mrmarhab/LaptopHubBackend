package com.laptophub.laptophub_backend.user.controller;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;
import com.laptophub.laptophub_backend.user.dto.request.*;
import com.laptophub.laptophub_backend.user.service.AccountSettingsService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping(ApiConstants.API_VERSION+"/users/me")
public class AccountSettingsController {
 private final AccountSettingsService service;
 public AccountSettingsController(AccountSettingsService service){this.service=service;}
 private ResponseEntity<ApiResponse<Void>> ok(String msg){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success(msg));}
 @PostMapping("/change-password") public ResponseEntity<ApiResponse<Void>> password(@Valid @RequestBody ChangePasswordRequest r){service.changePassword(r);return ok("Password changed. Sign in again.");}
 @PostMapping("/email/change-request") public ResponseEntity<ApiResponse<Void>> email(@Valid @RequestBody EmailChangeRequest r){service.requestEmail(r);return ok("Verification requested");}
 @PostMapping("/email/confirm-change") public ResponseEntity<ApiResponse<Void>> emailConfirm(@Valid @RequestBody ConfirmEmailChangeRequest r){service.confirmEmail(r);return ok("Email changed. Sign in again.");}
 @PostMapping("/phone/change-request") public ResponseEntity<ApiResponse<Void>> phone(@Valid @RequestBody PhoneChangeRequest r){service.requestPhone(r);return ok("Verification requested");}
 @PostMapping("/phone/confirm-change") public ResponseEntity<ApiResponse<Void>> phoneConfirm(@Valid @RequestBody ConfirmPhoneChangeRequest r){service.confirmPhone(r);return ok("Phone changed. Sign in again.");}
}
