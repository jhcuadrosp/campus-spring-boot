package edu.jhcp.springboot.commerce.dto;

// expiresIn expresa segundos, no una fecha. La respuesta no contiene la clave de firma.
public record TokenResponse(String accessToken, String tokenType, long expiresIn) { }
