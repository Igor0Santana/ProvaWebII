package com.demo.demo.controller;

import com.demo.demo.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime; 
import java.util.ArrayList;     
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/users") 
public class UsersController {

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong(); 

    
    private static class ErrorResponse {
        private String status;
        private String errorMessage;

        public ErrorResponse(HttpStatus status, String errorMessage) {
            this.status = status.name(); 
            this.errorMessage = errorMessage;
        }

        public String getStatus() { return status; }
        public String getErrorMessage() { return errorMessage; }
    }

    
    private static class UserRequest {
        private String username;
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
    }

    
    @PostMapping
    public ResponseEntity<Object> createUser(@RequestBody UserRequest userRequest) {
        if (userRequest.getUsername() == null || userRequest.getUsername().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, "username é obrigatório"));
        }
        
        final String username = userRequest.getUsername();
        boolean usernameExists = users.values().stream()
                .anyMatch(user -> user.getUsername().equalsIgnoreCase(username));

        if (usernameExists) {
            return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST, "Usuário com username: " + username + " já existe"));
        }

        long newId = counter.incrementAndGet();
        User newUser = new User(newId, username);
        users.put(newId, newUser);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(newUser);
    }

    
    @GetMapping
    public ResponseEntity<Object> findUsers(@RequestParam(name = "username", required = false) String username) {
        
        if (username == null) {
            return ResponseEntity.ok(new ArrayList<>(users.values()));
        }

        
        List<User> foundUsers = users.values().stream()
                .filter(user -> user.getUsername().equalsIgnoreCase(username))
                .collect(Collectors.toList());
    
        if (foundUsers.isEmpty()) {
            
            return ResponseEntity
                    .badRequest()
                    .body(new ErrorResponse(HttpStatus.NOT_FOUND, "usuário com username: " + username + " não encontrado"));
        } else {
            return ResponseEntity.ok(foundUsers);
        }
    }

    
    @GetMapping("/{id}")
    public ResponseEntity<Object> getUserById(@PathVariable Long id) {
        User user = users.get(id);

        if (user != null) {
            return ResponseEntity.ok(user);
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(HttpStatus.NOT_FOUND, "usuário não encontrado"));
        }
    }

   
    @PutMapping("/{id}")
    public ResponseEntity<Object> updateUser(@PathVariable Long id, @RequestBody UserRequest userRequest) {
        User existingUser = users.get(id);

        
        if (existingUser == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(HttpStatus.NOT_FOUND, "usuário não encontrado"));
        }

        
        existingUser.setUsername(userRequest.getUsername());
        existingUser.setUpdatedAt(LocalDateTime.now());
        
        return ResponseEntity.ok(existingUser);
    }

    
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteUser(@PathVariable Long id) {
        
        if (!users.containsKey(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(HttpStatus.NOT_FOUND, "usuário não encontrado"));
        }

        
        users.remove(id);
        
        
        return ResponseEntity.noContent().build();
    }
}