package jobs.implementation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.implementations.SQLDatabaseConnectionProvider;
import forms.implementation.FormService;
import forms.interfaces.FormServiceInterface;
import jobs.interfaces.JobServiceInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JobService implements JobServiceInterface {

    //Create a job - SQL statement
    //Adds a job to the database
    //Associates a certain form with it
    //Job is in json for:
    //{
    //    title:
    //}
    @Override
    public void createJob(String jobContent, String form) {
        //Convert to JSON - will be easier to get values and store them in the database
        JsonObject jobJsonObject = JsonParser.parseString(jobContent).getAsJsonObject();
        JsonObject formJsonObject = JsonParser.parseString(form).getAsJsonObject();

        //SQL statements
        try {
            SQLDatabaseConnectionProvider connectionProvider = new SQLDatabaseConnectionProvider();
            Connection usersConnection = connectionProvider.connectToDb(SQLDatabaseConnectionProvider.dbUrl);
            //Insert Address SQL statement
            String insertAddress = "INSERT INTO addresses" +
                    "(address_line_1, address_line_2, city, post_code) " +
                    "VALUES (?, ?, ?, ?)";
            PreparedStatement prepStmtAddress = usersConnection.prepareStatement(insertAddress);
            prepStmtAddress.setString(1, jobJsonObject.get("address_line_1").getAsString());
            prepStmtAddress.setString(2, jobJsonObject.get("address_line_2").getAsString());
            prepStmtAddress.setString(3, jobJsonObject.get("city").getAsString());
            prepStmtAddress.setString(4, jobJsonObject.get("post_code").getAsString());
            prepStmtAddress.execute();

            //Get the address_id that has been generated
            String getAddressId = "SELECT address_id FROM addresses WHERE address_line_1 = (?)";
            PreparedStatement prepStmtGetAddressId = usersConnection.prepareStatement(getAddressId);
            prepStmtGetAddressId.setString(1, jobJsonObject.get("address_line_1").getAsString());
            ResultSet rsAddressId = prepStmtGetAddressId.executeQuery();
            //Get the id from the result set
            int addressId = rsAddressId.getInt("address_id");

            //After fix
            //Get the user id of who it was assigned to
            String getAssignedId = "SELECT user_id FROM userLogins WHERE username = (?)";
            PreparedStatement prepStmtAssigned = usersConnection.prepareStatement(getAssignedId);
            prepStmtAssigned.setString(1, jobJsonObject.get("assigned_to").getAsString());
            ResultSet rsAssignedId = prepStmtAssigned.executeQuery();
            //Debugging
            if (!rsAssignedId.next()) {
                throw new SQLException("Assigned user not found");
            }
            int assignedId = rsAssignedId.getInt("user_id");


            //Get the user id of who it was created by
            String getCreatedId = "SELECT user_id FROM userLogins WHERE username = (?)";
            PreparedStatement prepStmtCreated = usersConnection.prepareStatement(getCreatedId);
            prepStmtCreated.setString(1, jobJsonObject.get("created_by").getAsString());
            ResultSet rsCreatedId = prepStmtCreated.executeQuery();
            if (!rsCreatedId.next()) {
                throw new SQLException("Creating user not found");
            }
            int createdId = rsCreatedId.getInt("user_id");


            //Insert Job SQL statement
            String insertJob = "INSERT INTO jobs " +
                    "(title, description, address, priority, status, scheduled_start_time," +
                    "scheduled_end_time, actual_start_time, actual_end_time, assigned_to, created_by," +
                    "form_name) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            PreparedStatement prepStmtJob = usersConnection.prepareStatement(insertJob);
            prepStmtJob.setString(1, jobJsonObject.get("title").getAsString());
            prepStmtJob.setString(2, jobJsonObject.get("description").getAsString());
            prepStmtJob.setInt(3, addressId);
            prepStmtJob.setString(4, jobJsonObject.get("priority").getAsString());
            prepStmtJob.setString(5, jobJsonObject.get("status").getAsString());
            prepStmtJob.setString(6, jobJsonObject.get("scheduled_start_time").getAsString());
            prepStmtJob.setString(7, jobJsonObject.get("scheduled_end_time").getAsString());
            prepStmtJob.setString(8, jobJsonObject.get("actual_start_time").getAsString());
            prepStmtJob.setString(9, jobJsonObject.get("actual_end_time").getAsString());
            prepStmtJob.setInt(10, assignedId);
            prepStmtJob.setInt(11, createdId);
            prepStmtJob.setString(12, jobJsonObject.get("form_name").getAsString());
            prepStmtJob.executeUpdate();


            prepStmtCreated.close();
            prepStmtAssigned.close();
            prepStmtGetAddressId.close();
            prepStmtAddress.close();
        } catch (SQLException e) {
            //Error connecting
            e.printStackTrace();

            //TODO: Check for user not found error
        }

        try {
            //Create form
            FormServiceInterface formService = new FormService();
            formService.createForm(formJsonObject.get("form_name").getAsString(), form);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Updates a job in the database. It takes the full content of the job in JSON format as a String and overwrites the
     * existing job with the new content. NOT responsible for updating the form. The only thing that cannot change is the
     * title of the job.
     * @param jobContent Contents of the new job in JSON format but as a String.
     */
    @Override
    public void updateJob(String jobContent) {
        //Convert to JSON - will be easier to get values and store them in the database
        JsonObject jobJsonObject = JsonParser.parseString(jobContent).getAsJsonObject();

        //SQL statements
        try {
            SQLDatabaseConnectionProvider connectionProvider = new SQLDatabaseConnectionProvider();
            Connection usersConnection = connectionProvider.connectToDb(SQLDatabaseConnectionProvider.dbUrl);

            //Update Address SQL statement
            String updateAddress = "UPDATE addresses " +
                    "SET address_line_1 = ?, address_line_2 = ?, city = ?, post_code = ?" +
                    "WHERE address_id = (SELECT address FROM jobs WHERE title = ?)";
            PreparedStatement prepStmtAddress = usersConnection.prepareStatement(updateAddress);
            prepStmtAddress.setString(1, jobJsonObject.get("address_line_1").getAsString());
            prepStmtAddress.setString(2, jobJsonObject.get("address_line_2").getAsString());
            prepStmtAddress.setString(3, jobJsonObject.get("city").getAsString());
            prepStmtAddress.setString(4, jobJsonObject.get("post_code").getAsString());
            prepStmtAddress.setString(5, jobJsonObject.get("title").getAsString());
            prepStmtAddress.execute();

            //Get the address_id that has been generated
            String getAddressId = "SELECT address_id FROM addresses WHERE address_line_1 = (?)";
            PreparedStatement prepStmtGetAddressId = usersConnection.prepareStatement(getAddressId);
            prepStmtGetAddressId.setString(1, jobJsonObject.get("address_line_1").getAsString());
            ResultSet rsAddressId = prepStmtGetAddressId.executeQuery();
            //Get the id from the result set
            int addressId = rsAddressId.getInt("address_id");

            //Get the user id of who it was assigned to
            String getAssignedId = "SELECT user_id FROM userLogins WHERE username = (?)";
            PreparedStatement prepStmtAssigned = usersConnection.prepareStatement(getAssignedId);
            prepStmtAssigned.setString(1, jobJsonObject.get("assigned_to").getAsString());
            ResultSet rsAssignedId = prepStmtAssigned.executeQuery();
            //Debugging
            if (!rsAssignedId.next()) {
                throw new SQLException("Assigned user not found");
            }
            int assignedId = rsAssignedId.getInt("user_id");


            //Get the user id of who it was created by
            String getCreatedId = "SELECT user_id FROM userLogins WHERE username = (?)";
            PreparedStatement prepStmtCreated = usersConnection.prepareStatement(getCreatedId);
            prepStmtCreated.setString(1, jobJsonObject.get("created_by").getAsString());
            ResultSet rsCreatedId = prepStmtCreated.executeQuery();
            if (!rsCreatedId.next()) {
                throw new SQLException("Creating user not found");
            }
            int createdId = rsCreatedId.getInt("user_id");

            //Update Job SQL statement
            String updateJob = "UPDATE jobs " +
                    "SET description = ?, address = ?, priority = ?, status = ?, scheduled_start_time = ?," +
                    "scheduled_end_time = ?, actual_start_time = ?, actual_end_time = ?, assigned_to = ?," +
                    "created_by = ?, form_name = ? " +
                    "WHERE title = ?";

            PreparedStatement prepStmtJob = usersConnection.prepareStatement(updateJob);
            prepStmtJob.setString(1, jobJsonObject.get("description").getAsString());
            prepStmtJob.setInt(2, addressId);
            prepStmtJob.setString(3, jobJsonObject.get("priority").getAsString());
            prepStmtJob.setString(4, jobJsonObject.get("status").getAsString());
            prepStmtJob.setString(5, jobJsonObject.get("scheduled_start_time").getAsString());
            prepStmtJob.setString(6, jobJsonObject.get("scheduled_end_time").getAsString());
            prepStmtJob.setString(7, jobJsonObject.get("actual_start_time").getAsString());
            prepStmtJob.setString(8, jobJsonObject.get("actual_end_time").getAsString());
            prepStmtJob.setInt(9, assignedId);
            prepStmtJob.setInt(10, createdId);
            prepStmtJob.setString(11, jobJsonObject.get("form_name").getAsString());
            prepStmtJob.setString(12, jobJsonObject.get("title").getAsString());
            prepStmtJob.executeUpdate();

            prepStmtAddress.close();
            prepStmtAssigned.close();
            prepStmtCreated.close();
            prepStmtGetAddressId.close();
            prepStmtJob.close();
        } catch (SQLException e) {
            //Error connecting
            e.printStackTrace();

            //TODO: Check for user not found error
        }

    }

    @Override
    public void getJob(String name) {

    }
}
