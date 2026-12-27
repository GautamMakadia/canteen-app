package com.botmg3002.canteen.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.botmg3002.canteen.schema.user.UserResponse;
import com.botmg3002.canteen.security.AuthenticatedUser;

@RestController
@RequestMapping("/user")
public class UserController {

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getActive(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(new UserResponse(user.userId(), user.email(), user.role()));
    }
}
