package com.esd.roomswap.security;

import com.esd.roomswap.repository.AdminRepository;
import com.esd.roomswap.repository.StudentRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Runs after Google has authenticated the user. Maps the verified Google e-mail to an
 * application role (RBAC):  admins table -> ROLE_ADMIN,  students table -> ROLE_STUDENT.
 * Any other Google account is rejected.
 */
@Service
public class AppOidcUserService extends OidcUserService {

    private final AdminRepository adminRepo;
    private final StudentRepository studentRepo;

    public AppOidcUserService(AdminRepository adminRepo, StudentRepository studentRepo) {
        this.adminRepo = adminRepo;
        this.studentRepo = studentRepo;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);

        String email = oidcUser.getEmail();
        if (email == null || !Boolean.TRUE.equals(oidcUser.getEmailVerified())) {
            throw new OAuth2AuthenticationException(new OAuth2Error("unverified_email"),
                    "Your Google account does not have a verified e-mail address.");
        }
        email = email.toLowerCase(Locale.ROOT);

        List<GrantedAuthority> authorities;
        if (adminRepo.findByEmailIgnoreCase(email).isPresent()) {
            authorities = List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
        } else if (studentRepo.findByEmailIgnoreCase(email).isPresent()) {
            authorities = List.of(new SimpleGrantedAuthority("ROLE_STUDENT"));
        } else {
            throw new OAuth2AuthenticationException(new OAuth2Error("not_registered"),
                    "This Google account is not registered in the system.");
        }
        // "email" as the name attribute => Authentication.getName() returns the e-mail
        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo(), "email");
    }
}
