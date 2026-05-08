package com.demodms.service;

import com.demodms.model.User;
import com.demodms.model.UserGroup;
import com.demodms.repository.GroupRepository;
import com.demodms.repository.UserRepository;
import com.demodms.util.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<User> getAll() { return userRepository.findAll(); }

    @Transactional(readOnly = true)
    public User getById(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User", id));
    }

    @Transactional
    public User update(UUID id, String email) {
        User user = getById(id);
        if (email != null) user.setEmail(email);
        return userRepository.save(user);
    }

    @Transactional
    public void deactivate(UUID id) {
        User user = getById(id);
        user.setIsActive(false);
        userRepository.save(user);
    }
}
