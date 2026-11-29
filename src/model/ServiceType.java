package model;

public enum ServiceType {
    CASH_DEPOSIT("Cash Deposit"),
    CASH_WITHDRAWAL("Cash Withdrawal"),
    ACCOUNT_ENQUIRY("Account Enquiry"),
    NEW_ACCOUNT("New Account"),
    OTHER("Other Banking Services");

    private final String displayName;

    ServiceType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static ServiceType fromDisplayName(String value) {
        if (value != null) {
            for (ServiceType type : values()) {
                if (type.displayName.equalsIgnoreCase(value.trim())) {
                    return type;
                }
            }
        }
        return OTHER;
    }
}
