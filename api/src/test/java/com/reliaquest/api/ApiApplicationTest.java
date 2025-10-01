package com.reliaquest.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.reliaquest.api.controller.EmployeeController;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeToBeCreated;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

@SpringBootTest
class ApiApplicationTest {

    @Autowired
    EmployeeController employeeController;


    @Test
    void someTest() throws JsonProcessingException {

        //Manual testing was done here on all methods; Newborn baby means I wish I had more time to write tests.
        //sorry about that.

        //employeeController.getTopTenHighestEarningEmployeeNames();
        //employeeController.getEmployeesByNameSearch("Bernard McGlynn");

        EmployeeToBeCreated employee = new EmployeeToBeCreated();
        employee.setAge(24);
        employee.setName("Its 4AM");
        employee.setSalary(40000);
        employee.setTitle("CM");

        employeeController.createEmployee(employee);
    }
}
