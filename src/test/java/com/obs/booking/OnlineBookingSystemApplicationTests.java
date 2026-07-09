package com.obs.booking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:obs-test;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "logging.level.root=INFO",
        "debug=false"
})
class OnlineBookingSystemApplicationTests {
    @Test
    void contextLoads() {
    }
}
