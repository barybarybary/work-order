package com.itheima.workorder1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class WorkOrder1Application {

    public static void main(String[] args) {
        SpringApplication.run(WorkOrder1Application.class, args);
    }

}
