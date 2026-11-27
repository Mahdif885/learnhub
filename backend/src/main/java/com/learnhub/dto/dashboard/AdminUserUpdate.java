package com.learnhub.dto.dashboard;

import com.learnhub.domain.Role;

/** Change a user's role and/or enable or disable the account. Null fields are left as they are. */
public record AdminUserUpdate(Role role, Boolean enabled) {}
