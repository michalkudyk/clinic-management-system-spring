package pl.pjatk.mas.clinic.model;

public interface UserType {

    User getUser();
    UserRole getUserRole();

    default long getId() {
        return getUser().getId();
    }

    default String getName() {
        return getUser().getName();
    }

    default String getSurname() {
        return getUser().getSurname();
    }

    default int getAge() {
        return getUser().getAge();
    }

    default String getEmail() {
        return getUser().getEmail();
    }

    default Address getAddress() {
        return getUser().getAddress();
    }
}
