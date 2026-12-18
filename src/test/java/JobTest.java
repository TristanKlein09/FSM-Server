import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.implementations.SQLDatabaseInitialiser;
import database.interfaces.DatabaseInitialiser;
import jobs.implementation.JobService;
import jobs.interfaces.JobServiceInterface;
import login.AuthService;
import models.login.Permissions;
import models.login.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class JobTest {
    private final String url = "jdbc:sqlite:init_test.sqlite";

    @BeforeEach
    void setUp() throws Exception {
        TestHelper.resetDatabase(this.url);
        //Create two default users
        AuthService authService = new AuthService();
        authService.registerUser(new User("admin", Util.hashPlainText("admin"), "Admin", "Admin", Permissions.ADMIN));
        authService.registerUser(new User("technician", Util.hashPlainText("technician"), "Technician", "Technician", Permissions.TECHNICIAN));

        //Delete any forms that may be left over from the previous tests
        Files.deleteIfExists(Path.of("data/forms/TestForm.json"));
        Files.deleteIfExists(Path.of("data/forms/testForm.json"));
        Files.deleteIfExists(Path.of("data/forms/test_form.json"));

    }

    @Test
    @Order(1)
    @DisplayName("J1: Create a job from valid data (valid)")
    void createValidJob() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        JobServiceInterface jobService = new JobService();
        String jobContent = """
                {
                    "title": "Test Job",
                    "description": "Test description",
                    "address_line_1": "Test address line 1",
                    "address_line_2": "Test address line 2",
                    "city": "Test city",
                    "post_code": "Test post code",
                    "priority": "Test priority",
                    "status": "Test status",
                    "scheduled_start_time": "2026-12-05 09:00:00",
                    "scheduled_end_time": "2026-12-05 11:00:00",
                    "actual_start_time": "2026-12-05 09:00:00",
                    "actual_end_time": "2026-12-05 11:00:00",
                    "assigned_to": "technician",
                    "created_by": "admin",
                    "form_name": "TestForm"
                }""";

        jobService.createJob(jobContent);

        //Asserts for just the job db
        assertEquals("Test Job", TestHelper.getValueFromDb(this.url,"SELECT title FROM jobs"));
        assertEquals("Test description", TestHelper.getValueFromDb(this.url, "SELECT description FROM jobs"));
        assertEquals("Test priority", TestHelper.getValueFromDb(this.url, "SELECT priority FROM jobs"));
        assertEquals("Test status", TestHelper.getValueFromDb(this.url, "SELECT status FROM jobs"));
        assertEquals("2026-12-05 09:00:00", TestHelper.getValueFromDb(this.url, "SELECT scheduled_start_time FROM jobs"));
        assertEquals("2026-12-05 11:00:00", TestHelper.getValueFromDb(this.url, "SELECT scheduled_end_time FROM jobs"));
        assertEquals("2026-12-05 09:00:00", TestHelper.getValueFromDb(this.url, "SELECT actual_start_time FROM jobs"));
        assertEquals("2026-12-05 11:00:00", TestHelper.getValueFromDb(this.url, "SELECT actual_end_time FROM jobs"));
        assertEquals(
                TestHelper.getValueFromDb(this.url, "SELECT user_id FROM userLogins WHERE username = 'technician'"),
                TestHelper.getValueFromDb(this.url, "SELECT assigned_to FROM jobs"));
        assertEquals(
                TestHelper.getValueFromDb(this.url, "SELECT user_id FROM userLogins WHERE username = 'admin'"),
                TestHelper.getValueFromDb(this.url, "SELECT created_by FROM jobs"));
        assertEquals("TestForm", TestHelper.getValueFromDb(this.url, "SELECT form_name FROM jobs"));

        //Asserts for the address db
        assertEquals( "Test address line 1", TestHelper.getValueFromDb(this.url, "SELECT address_line_1 FROM addresses"));
        assertEquals( "Test address line 2", TestHelper.getValueFromDb(this.url, "SELECT address_line_2 FROM addresses"));
        assertEquals( "Test city", TestHelper.getValueFromDb(this.url, "SELECT city FROM addresses"));
        assertEquals( "Test post code", TestHelper.getValueFromDb(this.url, "SELECT post_code FROM addresses"));
    }

    @Test
    @Order(2)
    @DisplayName("J2: Update a job from valid data (valid)")
    void updateValidJob() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        //Creating the initial job first to be updated later
        JobServiceInterface jobService = new JobService();
        String jobContent = """
                {
                    "title": "Test Job",
                    "description": "Test description",
                    "address_line_1": "Test address line 1",
                    "address_line_2": "Test address line 2",
                    "city": "Test city",
                    "post_code": "Test post code",
                    "priority": "Test priority",
                    "status": "Test status",
                    "scheduled_start_time": "2026-12-05 09:00:00",
                    "scheduled_end_time": "2026-12-05 11:00:00",
                    "actual_start_time": "2026-12-05 09:00:00",
                    "actual_end_time": "2026-12-05 11:00:00",
                    "assigned_to": "technician",
                    "created_by": "admin",
                    "form_name": "TestForm"
                }""";

        jobService.createJob(jobContent);

        //New job content to update the existing job with
        String updatedJobContent = """
                {
                    "title": "Test Job",
                    "description": "Updated Test description",
                    "address_line_1": "Updated Test address line 1",
                    "address_line_2": "Updated Test address line 2",
                    "city": "Updated Test city",
                    "post_code": "Updated Test post code",
                    "priority": "Updated Test priority",
                    "status": "Updated Test status",
                    "scheduled_start_time": "2026-12-05 10:00:00",
                    "scheduled_end_time": "2026-12-05 12:00:00",
                    "actual_start_time": "2026-12-05 10:00:00",
                    "actual_end_time": "2026-12-05 12:00:00",
                    "assigned_to": "Updated technician",
                    "created_by": "Updated admin",
                    "form_name": "TestForm"
                }""";

        //New users to update the job with
        AuthService authService = new AuthService();
        authService.registerUser(new User("Updated admin", Util.hashPlainText("admin"), "Admin", "Admin", Permissions.ADMIN));
        authService.registerUser(new User("Updated technician", Util.hashPlainText("technician"), "Technician", "Technician", Permissions.TECHNICIAN));

        jobService.updateJob(updatedJobContent);

        //Asserts for just the job db
        assertEquals("Test Job", TestHelper.getValueFromDb(this.url,"SELECT title FROM jobs"));
        assertEquals("Updated Test description", TestHelper.getValueFromDb(this.url, "SELECT description FROM jobs"));
        assertEquals("Updated Test priority", TestHelper.getValueFromDb(this.url, "SELECT priority FROM jobs"));
        assertEquals("Updated Test status", TestHelper.getValueFromDb(this.url, "SELECT status FROM jobs"));
        assertEquals("2026-12-05 10:00:00", TestHelper.getValueFromDb(this.url, "SELECT scheduled_start_time FROM jobs"));
        assertEquals("2026-12-05 12:00:00", TestHelper.getValueFromDb(this.url, "SELECT scheduled_end_time FROM jobs"));
        assertEquals("2026-12-05 10:00:00", TestHelper.getValueFromDb(this.url, "SELECT actual_start_time FROM jobs"));
        assertEquals("2026-12-05 12:00:00", TestHelper.getValueFromDb(this.url, "SELECT actual_end_time FROM jobs"));
        assertEquals(
                TestHelper.getValueFromDb(this.url, "SELECT user_id FROM userLogins WHERE username = 'Updated technician'"),
                TestHelper.getValueFromDb(this.url, "SELECT assigned_to FROM jobs"));
        assertEquals(
                TestHelper.getValueFromDb(this.url, "SELECT user_id FROM userLogins WHERE username = 'Updated admin'"),
                TestHelper.getValueFromDb(this.url, "SELECT created_by FROM jobs"));
        assertEquals("TestForm", TestHelper.getValueFromDb(this.url, "SELECT form_name FROM jobs"));

        //Asserts for the address db
        assertEquals( "Updated Test address line 1", TestHelper.getValueFromDb(this.url, "SELECT address_line_1 FROM addresses"));
        assertEquals( "Updated Test address line 2", TestHelper.getValueFromDb(this.url, "SELECT address_line_2 FROM addresses"));
        assertEquals( "Updated Test city", TestHelper.getValueFromDb(this.url, "SELECT city FROM addresses"));
        assertEquals( "Updated Test post code", TestHelper.getValueFromDb(this.url, "SELECT post_code FROM addresses"));
    }

    @Test
    @Order(3)
    @DisplayName("J3: Get a job from valid data (valid)")
    void getValidJob() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        //Creating the initial job first to be updated later
        JobServiceInterface jobService = new JobService();
        String jobContent = """
                {
                    "title": "Test Job",
                    "description": "Test description",
                    "address_line_1": "Test address line 1",
                    "address_line_2": "Test address line 2",
                    "city": "Test city",
                    "post_code": "Test post code",
                    "priority": "Test priority",
                    "status": "Test status",
                    "scheduled_start_time": "2026-12-05 09:00:00",
                    "scheduled_end_time": "2026-12-05 11:00:00",
                    "actual_start_time": "2026-12-05 09:00:00",
                    "actual_end_time": "2026-12-05 11:00:00",
                    "assigned_to": "technician",
                    "created_by": "admin",
                    "form_name": "TestForm"
                }""";

        jobService.createJob(jobContent);

        //Get the job from the database`
        String jobResult = jobService.getJob("Test Job");

        //Convert both to json objects. The order of the elements and formatting may be slightly different, but the
        //content should still be the same
        JsonObject expectedJobElement = JsonParser.parseString(jobContent).getAsJsonObject();
        JsonObject actualJobElement = JsonParser.parseString(jobResult).getAsJsonObject();


        assertEquals(expectedJobElement, actualJobElement);
    }

    @Test
    @Order(4)
    @DisplayName("J4: Get all jobs (valid)")
    void getAllJobs() throws Exception {
        DatabaseInitialiser init = new SQLDatabaseInitialiser();
        init.initDatabase();

        JobServiceInterface jobService = new JobService();
        jobService.createJob(TestHelper.testJobContent);
        jobService.createJob(TestHelper.testJobContent.replace("\"TestJob\"", "\"SecondJob\""));

        String[] jobs = jobService.getAllJobs().trim().split("\\R");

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
