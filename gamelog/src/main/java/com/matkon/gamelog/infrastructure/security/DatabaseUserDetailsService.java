package com.matkon.gamelog.infrastructure.security;

import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DatabaseUserDetailsService implements UserDetailsService {

    private final UserJpaRepository userJpaRepository;

    @Override
    public UserDetails loadUserByUsername(String username) {
        return userJpaRepository.findByUsernameIgnoreCase(username)
                .map(user -> new AuthenticatedUser(user.getId(), user.getUsername(), user.getPasswordHash(),
                        user.isEnabled(), AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name())))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
