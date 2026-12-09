package edu.jhcp.springboot.commerce.exception;

// Excepción de Java: no necesita @Component ni conoce códigos HTTP.
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message); // Guarda un mensaje de negocio controlado por nuestra aplicación.
    }
}
