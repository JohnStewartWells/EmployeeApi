package com.reliaquest.api.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class EmployeeList {

    public List<Employee> data;
    public String status;

    public EmployeeList(){

    }

}
