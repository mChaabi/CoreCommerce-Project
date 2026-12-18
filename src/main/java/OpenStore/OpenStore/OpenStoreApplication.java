package OpenStore.OpenStore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class OpenStoreApplication {

	public static void main(String[] args) {
		SpringApplication.run(OpenStoreApplication.class, args);
	}

}
