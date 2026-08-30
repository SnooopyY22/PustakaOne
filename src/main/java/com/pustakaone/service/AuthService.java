package com.pustakaone.service;

import com.pustakaone.dao.UserDao;
import com.pustakaone.model.User;
import com.pustakaone.security.SessionService;
import com.pustakaone.util.PasswordUtil;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    private final UserDao userDao;
    private final SessionService sessionService;
    public AuthService(UserDao userDao, SessionService sessionService) {
        this.userDao = userDao;
        this.sessionService = sessionService;
    }
    public Optional<User> login(String nisn, String password) {
        if (nisn == null || nisn.isBlank() || password == null) return Optional.empty();
        User user = userDao.findByNisn(nisn.trim());
        if (user == null || !PasswordUtil.verify(password, user.getPassword())) return Optional.empty();
        sessionService.login(user);
        return Optional.of(user);
    }
    public void logout() { sessionService.logout(); }
}