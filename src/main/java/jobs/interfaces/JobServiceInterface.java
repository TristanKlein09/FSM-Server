package jobs.interfaces;

public interface JobServiceInterface {
    //Create a job
    //Adds a job to the database
    //Associates a certain form with it
    public void createJob(String content, String form);


    //Update a job - the full content will be passed through as a JSON string, so it is only overwriting the whole job
    public void updateJob(String content);

    //Get job info
    public void getJob(String name);


    //Create a form
    //Update a form
    //Link the form to the job
    //Get the form via Http request using target
}
