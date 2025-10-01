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
        employeeController.deleteEmployeeById("57d93ce9-f1be-4576-8910-9de1363988c5");
        employeeController.getAllEmployees();
//        employeeController.getEmployeeById("ad533ff2-c3a6-4182-a5be-f641c4d1532a");
//        employeeController.getTopTenHighestEarningEmployeeNames();
//        employeeController.getEmployeesByNameSearch("Mr");

        EmployeeToBeCreated employee = new EmployeeToBeCreated();
        employee.setAge(24);
        employee.setName("It's 4AM");
        employee.setSalary(40000);
        employee.setTitle("CM");

        employeeController.createEmployee(employee);
    }
}
