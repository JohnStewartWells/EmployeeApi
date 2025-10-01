package com.reliaquest.api.controller;

import javax.naming.directory.InvalidSearchControlsException;
import javax.swing.text.html.parser.Entity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.EmployeeById;
import com.reliaquest.api.model.EmployeeList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserter;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class EmployeeController implements IEmployeeController {

    private final WebClient webClient;
    Logger logger = LoggerFactory.getLogger(EmployeeController.class);

    @Autowired
    public EmployeeController(WebClient employeeWebClient) { // Inject by bean name
        this.webClient = employeeWebClient ;
    }

    private ObjectMapper mapper = new ObjectMapper();


    private List<Employee> fetchEmployees(){
        //this could be changed to .trace depending on how big our application is/how often this will be called.
        logger.info("Fetching all employees");

        //I would love to add a .retryWhen for 429 error codes,
        // my newborn means have enough time to really make this code as clean as I'd like...
        EmployeeList response =
                webClient
                        .get()
                        .uri("")
                        .retrieve()
                        .bodyToMono(EmployeeList.class)
                        .block();

        //nullcheck before getting the data we need from the response
        List<Employee> listOfEmployees = new ArrayList<>();
        if(response != null && response.data != null)
            listOfEmployees = response.data;
        else
            logger.info("List of employees returned was null. Please verify the service is up and running.");
        return listOfEmployees;
    }

    @Override
    public ResponseEntity<List<Employee>> getAllEmployees() {
        logger.info("Entered Method: getAllEmployees");
        return new ResponseEntity<List<Employee>>(fetchEmployees(), HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<Employee>> getEmployeesByNameSearch(String searchString) {
        logger.info("Entered Method: getEmployeesByName");
        List<Employee> employeeList = fetchEmployees().stream().filter(employee -> employee.getEmployee_name().contains(searchString)).toList();;
        return new ResponseEntity<List<Employee>>(employeeList, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<Employee> getEmployeeById(String id) {
        logger.info("Entered Method: getEmployeeById");

        //The error could be cleaned up a little, maybe add a custom Exception type here.
        EmployeeById response =
                webClient
                        .get()
                        .uri("/" + id)
                        .retrieve()
                        .onStatus(status -> status.value() == 404,
                                result-> Mono.error(new InvalidSearchControlsException("no employee found with the given Id")))
                        .bodyToMono(EmployeeById.class).block();

        assert response != null; //this shouldn't be a problem as a 404 is returned if the employee can't be fetched by ID.
        return new ResponseEntity<Employee>(response.employee, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<Integer> getHighestSalaryOfEmployees() {
        logger.info("Entered Method: getHighestSalaryOfEmployees.");
        List<Employee> sortedBySalary = fetchEmployees();
        sortedBySalary.sort(Comparator.comparing(Employee::getEmployee_salary).reversed());

        return new ResponseEntity<Integer>(sortedBySalary.get(0).getEmployee_salary(), HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<String>> getTopTenHighestEarningEmployeeNames() {
        logger.info("Entered Method: getTopTenHighestEarningEmployeeNames.");
        List<Employee> sortedBySalary = fetchEmployees();
        sortedBySalary.sort(Comparator.comparing(Employee::getEmployee_salary).reversed());

        //get just the top 10, names only.
        List<String> names = sortedBySalary.stream()
                .limit(10)
                .map(Employee::getEmployee_name)
                .toList();

        return new ResponseEntity<List<String>>(names , HttpStatus.OK);
    }

    @Override
    public ResponseEntity<EmployeeById> createEmployee(Object employeeInput) {
        logger.info("Entered Method: createEmployee.");
        String employeeInputJson = "";
        try {
             employeeInputJson = mapper.writeValueAsString(employeeInput);
        }catch(JsonProcessingException e){
            logger.error("Could not JSONify employee given in createEmployee method.");
        }

        //write some checks here, ex: age w/in bounds.

        EmployeeById response = webClient
                .post()
                .uri("" )
                .header("Content-Type", "application/json")
                .bodyValue(BodyInserters.fromValue(employeeInputJson))
                .retrieve()
                .bodyToMono(EmployeeById.class).block();

        return new ResponseEntity<EmployeeById>(response, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<String> deleteEmployeeById(String id) {


        return null;
    }
}