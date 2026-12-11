package server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.jdi.Method;
import database.exceptions.ItemNotFoundException;
import forms.implementation.FormService;
import forms.interfaces.FormServiceInterface;
import jobs.implementation.JobService;
import jobs.interfaces.JobServiceInterface;
import models.network.HttpRequest;
import models.network.HttpStatus;
import models.network.response.Response;
import server.exceptions.MethodNotAllowedException;
import server.exceptions.UnrecognisedTargetException;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

public class Router {
    private BufferedReader reader;

    public Router(BufferedReader reader) {
        this.reader = reader;
    }

    /**
     * Routes the request to the appropriate function based on the target of the request. It also checks if the method
     * is appropriate for the target, if not it returns a 405 Method Not Allowed response.
     * @param request
     * @return {@link Response} object containing the response to the request
     * @throws SQLException
     * @throws ExecutionException
     * @throws InterruptedException
     */
    public Response routeRequest(HttpRequest request) throws SQLException, ExecutionException, InterruptedException, IOException {
        HttpServer server = HttpServer.getInstance();
        String target = request.getTarget();
        Response response = null;

        try {
            //Route for forms and jobs. We put these first as they are more likely to be used than the other ones
            if (target.startsWith("/models/forms/")) {
                FormServiceInterface formService = new FormService();

                if (request.getMethod().equals("GET")) { //Get a form
                    String form = formService.requestForm(target.substring(target.lastIndexOf("/") + 1));

//                    response = new Response.Builder()
//                            .status(HttpStatus.OK).contentType("application/json")
//                            .body(form.getBytes(StandardCharsets.UTF_8)).build();
                    return new Response.Builder()
                            .status(HttpStatus.OK).contentType("application/json")
                            .body(form.getBytes(StandardCharsets.UTF_8)).build();

                } else if (request.getMethod().equals("POST")) { //Create a new form
                    formService.createForm(target.substring(target.lastIndexOf("/") + 1), request.getBody());

//                    response = new Response.Builder()
//                            .status(HttpStatus.CREATED).build();
                    return response = new Response.Builder()
                            .status(HttpStatus.CREATED).build();

                } else if (request.getMethod().equals("PUT")) { //Update a form
                    JsonObject body = JsonParser.parseString(request.getBody()).getAsJsonObject();
                    for (String key: body.keySet()) {
                        formService.updateForm(target.substring(target.lastIndexOf("/") + 1), key, body.get(key).getAsString());
                    }

//                    response = new Response.Builder()
//                            .status(HttpStatus.OK).build();
                    return response = new Response.Builder()
                            .status(HttpStatus.OK).build();
                } else {
                    throw new MethodNotAllowedException("Method" + request.getMethod() + " is not allowed for target " + target);
                }

            } else if (target.startsWith("/models/jobs")) { //Jobs
                JobServiceInterface jobService = new JobService();

                if (request.getMethod().equals("GET")) { //Get job
                    String job = jobService.getJob(target.substring(target.lastIndexOf("/") + 1));

//                    response = new Response.Builder()
//                            .status(HttpStatus.OK).contentType("application/json")
//                            .body(job.getBytes(StandardCharsets.UTF_8)).build();
                    return new Response.Builder()
                            .status(HttpStatus.OK).contentType("application/json")
                            .body(job.getBytes(StandardCharsets.UTF_8)).build();
                } else if (request.getMethod().equals("POST")) { //Create job
                    jobService.createJob(request.getBody());

//                    response = new Response.Builder()
//                            .status(HttpStatus.CREATED).build();
                    return new Response.Builder()
                            .status(HttpStatus.CREATED).build();
                } else if (request.getMethod().equals("PUT")) { //Update job
                    jobService.updateJob(request.getBody());
//                    response = new Response.Builder()
//                            .status(HttpStatus.OK).build();
                    return new Response.Builder()
                            .status(HttpStatus.OK).build();
                } else {
                    throw new MethodNotAllowedException("Method" + request.getMethod() + " is not allowed for target " + target);
                }
            }


            //Route based on a set of predefined targets
            switch (target) {
                case "/models/login":
                    if (request.getMethod().equals("POST")) { //Only allow POST requests to login
                        //response = server.userLogin(request);
                        return server.userLogin(request);
                    } else {
                        throw new MethodNotAllowedException("Method" + request.getMethod() + " is not allowed for target " + target);
                    }
                case "/models/registerUser":
                    if (request.getMethod().equals("POST")) { //Only allow POST requests to registerUser
                        //response = server.registerUser(request);
                        return server.registerUser(request);
                    } else {
                        throw new MethodNotAllowedException("Method" + request.getMethod() + " is not allowed for target " + target);
                    }
                case "/models/checkConnection":
                    if (request.getMethod().equals("GET")) { //Only allow GET requests to checkConnection
                        //response = server.checkConnectionResponse();
                        return server.checkConnectionResponse();
                    } else {
                        throw new MethodNotAllowedException("Method" + request.getMethod() + " is not allowed for target " + target);
                    }
                default:
                    System.out.println("Error in Router.routeRequest(): Unrecognised target");
                    System.out.println(target);
                    throw new UnrecognisedTargetException("Target: " + target + " is not recognised by the server");
            }

        } catch (MethodNotAllowedException e) { //Method used is either not allowed for the target or is unrecognised
            return new Response.Builder()
                    .status(HttpStatus.METHOD_NOT_ALLOWED)
                    .body(("Method: " + request.getMethod() + " not allowed with target: " + request.getTarget()).getBytes(StandardCharsets.UTF_8))
                    .build();
        } catch (ItemNotFoundException e) { //The item requested was not found in the database
            return new Response.Builder()
                    .status(HttpStatus.NOT_FOUND)
                    .body(("Item not found: " + e.getMessage()).getBytes(StandardCharsets.UTF_8)).build();
        } catch (UnrecognisedTargetException e) {
            return new Response.Builder()
                    .status(HttpStatus.NOT_FOUND)
                    .body(("Target: " + target + " not found").getBytes(StandardCharsets.UTF_8)).build();
        } catch (SQLException e) {
            return new Response.Builder()
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(e.getMessage().getBytes(StandardCharsets.UTF_8)).build();
        }
    }
}
