package crediya.authentication.model.role;

import crediya.authentication.model.exception.ValidationException;

public enum RoleType {
    ADMIN(1, "ADMIN"),
    ADVISOR(2, "ADVISOR"),
    CUSTOMER(3, "CUSTOMER");
    
    private final int id;
    private final String name;
    
    RoleType(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public static RoleType fromName(String name) {
        if (name == null) {
            throw new ValidationException("role", "Role name cannot be null");
        }
        
        for (RoleType roleType : RoleType.values()) {
            if (roleType.name.equalsIgnoreCase(name)) {
                return roleType;
            }
        }
        
        throw new ValidationException("role", "Unknown role name: " + name);
    }
    
    public static RoleType fromId(int id) {
        for (RoleType roleType : RoleType.values()) {
            if (roleType.id == id) {
                return roleType;
            }
        }
        throw new ValidationException("role", "Unknown role ID: " + id);
    }
    
    public static RoleType fromId(String idStr) {
        if (idStr == null) {
            throw new ValidationException("role", "Role ID cannot be null");
        }
        
        try {
            int id = Integer.parseInt(idStr);
            return fromId(id);
        } catch (NumberFormatException e) {
            throw new ValidationException("role", "Invalid role ID format: " + idStr);
        }
    }
}