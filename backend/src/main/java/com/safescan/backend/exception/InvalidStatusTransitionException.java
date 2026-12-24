package com.safescan.backend.exception;

import com.safescan.backend.entity.InspectionStatus;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(InspectionStatus from, InspectionStatus to) {
        super("Cannot change inspection status from " + from + " to " + to + ".");
    }
}
