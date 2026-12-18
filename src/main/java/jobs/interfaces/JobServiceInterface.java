package jobs.interfaces;

import database.exceptions.DatabaseConnectionException;
import database.exceptions.ItemNotFoundException;

public interface JobServiceInterface {
    //Create a job
    //Adds a job to the database
    //Associates a certain form with it
    public void createJob(String content) throws database.exceptions.ItemNotFoundException;


    //Update a job - the full content will be passed through as a JSON string, so it is only overwriting the whole job
    public void updateJob(String content) throws database.exceptions.ItemNotFoundException;

    //Get job info
    public String getJob(String name) throws database.exceptions.ItemNotFoundException;

    public String getAllJobs() throws java.sql.SQLException, DatabaseConnectionException, ItemNotFoundException;

    //Create a form
    //Update a form
    //Link the form to the job
    //Get the form via Http request using target
}
