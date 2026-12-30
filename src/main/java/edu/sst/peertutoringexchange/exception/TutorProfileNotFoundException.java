package edu.sst.peertutoringexchange.exception;

/** A requested tutor profile, or the owner ID of a listing, does not exist (HTTP 404). */
public class TutorProfileNotFoundException extends RuntimeException {

    public TutorProfileNotFoundException(Long id) {
        super("Tutor profile " + id + " not found");
    }
}
