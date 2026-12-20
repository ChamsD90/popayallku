package org.popayall;

<<<<<<< HEAD
import static org.hamcrest.CoreMatchers.containsString;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import static io.restassured.RestAssured.given;
=======
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
>>>>>>> c3e5ab5e239a77523e6677fa248236b8fea4ec66

@QuarkusTest
class PoPayAllResouceTest {
    @Test
    void testHelloEndpoint() {
        given()
          .when().get("/hello")
          .then()
             .statusCode(200)
<<<<<<< HEAD
             .body(containsString("<title>Login</title>"));
=======
             .body(is("Hello from Quarkus REST"));
>>>>>>> c3e5ab5e239a77523e6677fa248236b8fea4ec66
    }

}