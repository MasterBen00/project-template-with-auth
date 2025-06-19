package com.beniamin.projecttemplatewithauth.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(value = HttpStatus.BAD_REQUEST) // Default status for this exception
public class ApiException extends RuntimeException {

    @Getter
    private HttpStatus status;
    private final String message;

    public ApiException(HttpStatus status, String message) {
        super(message); // Pass message to RuntimeException constructor
        this.status = status;
        this.message = message;
    }

    // Constructor to maintain compatibility if an older version expected three arguments.
    // Consider removing if not strictly needed or refactoring usages.
    public ApiException(String message, HttpStatus status, String message1) {
        super(message); // Or super(message1) depending on which message is primary
        this.status = status;
        this.message = message1; // Or this.message = message
    }

    @Override
    public String getMessage() {
        return message;
    }
}

