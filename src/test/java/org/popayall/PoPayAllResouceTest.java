package org.popayall;

import static org.hamcrest.CoreMatchers.containsString;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import static io.restassured.RestAssured.given;

@QuarkusTest
class PoPayAllResouceTest {

    @Test
    void testLoginPage() {
        given()
          .when().get("/auth")
          .then()
             .statusCode(200)
             .body(containsString("<title>Login</title>"));
    }
}