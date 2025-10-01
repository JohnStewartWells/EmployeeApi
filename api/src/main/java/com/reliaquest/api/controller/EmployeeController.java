package com.reliaquest.api.controller;

import javax.naming.directory.InvalidSearchControlsException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reliaquest.api.model.*;
import org.apache.coyote.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

@Service
public class EmployeeController implements IEmployeeController {

    private final WebClient webClient;
    Logger logger = LoggerFactory.getLogger(EmployeeController.class);

    @Autowired
    public EmployeeController(WebClient employeeWebClient) { // Inject by bean name
        this.webClient = employeeWebClient ;
    }

    private ObjectMapper mapper = new ObjectMapper();


    private ResponseEntity<List<Employee>> fetchEmployees(){
        //this could be changed to .trace depending on how big our application is/how often this will be called.
        logger.info("Fetching all employees");

        List<Employee> listOfEmployees = new ArrayList<>();
        EmployeeList response = null;
        try{
            response = webClient
                    .get()
                    .uri("")
                    .retrieve()
                    .bodyToMono(EmployeeList.class)
                    .retryWhen(Retry.backoff(3, Duration.ofSeconds(2))
                            .filter(throwable -> throwable instanceof WebClientResponseException &&
                                    ((WebClientResponseException) throwable).getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
                            .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> {
                                throw new RuntimeException("Server responded with too many requests and all retries failed.");
                            }))
                    .block();
        }catch(RuntimeException e){
            //This error catch may be a bit too generic.
            logger.error(e.getMessage());
            return new ResponseEntity<>(HttpStatus.TOO_MANY_REQUESTS);
        }

        //nullcheck before getting the data we need from the response
        if(response != null && response.data != null)
            listOfEmployees = response.data;
        else{
            logger.info("List of employees returned was null. Please verify the service is up and running.");
            return new ResponseEntity<>(listOfEmployees, HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return new ResponseEntity<List<Employee>>(listOfEmployees, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<Employee>> getAllEmployees() {
        logger.info("Entered Method: getAllEmployees");
        return fetchEmployees();
    }

    @Override
    public ResponseEntity<List<Employee>> getEmployeesByNameSearch(String searchString) {
        logger.info("Entered Method: getEmployeesByName");

        ResponseEntity<List<Employee>> response = fetchEmployees();
        if(response.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
            return new ResponseEntity<>(HttpStatus.TOO_MANY_REQUESTS);

        //there is an edge case here of throwing these errors when the DB is empty.
        if(response.getBody() == null)
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);

        List<Employee> employeeList = response.getBody().stream().filter(employee -> employee.getEmployee_name().contains(searchString)).toList();;
        return new ResponseEntity<List<Employee>>(employeeList, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<Employee> getEmployeeById(String id) {
        logger.info("Entered Method: getEmployeeById");

        EmployeeById response = null;
        try{
            response = webClient
                    .get()
                    .uri("/" + id)
                    .retrieve()
                    .onStatus(status -> status.value() == 404,
                            result-> Mono.error(new InvalidSearchControlsException("no employee found with the given Id")))
                    .bodyToMono(EmployeeById.class)
                    .retryWhen(Retry.backoff(3, Duration.ofSeconds(2))
                            .filter(throwable -> throwable instanceof WebClientResponseException &&
                                    ((WebClientResponseException) throwable).getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
                            .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> {
                                throw new RuntimeException("Server responded with too many requests and all retries failed.");
                            }))
                    .block();
        }catch(RuntimeException e){
            //This error catch may be a bit too generic.
            logger.error(e.getMessage());
            return new ResponseEntity<>(HttpStatus.TOO_MANY_REQUESTS);
        }

        //This is a bad way of doing it.. since we're getting 404's on an empty search
        // there's not a great way of knowing the reason for a 404
        if(response != null && response.status != null && response.status.equals("404"))
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);

        assert response != null; //this shouldn't be a problem as a 404 is returned if the employee can't be fetched by ID.
        return new ResponseEntity<Employee>(response.employee, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<Integer> getHighestSalaryOfEmployees() {
        logger.info("Entered Method: getHighestSalaryOfEmployees.");
        ResponseEntity<List<Employee>> response = fetchEmployees();
        if(response.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
            return new ResponseEntity<>(HttpStatus.TOO_MANY_REQUESTS);

        //there is an edge case here of throwing these errors when the DB is empty.
        if(response.getBody() == null)
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        List<Employee> sortedBySalary = response.getBody();
        sortedBySalary.sort(Comparator.comparing(Employee::getEmployee_salary).reversed());

        return new ResponseEntity<Integer>(sortedBySalary.get(0).getEmployee_salary(), HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<String>> getTopTenHighestEarningEmployeeNames() {
        logger.info("Entered Method: getTopTenHighestEarningEmployeeNames.");
        ResponseEntity<List<Employee>> response = fetchEmployees();
        if(response.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
            return new ResponseEntity<>(HttpStatus.TOO_MANY_REQUESTS);

        //there is an edge case here of throwing these errors when the DB is empty.
        if(response.getBody() == null)
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);

        List<Employee> sortedBySalary = fetchEmployees().getBody();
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
        boolean validRequest = true;

        //cast so we can check the values, return a 400 if invalid.
        EmployeeToBeCreated employeeToBeCreated = (EmployeeToBeCreated) employeeInput;
        if(employeeToBeCreated.getName() == null){
            logger.error("Name for employee to be created is null. Please enter a name.");
            validRequest = false;
        }
        if(employeeToBeCreated.getAge() == null | employeeToBeCreated.getAge() < 16 || employeeToBeCreated.getAge() > 75){
            logger.error("Please enter a valid name for the new employee you are trying to create. minimum 16, maximum 75.");
            validRequest = false;
        }
        if(employeeToBeCreated.getSalary() == null){
            logger.error("Please enter a salary for the new employee you are trying to create.");
            validRequest = false;
        }
        if(employeeToBeCreated.getTitle().isBlank()){
            logger.error("Please enter a title for the new employee you are trying to create.");
            validRequest = false;
        }
        if(!validRequest)
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);

        String employeeInputJson = "";
        try {
             employeeInputJson = mapper.writeValueAsString(employeeInput);
        }catch(JsonProcessingException e){
            logger.error("Could not JSONify employee given in createEmployee method.");
        }

        EmployeeById response = webClient
            .post()
            .uri("" )
            .header("Content-Type", "application/json")
            .bodyValue(BodyInserters.fromValue(employeeInputJson))
            .retrieve()
            .bodyToMono(EmployeeById.class).block();

        assert response != null;
        return new ResponseEntity<EmployeeById>(response, HttpStatus.valueOf(response.status));
    }

    @Override
    public ResponseEntity<String> deleteEmployeeById(String id) {
        //TODO: README SPECIFIES A DELETE BY NAME, BUT THE INTERFACE SPECIFIES DELETE BY ID
        //I WOULD STOP HERE AND ASK FOR CLARIFICATION TO ENSURE THE RIGHT METHOD IS IMPLEMENTED!!!
        // no use doing work that doesn't need to be done.
        //this situation is a bit different though, so i'll go ahead and implement it with the ID.

        DeleteEmployeeResponse response = null;
        try{
            response = webClient
                    .post()
                    .uri("/"+id)
                    .retrieve()
                    .bodyToMono(DeleteEmployeeResponse.class)
                    .retryWhen(Retry.backoff(3, Duration.ofSeconds(2))
                            .filter(throwable -> throwable instanceof WebClientResponseException &&
                                    ((WebClientResponseException) throwable).getStatusCode() == HttpStatus.TOO_MANY_REQUESTS)
                            .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> {
                                throw new RuntimeException("Server responded with too many requests and all retries failed.");
                            }))
                    .block();
        }catch(RuntimeException e){
            //This error catch may be a bit too generic as it will catch any error from the webclient.
            logger.error(e.getMessage());
            return new ResponseEntity<>(HttpStatus.TOO_MANY_REQUESTS);
        }

        if(response == null)
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);

        return new ResponseEntity<String>(String.valueOf(response.isData()), HttpStatus.OK);
    }
}