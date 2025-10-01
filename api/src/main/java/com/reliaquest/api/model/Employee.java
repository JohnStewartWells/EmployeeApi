package com.reliaquest.api.model;

import lombok.Getter;
import lombok.Setter;


import java.util.UUID;


public class Employee {

    @Getter @Setter private UUID id;
    @Getter @Setter private String employee_name;
    @Getter @Setter private Integer employee_salary;
    @Getter @Setter private Integer employee_age;
    @Getter @Setter private String employee_title;
    @Getter @Setter private String employee_email;

    public Employee () {
    }

}
