package com.uni.schedule.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;


@Component("access")
public class Access {
    public static AuthUser current() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof AuthUser u)) {
            throw new org.springframework.security.access.AccessDeniedException("Not authenticated");
        }
        return u;
    }


    public boolean selfOrStaff(Long studentId) {
        AuthUser u = current();
        return u.isAdmin() || u.isService() || (u.isStudent() && u.userId().equals(studentId));
    }
}
