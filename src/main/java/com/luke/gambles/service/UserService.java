package com.luke.gambles.service;

import com.luke.gambles.model.User;
import com.luke.gambles.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository repo;

    public UserService(UserRepository repo) {
        this.repo = repo;
    }

    public User register(User user) throws Exception {
        if(repo.findByUsername(user.getUsername()) != null) {
            throw new Exception("Username existiert bereits");
        }

        return repo.save(user);
    }

    public User login(String username, String password) {
        User user = repo.findByUsername(username);
        if(user != null && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }
}
