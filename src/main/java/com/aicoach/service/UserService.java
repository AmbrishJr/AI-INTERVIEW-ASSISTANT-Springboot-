package com.aicoach.service;

import com.aicoach.entity.User;
import com.aicoach.exception.DuplicateUsernameException;
import com.aicoach.repository.UserRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String rawUsername, String rawPassword) {
        String username = rawUsername.trim();
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateUsernameException();
        }
        String hashedPassword = passwordEncoder.encode(rawPassword);
        try {
            return userRepository.save(new User(username, hashedPassword));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateUsernameException();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String rawUsername) throws UsernameNotFoundException {
        String username = rawUsername == null ? "" : rawUsername.trim();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username or password"));
        return new AuthenticatedUser(user.getId(), user.getUsername(), user.getPassword());
    }

    public static final class AuthenticatedUser extends org.springframework.security.core.userdetails.User {
        private final String id;

        public AuthenticatedUser(String id, String username, String password) {
            super(username, password, List.of(new SimpleGrantedAuthority("ROLE_USER")));
            this.id = id;
        }

        public String getId() {
            return id;
        }
    }
}
