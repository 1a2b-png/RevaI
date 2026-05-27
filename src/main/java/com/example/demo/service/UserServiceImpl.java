package com.example.demo.service;

import com.example.demo.entity.User;
import com.example.demo.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    
    @Autowired
    private UserMapper userMapper;

    @Override
    public User register(String username, String password) {
        try {
            
            User existingUser = userMapper.findByUsername(username);
            if (existingUser != null) {
                throw new RuntimeException("Username already exists");
            }

            User user = new User();
            user.setUsername(username);
            
            user.setPassword(DigestUtils.md5DigestAsHex(password.getBytes()));  
            user.setCreateTime(LocalDateTime.now());
            user.setUpdateTime(LocalDateTime.now());
            
            userMapper.insert(user);

            User savedUser = userMapper.findByUsername(username);
            if (savedUser == null) {
                throw new RuntimeException("Failed to create user. Please try again");
            }
            return savedUser;
        } catch (RuntimeException e) {
            throw e; 
        } catch (Exception e) {
            throw new RuntimeException("Registration failed: " + e.getMessage(), e);
        }
    }

    @Override
    public User login(String username, String password) {
        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new RuntimeException("Invalid username or password");
        }
        
        String encryptedPassword = DigestUtils.md5DigestAsHex(password.getBytes());
        if (!user.getPassword().equals(encryptedPassword)) {
            throw new RuntimeException("Invalid username or password");
        }

        user.setPassword(null);
        return user;
    }

    @Override
    public User getProfile(Long userId) {
        User user = userMapper.findById(userId);
        if (user != null) {
            user.setPassword(null); 
        }
        return user;
    }

    @Override
    public User updateProfile(Long userId, User user) {
        User existingUser = userMapper.findById(userId);
        if (existingUser == null) {
            throw new RuntimeException("User not found");
        }

        if (user.getUsername() != null && !user.getUsername().trim().isEmpty()) {
            
            User userWithSameName = userMapper.findByUsername(user.getUsername());
            if (userWithSameName != null && !userWithSameName.getId().equals(userId)) {
                throw new RuntimeException("Username is already taken");
            }
            existingUser.setUsername(user.getUsername().trim());
        }
        if (user.getEmail() != null) {
            existingUser.setEmail(user.getEmail().trim());
        }
        if (user.getBio() != null) {
            existingUser.setBio(user.getBio().trim());
        }
        if (user.getAvatar() != null) {
            existingUser.setAvatar(user.getAvatar().trim());
        }
        existingUser.setUpdateTime(LocalDateTime.now());
        
        userMapper.update(existingUser);
        existingUser.setPassword(null);
        return existingUser;
    }

    @Override
    public List<User> searchUsers(String keyword) {
        return userMapper.searchByKeyword(keyword);
    }

    @Override
    public int countSubjects(Long userId) {
        return userMapper.countSubjectsByUserId(userId);
    }

    @Override
    public int countGroups(Long userId) {
        return userMapper.countGroupsByUserId(userId);
    }
}

