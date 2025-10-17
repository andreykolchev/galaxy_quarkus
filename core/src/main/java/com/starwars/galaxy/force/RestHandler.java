package com.starwars.galaxy.force;

import com.starwars.galaxy.utils.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;

/**
 * ********************************************************************************************
 * <p>
 * A long time ago in a codebase far, far away...
 * <p>
 * <p>
 * ★  ★  ★
 * <p>
 * S T A R   W A R S
 * <p>
 * Episode VI — RETURN OF THE REQUEST
 * <p>
 * <p>
 * The galaxy stands united under the RESTful Republic. Endpoints rise,
 * methods clash, and JSON flows freely across the stars.
 * <p>
 * Amidst the chaos, a lone handler stands guard — the REST HANDLER.
 * <p>
 * Born of annotations and powered by the Force of HTTP, it listens to every call,
 * routing requests through GET, POST, PUT, and DELETE with Jedi precision.
 * <p>
 * But beware: darkness lingers in malformed payloads and missing IDs.
 * <p>
 * Those who defy the protocol face the wrath of the 4xx and 5xx forces.
 * <p>
 * Only balance — and proper error handling — can restore peace.
 * <p>
 * <p>
 * ★  ★  ★
 * <p>
 * ********************************************************************************************
 *
 * <p><b>RestHandler — Episode VI: Return of the Request</b></p>
 *
 * <p>
 * The <b>RestHandler</b> is the base HTTP controller for the galaxy’s RESTful services.
 * It implements the {@link HttpHandler} interface and provides default handling
 * for common HTTP methods. Subclasses of this class form the Jedi Order of REST endpoints.
 * </p>
 *
 * <p>
 * By default, each HTTP method (GET, POST, PUT, DELETE) returns a 404 response.
 * Subclasses are encouraged to override these handlers to define their own logic.
 * </p>
 *
 * <p>
 * Error handling is centralized within {@link #handle(HttpExchange)}, ensuring that
 * even when exceptions occur, structured responses are sent back — keeping the
 * balance between light (200) and dark (500) status codes.
 * </p>
 *
 * <p><i>"Do. Or do not. There is no 405."</i> — Master REST Yoda</p>
 * <p>
 * ********************************************************************************************
 */
@Slf4j
public class RestHandler implements HttpHandler {

    /**
     * The chosen content type of the REST galaxy: JSON, pure and elegant.
     */
    private static final String CONTENT_TYPE_JSON = "application/json";

    /**
     * The Force awakens here — entry point for all incoming HTTP transmissions.
     *
     * <p>
     * This method identifies the HTTP method (GET, POST, PUT, DELETE) and
     * delegates it to the appropriate handler. If the method is unrecognized,
     * a 405 (Method Not Allowed) is returned.
     * </p>
     *
     * <p>
     * It also acts as a shield, catching exceptions and translating them into
     * appropriate HTTP responses — ensuring balance in the RESTful Force.
     * </p>
     *
     * @param exchange the HTTP exchange representing the request/response context.
     * @throws IOException if an I/O disturbance is felt in the network Force.
     */
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            switch (method) {
                case "GET":
                    handleGet(exchange);
                    break;
                case "POST":
                    handlePost(exchange);
                    break;
                case "PUT":
                    handlePut(exchange);
                    break;
                case "DELETE":
                    handleDelete(exchange);
                    break;
                default:
                    sendResponse(exchange, 405, "Method Not Allowed:");
            }
        } catch (IllegalArgumentException e) {
            log.warn(e.getMessage());
            sendResponse(exchange, 400, "Bad Request: " + e.getMessage());
        } catch (NoSuchElementException e) {
            sendResponse(exchange, 404, "NotFound: " + e.getMessage());
        } catch (IllegalStateException e) {
            sendResponse(exchange, 500, "Internal Server Error: " + e.getMessage());
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            sendResponse(exchange, 500, "Unexpected Error: " + e.getMessage());
        }
    }

    /**
     * Handles HTTP GET requests.
     *
     * <p>By default, responds with 404 — override in subclasses to define behavior.</p>
     */
    protected void handleGet(HttpExchange exchange) throws IOException {
        notFound(exchange);
    }

    /**
     * Handles HTTP POST requests.
     *
     * <p>By default, responds with 404 — override in subclasses to define behavior.</p>
     */
    protected void handlePost(HttpExchange exchange) throws IOException {
        notFound(exchange);
    }

    /**
     * Handles HTTP PUT requests.
     *
     * <p>By default, responds with 404 — override in subclasses to define behavior.</p>
     */
    protected void handlePut(HttpExchange exchange) throws IOException {
        notFound(exchange);
    }

    /**
     * Handles HTTP DELETE requests.
     *
     * <p>By default, responds with 404 — override in subclasses to define behavior.</p>
     */
    protected void handleDelete(HttpExchange exchange) throws IOException {
        notFound(exchange);
    }

    private void notFound(HttpExchange exchange) throws IOException {
        sendResponse(exchange, 404, "Not Found");
    }

    /**
     * Reads the incoming request body as a UTF-8 string.
     *
     * @param exchange the HTTP exchange containing the request.
     * @return the raw body text from the client’s transmission.
     * @throws IOException if an error occurs during input stream reading.
     */
    protected String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Sends a JSON response with the given object as the payload.
     *
     * @param exchange   the HTTP exchange.
     * @param statusCode the HTTP status code (200, 400, etc.).
     * @param data       the data object to serialize to JSON.
     * @throws IOException if an error occurs during transmission.
     */
    protected void sendJsonResponse(HttpExchange exchange, int statusCode, Object data) throws IOException {
        String response = JsonUtil.objectToJson(data);
        exchange.getResponseHeaders().set("Content-Type", CONTENT_TYPE_JSON);
        exchange.sendResponseHeaders(statusCode, response.getBytes().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response.getBytes());
        }
    }

    /**
     * Sends a plain text response.
     *
     * @param exchange   the HTTP exchange.
     * @param statusCode the HTTP status code.
     * @param message    the text message to send to the client.
     * @throws IOException if the network Force encounters disruption.
     */
    protected void sendResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
        exchange.sendResponseHeaders(statusCode, message.getBytes().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(message.getBytes());
        }
    }

    /**
     * Extracts an ID from the URI path, assuming the format: /api/resource/{id}.
     *
     * @param exchange the HTTP exchange.
     * @return the extracted ID, or null if the path does not contain one.
     */
    protected String extractId(HttpExchange exchange) {
        String path = exchange.getRequestURI().getPath();
        String[] parts = path.split("/");
        return (parts.length == 4) ? parts[3] : null;
    }

    /**
     * Retrieves the ID from the request path or throws an exception
     * if the ID is missing or empty — for the path must always be true.
     *
     * @param exchange the HTTP exchange.
     * @return the non-null, non-empty ID string.
     * @throws IllegalArgumentException if no ID is present in the URI.
     */
    protected String getId(HttpExchange exchange) {
        String id = extractId(exchange);
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("ID is required.");
        }
        return id;
    }
}
