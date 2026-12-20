package pl.pjatk.mas.clinic.model;

import lombok.Getter;

@Getter
public enum Day {
    MONDAY(1),
    TUESDAY(2),
    WEDNESDAY(3),
    THURSDAY(4),
    FRIDAY(5),
    SATURDAY(6);
    private final int order;

    Day(int order) {
        this.order = order;
    }

}
