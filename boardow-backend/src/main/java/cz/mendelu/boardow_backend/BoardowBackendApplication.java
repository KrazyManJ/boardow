package cz.mendelu.boardow_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BoardowBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BoardowBackendApplication.class, args);
	}

}
