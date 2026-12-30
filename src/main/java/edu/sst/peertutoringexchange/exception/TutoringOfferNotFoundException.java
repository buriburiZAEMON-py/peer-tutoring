package edu.sst.peertutoringexchange.exception;

/** A requested tutoring offer does not exist (HTTP 404). */
public class TutoringOfferNotFoundException extends RuntimeException {

    public TutoringOfferNotFoundException(Long id) {
        super("Tutoring offer " + id + " not found");
    }
}
