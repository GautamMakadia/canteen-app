package com.botmg3002.canteen.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionConfigTest {

    private final GlobalExceptionConfig handler = new GlobalExceptionConfig();

    @Test
    void handlesNullReasonWithoutNpe() {
        ProblemDetail detail = handler.handleResponseStatus(new ResponseStatusException(HttpStatus.NOT_FOUND));
        assertEquals(404, detail.getStatus());
        assertNotNull(detail.getDetail());
    }

    @Test
    void handlesNullBadCredentialsMessageWithoutNpe() {
        ProblemDetail detail = handler.handleBadCredentials(new BadCredentialsException(null));
        assertEquals(401, detail.getStatus());
        assertEquals("Invalid credentials", detail.getDetail());
    }

    @Test
    void handlesNullIllegalArgumentMessageWithoutNpe() {
        ProblemDetail detail = handler.handleValidation(new IllegalArgumentException());
        assertEquals(400, detail.getStatus());
        assertEquals("Invalid request", detail.getDetail());
    }

    @Test
    void handlesOptimisticLockAsConflict() {
        ProblemDetail detail = handler.handleOptimisticLock(new OptimisticLockingFailureException("stale version"));
        assertEquals(409, detail.getStatus());
        assertEquals("Resource was modified by another request. Please retry.", detail.getDetail());
    }
}
