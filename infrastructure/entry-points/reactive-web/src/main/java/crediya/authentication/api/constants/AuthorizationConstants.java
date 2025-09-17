package crediya.authentication.api.constants;

public final class AuthorizationConstants {

    public static final class Resources {
        public static final String USER_MANAGEMENT = "user-management";
        public static final String LOAN_APPLICATIONS = "loan-applications";
        public static final String AUTHENTICATION = "authentication";

        private Resources() {}
    }

    public static final class Actions {
        public static final String CREATE = "CREATE";
        public static final String UPDATE = "UPDATE";
        public static final String DELETE = "DELETE";
        public static final String VIEW_ALL = "VIEW_ALL";
        public static final String VIEW_OWN = "VIEW_OWN";
        public static final String LOGIN = "LOGIN";
        public static final String MANAGE_ROLES = "MANAGE_ROLES";

        private Actions() {}
    }

    private AuthorizationConstants() {}
}