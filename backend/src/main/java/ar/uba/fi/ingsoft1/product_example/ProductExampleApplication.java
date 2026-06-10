package ar.uba.fi.ingsoft1.product_example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class ProductExampleApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProductExampleApplication.class, args);
	}

}
