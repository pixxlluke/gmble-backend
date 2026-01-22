package com.luke.gambles.controller;

import com.luke.gambles.dto.LoginRequest;
import com.luke.gambles.dto.LoginResponse;
import com.luke.gambles.model.User;
import com.luke.gambles.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:4200")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        System.out.println("User object received:");
        System.out.println("Username: " + (user == null ? "null" : user.getUsername()));
        System.out.println("Password: " + (user == null ? "null" : "[HIDDEN]"));


        if(user == null) {
            System.out.println("ERROR: User object is null!");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"message\": \"Keine Daten erhalten\"}");
        }

        String username = user.getUsername();
        String password = user.getPassword();

        System.out.println("Extracted username: " + username);
        System.out.println("Extracted password length: " + (password != null ? password.length() : "null"));


        if(username == null || username.trim().isEmpty()) {
            System.out.println("ERROR: Username is empty or null");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"message\": \"Username ist erforderlich\"}");
        }

        if(password == null || password.trim().isEmpty()) {
            System.out.println("ERROR: Password is empty or null");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"message\": \"Passwort ist erforderlich\"}");
        }

        username = username.trim();
        password = password.trim();

        try {
            System.out.println("Calling service.register()...");
            User savedUser = service.register(user);
            System.out.println("SUCCESS: User registered with ID: " + savedUser.getId());


            java.util.Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", savedUser.getId());
            response.put("username", savedUser.getUsername());
            response.put("wins", savedUser.getWins() != null ? savedUser.getWins() : 0);
            response.put("message", "Registrierung erfolgreich");

            return ResponseEntity.ok(response);

        } catch(Exception e) {
            System.err.println("ERROR in service.register(): " + e.getMessage());
            e.printStackTrace();

            String errorMessage = e.getMessage();
            java.util.Map<String, String> errorResponse = new java.util.HashMap<>();
            errorResponse.put("message", errorMessage);

            if (errorMessage != null && errorMessage.contains("existiert bereits")) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        User user = service.login(loginRequest.getUsername(), loginRequest.getPassword());
        if(user != null) {

            return ResponseEntity.ok(new LoginResponse("Login erfolgreich", user));
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse("Ungültige Daten"));
        }
    }
}
