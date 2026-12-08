package edu.jhcp.springboot.commerce.exception;

// Distingue un conflicto con el estado del producto de un recurso inexistente.
public class BusinessConflictException extends RuntimeException {
    public BusinessConflictException(String message) {
        super(message);
    }
}
