package model;

import util.ValidationUtils;

/**
 * Abstraction: common details and behaviour of every person in the system.
 */
public abstract class Person {
    private String name;
    private String phone;

    protected Person(String name, String phone) {
        setName(name);
        setPhone(phone);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = ValidationUtils.requireName(name);
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = ValidationUtils.requirePhone(phone);
    }

    /** Polymorphism: subclasses decide how a person is displayed. */
    public abstract String getDisplayName();
}
