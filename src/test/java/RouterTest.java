import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.implementations.SQLDatabaseInitialiser;
import database.interfaces.DatabaseInitialiser;
import login.AuthService;
import models.login.Permissions;
import models.login.User;
import models.network.HttpStatus;
import models.network.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import util.Util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouterTest {

    @BeforeEach
    void setUp() throws Exception {
        TestHelper.resetTestDatabase();
        Files.deleteIfExists(Path.of("data/forms/testForm.json"));
    }

    @Test
    @DisplayName("Ro1: checkConnection returns 200 and empty body (valid)")
    void checkConnection() throws Exception {
        Response response = TestHelper.sendRequest("GET /models/checkConnection HTTP/1.1", "");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(0, response.getBody().length);
    }

    //Invalid: login only accepts POST, so GET should be refused
    @Test
    @DisplayName("Ro2: GET /login returns 405 (invalid)")
    void incorrectMethodLogin() throws Exception {
        Response response = TestHelper.sendRequest("GET /models/login HTTP/1.1", "");

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatus());
    }

    //Erroneous: an unknown target gets a 404 and an error message
    @Test
    @DisplayName("Ro3: unknown target returns 404 with message")
    void unknownTarget() throws Exception {
        Response response = TestHelper.sendRequest("GET /doesntExist HTTP/1.1", "");

        String body = new String(response.getBody(), StandardCharsets.UTF_8);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatus());
        assertEquals("Target: /doesntExist not found", body);
    }

    //Forms
    @Test
    @DisplayName("Ro4: GET form returns 200 and form content (valid)")
    void getForm() throws Exception {
        TestHelper.createTestForm();

        Response response = TestHelper.sendRequest("GET /models/forms/testForm HTTP/1.1", "");

        String body = new String(response.getBody(), StandardCharsets.UTF_8);
        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("Test form", body);
    }

    @Test
    @DisplayName("Ro5: POST form creates form and returns 201 (valid)")
    void createForm() throws Exception {
        Response response = TestHelper.sendRequest(
                "POST /models/forms/testForm HTTP/1.1",
                "{\"Test field\":\"Test value\"}");

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertTrue(Files.readString(Path.of("data/forms/testForm.json")).contains("Test value"));
    }

    @Test
    @DisplayName("Ro6: PUT form updates form and returns 200 (valid)")
    void updateForm() throws Exception {
        TestHelper.sendRequest(
                "POST /models/forms/testForm HTTP/1.1",
                "{\"Test field\":\"Test value\"}");

        Response response = TestHelper.sendRequest(
                "PUT /models/forms/testForm HTTP/1.1",
                "{\"Test field\":\"Updated value\"}");

        String body = Files.readString(Path.of("data/forms/testForm.json"));
        assertEquals(HttpStatus.OK, response.getStatus());
        assertTrue(body.contains("Updated value"));
    }

    //Jobs
    @Test
    @DisplayName("Ro7: GET job returns 200 and job content (valid)")
    void getJob() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        AuthService authService = new AuthService();
        authService.registerUser(new User("technician", Util.hashPlainText("technician"), "Technician", "Technician", Permissions.TECHNICIAN));

        //Create a job to get
        TestHelper.sendRequest("POST /models/jobs HTTP/1.1", TestHelper.testJobContent);

        //Route the request
        Response response = TestHelper.sendRequest("GET /models/jobs/TestJob HTTP/1.1", "");

        JsonObject expectedJobElement = JsonParser.parseString(TestHelper.testJobContent).getAsJsonObject();
        //Need to convert manually to avoid any issues with the byte array
        String responseBody = new String(response.getBody(), StandardCharsets.UTF_8);
        JsonObject actualJobElement = JsonParser.parseString(responseBody).getAsJsonObject();

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(expectedJobElement, actualJobElement);
    }

    @Test
    @DisplayName("Ro8: POST job creates job and returns 201 (valid)")
    void createJob() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        AuthService authService = new AuthService();
        authService.registerUser(new User("technician", Util.hashPlainText("technician"), "Technician", "Technician", Permissions.TECHNICIAN));

        Response response = TestHelper.sendRequest(
                "POST /models/jobs HTTP/1.1",
                TestHelper.testJobContent);

        assertEquals(HttpStatus.CREATED, response.getStatus());
        assertEquals("TestJob", TestHelper.getValue(
                "SELECT title FROM jobs"));
    }

    @Test
    @DisplayName("Ro9: PUT job updates job and returns 200 (valid)")
    void updateJob() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        AuthService authService = new AuthService();
        authService.registerUser(new User("technician", Util.hashPlainText("technician"), "Technician", "Technician", Permissions.TECHNICIAN));

        TestHelper.sendRequest(
                "POST /models/jobs HTTP/1.1",
                TestHelper.testJobContent);

        String updatedJobContent = TestHelper.testJobContent
                .replace("Test description", "Updated Test description");

        Response response = TestHelper.sendRequest(
                "PUT /models/jobs HTTP/1.1",
                updatedJobContent);

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals("Updated Test description", TestHelper.getValue(
                "SELECT description FROM jobs"));
    }

    @Test
    @DisplayName("Ro10: GET all jobs returns 200 and all job content (valid)")
    void getAllJobs() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        AuthService authService = new AuthService();
        authService.registerUser(new User(
                "technician", Util.hashPlainText("technician"),
                "Technician", "Technician", Permissions.TECHNICIAN));

        TestHelper.sendRequest("POST /models/jobs HTTP/1.1", TestHelper.testJobContent);
        TestHelper.sendRequest(
                "POST /models/jobs HTTP/1.1",
                TestHelper.testJobContent.replace("\"TestJob\"", "\"SecondJob\""));

        Response response = TestHelper.sendRequest("GET /models/jobs HTTP/1.1", "");
        String[] jobs = new String(response.getBody(), StandardCharsets.UTF_8)
                .trim().split("\\R");

        assertEquals(HttpStatus.OK, response.getStatus());
        assertEquals(2, jobs.length);

        boolean foundTestJob = false;
        boolean foundSecondJob = false;
        for (String job : jobs) {
            String title = JsonParser.parseString(job).getAsJsonObject()
                    .get("title").getAsString();
            foundTestJob |= title.equals("TestJob");
            foundSecondJob |= title.equals("SecondJob");
        }

        assertTrue(foundTestJob);
        assertTrue(foundSecondJob);
    }
}
