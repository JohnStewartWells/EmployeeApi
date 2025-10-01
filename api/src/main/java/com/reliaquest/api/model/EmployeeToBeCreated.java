package com.reliaquest.api.model;

import lombok.Getter;
import lombok.Setter;

public class EmployeeToBeCreated {

    @Getter @Setter private String name;
    @Getter @Setter private Integer salary;
    @Getter @Setter private Integer age;
    @Getter @Setter private String title;

    public EmployeeToBeCreated () {
    }

}
