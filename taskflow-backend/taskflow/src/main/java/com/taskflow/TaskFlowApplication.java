package com.taskflow;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableJpaAuditing
@EnableAsync
@OpenAPIDefinition(
    info = @Info(
        title = "TaskFlow API",
        version = "1.0.0",
        description = "Task Tracking & Team Collaboration Platform REST API",
        contact = @Contact(name = "TaskFlow Team", email = "support@taskflow.com"),
        license = @License(name = "MIT", url = "https://opensource.org/licenses/MIT")
    )
)
public class TaskFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(TaskFlowApplication.class, args);
    }
}
