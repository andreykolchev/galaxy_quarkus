package com.starwars.galaxy.force;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RestHandlerTest {

    private RestHandler handler;
    private HttpExchange exchange;
    private ByteArrayOutputStream responseBody;

    @BeforeEach
    void setUp() {
        handler = new RestHandler() {}; // anonymous subclass since RestHandler is abstract in behavior
        exchange = mock(HttpExchange.class);
        responseBody = new ByteArrayOutputStream();
        when(exchange.getResponseBody()).thenReturn(responseBody);
    }

    @Test
    void testHandleUnknownMethod() throws IOException {
        when(exchange.getRequestMethod()).thenReturn("PATCH");

        handler.handle(exchange);

        verify(exchange).sendResponseHeaders(eq(405), anyLong());
        String response = responseBody.toString();
        assertTrue(response.contains("Method Not Allowed"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PUT", "DELETE"})
    void testHandleDefaultNotFound(String method) throws IOException {
        when(exchange.getRequestMethod()).thenReturn(method);

        handler.handle(exchange);

        verify(exchange).sendResponseHeaders(eq(404), anyLong());
        assertEquals("Not Found", responseBody.toString());
    }

    @Test
    void testReadRequestBody() throws IOException {
        String requestContent = "{\"name\":\"Luke\"}";
        when(exchange.getRequestBody()).thenReturn(new ByteArrayInputStream(requestContent.getBytes()));

        String body = handler.readRequestBody(exchange);

        assertEquals(requestContent, body);
    }

    @Test
    void testSendJsonResponse() throws IOException {
        Object data = new TestData("Yoda");
        when(exchange.getResponseHeaders()).thenReturn(new Headers());

        handler.sendJsonResponse(exchange, 200, data);

        String json = responseBody.toString();
        assertTrue(json.contains("Yoda"));
        assertEquals("application/json", exchange.getResponseHeaders().getFirst("Content-Type"));
    }

    @Test
    void testExtractId() {
        when(exchange.getRequestURI()).thenReturn(URI.create("/api/force/1234"));

        String id = handler.extractId(exchange);
        assertEquals("1234", id);
    }

    @Test
    void testGetIdThrowsExceptionWhenMissing() {
        when(exchange.getRequestURI()).thenReturn(URI.create("/api/force/"));

        assertThrows(IllegalArgumentException.class, () -> handler.getId(exchange));
    }

    @Test
    void testIllegalArgumentExceptionHandling() throws IOException {
        handler = new RestHandler() {
            @Override
            protected void handleGet(HttpExchange exchange) {
                throw new IllegalArgumentException("Invalid input");
            }
        };

        when(exchange.getRequestMethod()).thenReturn("GET");

        handler.handle(exchange);

        verify(exchange).sendResponseHeaders(eq(400), anyLong());
        assertEquals("Bad Request: Invalid input", responseBody.toString());
    }

    @Test
    void testNoSuchElementExceptionHandling() throws IOException {
        handler = new RestHandler() {
            @Override
            protected void handleGet(HttpExchange exchange) {
                throw new java.util.NoSuchElementException("Item not found");
            }
        };

        when(exchange.getRequestMethod()).thenReturn("GET");

        handler.handle(exchange);

        verify(exchange).sendResponseHeaders(eq(404), anyLong());
        assertEquals("NotFound: Item not found", responseBody.toString());
    }

    @Test
    void testIllegalStateExceptionHandling() throws IOException {
        handler = new RestHandler() {
            @Override
            protected void handleGet(HttpExchange exchange) {
                throw new IllegalStateException("Something went wrong");
            }
        };

        when(exchange.getRequestMethod()).thenReturn("GET");

        handler.handle(exchange);

        verify(exchange).sendResponseHeaders(eq(500), anyLong());
        assertEquals("Internal Server Error: Something went wrong", responseBody.toString());
    }

    @Test
    void testUnexpectedExceptionHandling() throws IOException {
        handler = new RestHandler() {
            @Override
            protected void handleGet(HttpExchange exchange) {
                throw new RuntimeException("Unexpected failure");
            }
        };

        when(exchange.getRequestMethod()).thenReturn("GET");

        handler.handle(exchange);

        verify(exchange).sendResponseHeaders(eq(500), anyLong());
        assertEquals("Unexpected Error: Unexpected failure", responseBody.toString());
    }

    // Helper class for JSON test
    static class TestData {
        public String name;
        TestData(String name) { this.name = name; }
    }
}
