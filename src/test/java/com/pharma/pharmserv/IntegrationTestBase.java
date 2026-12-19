package com.pharma.pharmserv;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;

@SpringBootTest(properties = {
        "jwt.secret-key=dGVzdC1vbmx5LWtleS10ZXN0LW9ubHkta2V5LXRlc3Qtb25seS1rZXk=",
        "admin.bootstrap.enabled=false",
        "admin.bootstrap.password=unused-in-tests",
        "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0.30");

    static {
        MYSQL.start();
    }

    @Autowired
    protected MockMvc mvc;
}