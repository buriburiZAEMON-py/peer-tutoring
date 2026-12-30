package edu.sst.peertutoringexchange.dto;

import edu.sst.peertutoringexchange.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Optional;

/**
 * Body of PATCH /api/profiles/{id}.
 * <ul>
 *   <li>Field omitted: the getter returns {@code null} and the stored value is kept.</li>
 *   <li>Field sent as JSON {@code null}: the getter returns {@code Optional.empty()}, which fails
 *       validation (400), because every profile detail is required.</li>
 *   <li>Field sent with a value: validated with the same rules as create. {@code "tags": []} clears the tags.</li>
 * </ul>
 * An empty object {@code {}} is a valid no-op.
 */
public class TutorProfilePatchRequest {

    private Optional<@NotBlank(message = "must not be null or blank") @TrimmedLength(min = 2, max = 100) String> name;

    private Optional<@NotBlank(message = "must not be null or blank") @Email @Size(max = 254) String> email;

    private Optional<@NotBlank(message = "must not be null or blank") @TrimmedLength(min = 5, max = 1000) String> bio;

    private Optional<@NotNull @Size(max = 10) List<@NotBlank @TrimmedLength(min = 1, max = 40) String>> tags;

    public Optional<String> getName() {
        return name;
    }

    public void setName(Optional<String> name) {
        this.name = name;
    }

    public Optional<String> getEmail() {
        return email;
    }

    public void setEmail(Optional<String> email) {
        this.email = email;
    }

    public Optional<String> getBio() {
        return bio;
    }

    public void setBio(Optional<String> bio) {
        this.bio = bio;
    }

    public Optional<List<String>> getTags() {
        return tags;
    }

    public void setTags(Optional<List<String>> tags) {
        this.tags = tags;
    }
}
