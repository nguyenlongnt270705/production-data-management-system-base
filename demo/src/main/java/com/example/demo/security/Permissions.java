package com.example.demo.security;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class Permissions {
    public static final String USER_VIEW = "USER_VIEW";
    public static final String USER_CREATE = "USER_CREATE";
    public static final String USER_UPDATE = "USER_UPDATE";
    public static final String USER_CHANGE_STATUS = "USER_CHANGE_STATUS";
    public static final String USER_ASSIGN_ROLE = "USER_ASSIGN_ROLE";
    public static final String USER_DELETE = "USER_DELETE";

    public static final String ROLE_VIEW = "ROLE_VIEW";
    public static final String ROLE_CREATE = "ROLE_CREATE";
    public static final String ROLE_UPDATE = "ROLE_UPDATE";
    public static final String ROLE_DELETE = "ROLE_DELETE";
    public static final String ROLE_ASSIGN_PERMISSION = "ROLE_ASSIGN_PERMISSION";

    public static final String PERMISSION_VIEW = "PERMISSION_VIEW";
    public static final String PERMISSION_CREATE = "PERMISSION_CREATE";
    public static final String PERMISSION_UPDATE = "PERMISSION_UPDATE";
    public static final String PERMISSION_DELETE = "PERMISSION_DELETE";

    public static final String SESSION_VIEW = "SESSION_VIEW";
    public static final String SESSION_VIEW_ALL = "SESSION_VIEW_ALL";
    public static final String SESSION_CREATE = "SESSION_CREATE";
    public static final String SESSION_UPDATE = "SESSION_UPDATE";
    public static final String SESSION_CLOSE = "SESSION_CLOSE";
    public static final String SESSION_FOREMAN_CONFIRM = "SESSION_FOREMAN_CONFIRM";
    public static final String SESSION_EXPORT = "SESSION_EXPORT";

    public static final String APPROVAL_VIEW = "APPROVAL_VIEW";
    public static final String APPROVAL_VIEW_ALL = "APPROVAL_VIEW_ALL";
    public static final String APPROVAL_APPROVE = "APPROVAL_APPROVE";
    public static final String APPROVAL_REJECT = "APPROVAL_REJECT";
}
