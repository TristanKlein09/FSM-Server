package jobs.implementation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.exceptions.DatabaseConnectionException;
import database.exceptions.ItemNotFoundException;
import database.implementations.SQLDatabaseConnectionProvider;
import database.interfaces.DatabaseConnectionProvider;
import forms.implementation.FormService;
import forms.interfaces.FormServiceInterface;
import jobs.interfaces.JobServiceInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class JobService implements JobServiceInterface {

    /**
     * Creates a job in the database. It takes the full content of the job in JSON format as a String and adds the
     * address and job into separate tables that are linked together.
     * @param jobContent Contents of the job in JSON format but as a String
     * @param formName Name of the form that is linked to the job.
     */
    @Override
    public void createJob(String jobContent) throws ItemNotFoundException {
        //Convert to JSON - will be easier to get values and store them in the database
        JsonObject jobJsonObject = JsonParser.parseString(jobContent).getAsJsonObject();
        //JsonObject formJsonObject = JsonParser.parseString(form).getAsJsonObject();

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
                throw new ItemNotFoundException("Assigned user not found");
            }
            int assignedId = rsAssignedId.getInt("user_id");


            //Get the user id of who it was created by
            String getCreatedId = "SELECT user_id FROM userLogins WHERE username = (?)";
            PreparedStatement prepStmtCreated = usersConnection.prepareStatement(getCreatedId);
            prepStmtCreated.setString(1, jobJsonObject.get("created_by").getAsString());
            ResultSet rsCreatedId = prepStmtCreated.executeQuery();
            if (!rsCreatedId.next()) {
                throw new ItemNotFoundException("Creating user not found");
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
    }

    /**
     * Updates a job in the database. It takes the full content of the job in JSON format as a String and overwrites the
     * existing job with the new content. NOT responsible for updating the form. The only thing that cannot change is the
     * title of the job.
     * @param jobContent Contents of the new job in JSON format but as a String.
     */
    @Override
    public void updateJob(String jobContent) throws ItemNotFoundException {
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
                throw new ItemNotFoundException("Assigned user not found");
            }
            int assignedId = rsAssignedId.getInt("user_id");


            //Get the user id of who it was created by
            String getCreatedId = "SELECT user_id FROM userLogins WHERE username = (?)";
            PreparedStatement prepStmtCreated = usersConnection.prepareStatement(getCreatedId);
            prepStmtCreated.setString(1, jobJsonObject.get("created_by").getAsString());
            ResultSet rsCreatedId = prepStmtCreated.executeQuery();
            if (!rsCreatedId.next()) {
                throw new ItemNotFoundException("Creating user not found");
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

    //Reverses takes the information from the database and returns it as a JSON string

    /**
     *
     * @param name
     * @throws ItemNotFoundException If the job with the given name is not found in the database, this exception is thrown.
     */
    @Override
    public String getJob(String name) throws ItemNotFoundException {
        JsonObject jsonJob = new JsonObject();

        //Establish a connection to the database
        try {
            DatabaseConnectionProvider connectionProvider = new SQLDatabaseConnectionProvider();
            Connection connection = connectionProvider.connectToDb(SQLDatabaseConnectionProvider.dbUrl);

            //Get the job information from the jobs table
            String getJob = "SELECT * FROM jobs WHERE title = ?";
            PreparedStatement prepStmtJob = connection.prepareStatement(getJob);
            prepStmtJob.setString(1, name);
            ResultSet rsJob = prepStmtJob.executeQuery();

            //The job was not found
            if (!rsJob.next()) {
                throw new ItemNotFoundException("Job with title '" + name + "' not found in the database.");
            }

            //Adding the properties to the JSON object from the jobs table
            jsonJob.addProperty("title", rsJob.getString("title"));
            jsonJob.addProperty("description", rsJob.getString("description"));
            jsonJob.addProperty("priority", rsJob.getString("priority"));
            jsonJob.addProperty("status", rsJob.getString("status"));
            jsonJob.addProperty("scheduled_start_time", rsJob.getString("scheduled_start_time"));
            jsonJob.addProperty("scheduled_end_time", rsJob.getString("scheduled_end_time"));
            jsonJob.addProperty("actual_start_time", rsJob.getString("actual_start_time"));
            jsonJob.addProperty("actual_end_time", rsJob.getString("actual_end_time"));
            jsonJob.addProperty("form_name", rsJob.getString("form_name"));

            //Get the usernames of the assigned_to and created_by users from the ids from the userLogins table
            String getAssignedTo = "SELECT username FROM userLogins WHERE user_id = ?";
            PreparedStatement prepStmtAssignedTo = connection.prepareStatement(getAssignedTo);
            prepStmtAssignedTo.setInt(1, rsJob.getInt("assigned_to"));
            ResultSet rsAssignedTo = prepStmtAssignedTo.executeQuery();
            if (!rsAssignedTo.next()) {
                throw new ItemNotFoundException("Assigned user with ID '" + rsJob.getInt("assigned_to") + "' not found in the database.");
            }
            jsonJob.addProperty("assigned_to", rsAssignedTo.getString("username"));

            String getCreatedBy = "SELECT username FROM userLogins WHERE user_id = ?";
            PreparedStatement prepStmtCreatedBy = connection.prepareStatement(getCreatedBy);
            prepStmtCreatedBy.setInt(1, rsJob.getInt("created_by"));
            ResultSet rsCreatedBy = prepStmtCreatedBy.executeQuery();
            if (!rsCreatedBy.next()) {
                throw new ItemNotFoundException("Created user with ID '" + rsJob.getInt("created_by") + "' not found in the database.");
            }
            jsonJob.addProperty("created_by", rsCreatedBy.getString("username"));

            //Get the address information linked to the job from the addresses table
            int addressId = rsJob.getInt("address");
            String getAddress = "SELECT * FROM addresses WHERE address_id = ?";
            PreparedStatement prepStmtAddress = connection.prepareStatement(getAddress);
            prepStmtAddress.setInt(1, addressId);
            ResultSet rsAddress = prepStmtAddress.executeQuery();

            //The address was not found - this is unlikely to happen if database operation are done correctly
            if (!rsAddress.next()) {
                throw new ItemNotFoundException("Address with ID '" + addressId + "' not found in the database.");
            }

            //Adding the properties to the JSON object from the addresses table
            jsonJob.addProperty("address_line_1", rsAddress.getString("address_line_1"));
            jsonJob.addProperty("address_line_2", rsAddress.getString("address_line_2"));
            jsonJob.addProperty("city", rsAddress.getString("city"));
            jsonJob.addProperty("post_code", rsAddress.getString("post_code"));

            prepStmtAddress.close();
            prepStmtJob.close();
            connection.close();

        } catch (SQLException e) {
            e.printStackTrace();
        }

        System.out.println("Get job: " + jsonJob.toString());

        return jsonJob.toString();
    }

    /**
     * This function returns all the jobs in the database as json, each separated by a new line
     * @return A String containing all the jobs
     * @throws DatabaseConnectionException Throws this when it has failed to establish a connection to the database
     * @throws SQLException Throws this when an issue has occurred with executing SQL queries
     * @throws ItemNotFoundException Throws this when there has been an issue locating an item in the database
     */
    @Override
    public String getAllJobs() throws DatabaseConnectionException, SQLException, ItemNotFoundException {
        String allJobs = "";
        Connection connection = null;
        try {
            DatabaseConnectionProvider connectionProvider = new SQLDatabaseConnectionProvider();
            connection = connectionProvider.connectToDb(SQLDatabaseConnectionProvider.dbUrl);
        } catch (SQLException e) {
            //TODO: Add the database connection exception
            throw new DatabaseConnectionException("Unable to connect to the database");
        }

        //Get the job information from the jobs table
        String getAllJobs = "SELECT title FROM jobs";
        PreparedStatement prepStmtJob = null;
        prepStmtJob = connection.prepareStatement(getAllJobs);
        ResultSet rsJob = prepStmtJob.executeQuery();

        while (rsJob.next()) { //Iterates until the end of the ResultSet is reached
            String job = getJob(rsJob.getString("title"));
            allJobs += (job + "\n"); //Concatenate the job with a new line at the end
        }

        return allJobs;
    }
}
