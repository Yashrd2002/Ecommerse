package com.example.authservice;

import org.apache.catalina.core.ApplicationContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AuthServiceApplicationTests {

	@Autowired
	private ApplicationContext context;

	@Test
    void contextLoads() {
        // This test will pass if the Spring context loads successfully
    }


}
