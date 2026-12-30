package edu.sst.peertutoringexchange.dto;

import edu.sst.peertutoringexchange.validation.TrimmedLength;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Optional;

/**
 * Body of PATCH /api/listings/{id}.
 * <ul>
 *   <li>Field omitted: the getter returns {@code null} and the stored value is kept.</li>
 *   <li>Field sent as JSON {@code null}: the getter returns {@code Optional.empty()}, which fails
 *       validation (400), because every listing detail is required.</li>
 *   <li>Field sent with a value: validated with the same rules as create. {@code "tags": []} clears the tags.</li>
 * </ul>
 * An empty object {@code {}} is a valid no-op.
 */
public class TutoringOfferPatchRequest {

    private Optional<@NotBlank(message = "must not be null or blank") @TrimmedLength(min = 2, max = 100) String> title;

    private Optional<@NotBlank(message = "must not be null or blank") @TrimmedLength(min = 5, max = 1000) String> description;

    private Optional<@NotNull @Size(max = 10) List<@NotBlank @TrimmedLength(min = 1, max = 40) String>> tags;

    private Optional<@NotNull @Positive Long> ownerId;

    public Optional<String> getTitle() {
        return title;
    }

    public void setTitle(Optional<String> title) {
        this.title = title;
    }

    public Optional<String> getDescription() {
        return description;
    }

    public void setDescription(Optional<String> description) {
        this.description = description;
    }

    public Optional<List<String>> getTags() {
        return tags;
    }

    public void setTags(Optional<List<String>> tags) {
        this.tags = tags;
    }

    public Optional<Long> getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Optional<Long> ownerId) {
        this.ownerId = ownerId;
    }
}
