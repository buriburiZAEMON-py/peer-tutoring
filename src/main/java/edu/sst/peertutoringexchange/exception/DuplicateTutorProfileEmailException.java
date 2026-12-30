package edu.sst.peertutoringexchange.exception;

/** The contact email already belongs to another tutor profile (HTTP 409). */
public class DuplicateTutorProfileEmailException extends RuntimeException {

    public DuplicateTutorProfileEmailException(String email) {
        super("Contact email " + email + " is already used by another profile");
    }
}
