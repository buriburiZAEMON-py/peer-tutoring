package edu.sst.peertutoringexchange;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Section 8 checks of Lab 03, run against the full application with an in-memory database. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api-tests")
@AutoConfigureMockMvc
class PeerTutoringExchangeApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutoringOfferRepository offerRepository;

    @Autowired
    private TutorProfileRepository profileRepository;

    @BeforeEach
    void emptyDatabase() {
        offerRepository.deleteAll();
        profileRepository.deleteAll();
    }

    // ---------- valid Lab 02 requests ----------

    @Test
    void sampleWalkThroughStillWorks() throws Exception {
        long ashaId = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");

        long listingId = id(send(post("/api/listings"), """
                {"title":"Java collections practice","description":"Beginner exercises on lists and maps",
                 "tags":["collections"],"ownerId":%d}""".formatted(ashaId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(ashaId)));

        mvc.perform(get("/api/profiles/search").param("tag", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Asha Rao"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/listings/search").param("tag", "collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(listingId));
        mvc.perform(get("/api/listings/by-owner/{id}", ashaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Java collections practice"));
        mvc.perform(get("/api/profiles/{id}", ashaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("java"));
        mvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Beginner exercises on lists and maps"));
    }

    @Test
    void putReplacesAndPatchChangesOnlySuppliedFields() throws Exception {
        long id = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");

        send(put("/api/profiles/{id}", id), """
                {"name":"Asha R","email":"asha.r@example.test","bio":"Java and OOP","tags":["java","oop"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("asha.r@example.test"))
                .andExpect(jsonPath("$.tags", hasSize(2)));

        send(patch("/api/profiles/{id}", id), "{\"bio\":\"  Teaches Java and OOP to beginners  \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Teaches Java and OOP to beginners"))
                .andExpect(jsonPath("$.name").value("Asha R"))
                .andExpect(jsonPath("$.email").value("asha.r@example.test"))
                .andExpect(jsonPath("$.tags", hasSize(2)));

        send(patch("/api/profiles/{id}", id), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Teaches Java and OOP to beginners"));

        send(patch("/api/profiles/{id}", id), "{\"tags\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(0)))
                .andExpect(jsonPath("$.name").value("Asha R"));

        long listingId = createListing("Java collections practice", id);
        send(patch("/api/listings/{id}", listingId), "{\"title\":\"Java collections drills\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java collections drills"))
                .andExpect(jsonPath("$.description").value("Beginner exercises on lists and maps"))
                .andExpect(jsonPath("$.ownerId").value(id));
    }

    // ---------- invalid POST, PUT and PATCH ----------

    @Test
    void invalidCreateIsRejectedWithFieldErrors() throws Exception {
        send(post("/api/profiles"), """
                {"name":" A ","email":"not-an-email","bio":"   ","tags":["ok","  "]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.name").value("must be between 2 and 100 characters after trimming"))
                .andExpect(jsonPath("$.errors.email").value("must be a well-formed email address"))
                .andExpect(jsonPath("$.errors.bio").value("must not be blank"))
                .andExpect(jsonPath("$.errors['tags[1]']").value("must not be blank"));

        send(post("/api/profiles"), "{\"name\":\"Asha Rao\",\"email\":\"asha@example.test\",\"bio\":\"Teaches Java\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").value("must not be null"));

        send(post("/api/profiles"), """
                {"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java",
                 "tags":["a","b","c","d","e","f","g","h","i","j","k"]}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").value("size must be between 0 and 10"));

        send(post("/api/profiles"), """
                {"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java","tags":["%s"]}"""
                .formatted("x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['tags[0]']").value("must be between 1 and 40 characters after trimming"));

        send(post("/api/listings"), "{\"title\":\"Java\",\"description\":\"Lists and maps\",\"tags\":[],\"ownerId\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must be greater than 0"));

        send(post("/api/listings"), "{\"title\":\"Java\",\"description\":\"Lists and maps\",\"tags\":[]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must not be null"));

        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void invalidReplaceAndPatchLeaveDataUnchanged() throws Exception {
        long id = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long listingId = createListing("Java collections practice", id);

        send(put("/api/profiles/{id}", id), "{\"name\":\"Asha Rao\",\"email\":\"asha@example.test\",\"bio\":\"Teach\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").value("must not be null"));

        send(put("/api/listings/{id}", listingId), "{\"title\":\"J\",\"description\":\"Shrt\",\"tags\":[]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.ownerId").value("must not be null"));

        send(patch("/api/profiles/{id}", id), "{\"name\":null,\"bio\":\"New valid bio\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("must not be null or blank"));

        send(patch("/api/profiles/{id}", id), "{\"tags\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").value("must not be null"));

        send(patch("/api/listings/{id}", listingId), "{\"ownerId\":null}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must not be null"));

        send(patch("/api/listings/{id}", listingId), "{\"description\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").value("must not be null or blank"));

        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.bio").value("Teaches Java to beginners"))
                .andExpect(jsonPath("$.tags[0]").value("java"));
        mvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(jsonPath("$.title").value("Java collections practice"))
                .andExpect(jsonPath("$.ownerId").value(id));
    }

    // ---------- invalid ID and paging ----------

    @Test
    void invalidIdsAndPagingAreRejected() throws Exception {
        mvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be greater than 0"));
        mvc.perform(get("/api/listings/-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be greater than 0"));
        mvc.perform(get("/api/listings/by-owner/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("must be greater than 0"));
        send(patch("/api/listings/0"), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be greater than 0"));
        mvc.perform(get("/api/profiles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be a valid Long"));

        mvc.perform(get("/api/profiles").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value("must be greater than or equal to 0"));
        mvc.perform(get("/api/listings").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").value("must be greater than or equal to 1"));
        mvc.perform(get("/api/listings/search").param("tag", "java").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").value("must be less than or equal to 100"));
        mvc.perform(get("/api/profiles/search").param("tag", "java").param("page", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value("must be a valid int"));
        mvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").value("must not be blank"));
        mvc.perform(get("/api/listings/search").param("tag", "x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").value("must be between 1 and 40 characters after trimming"));
    }

    // ---------- the five paginated routes ----------

    @Test
    void allFivePaginatedRoutesPageInIdOrder() throws Exception {
        long first = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long second = createProfile("Ravi Kumar", "ravi@example.test", "Java and maths tutor", "[\"JAVA\",\"math\"]");
        createProfile("Meera Iyer", "meera@example.test", "Teaches Python", "[\"python\"]");
        long l1 = createListing("Listing one", first);
        long l2 = createListing("Listing two", first);
        createListing("Listing three", first);
        createListing("Listing four", second);

        mvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(first))
                .andExpect(jsonPath("$.content[1].id").value(second))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));
        mvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        mvc.perform(get("/api/profiles/search").param("tag", " jAvA ").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(first))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalPages").value(1));

        mvc.perform(get("/api/listings/search").param("tag", "COLLECTIONS").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.last").value(true));

        mvc.perform(get("/api/listings/by-owner/{id}", first).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(l1))
                .andExpect(jsonPath("$.content[1].id").value(l2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void emptyAndOutOfRangeResults() throws Exception {
        long owner = createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");

        mvc.perform(get("/api/listings/search").param("tag", "python"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
        mvc.perform(get("/api/profiles/search").param("tag", "jav"))
                .andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/listings/by-owner/{id}", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalPages").value(0));

        mvc.perform(get("/api/profiles").param("page", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));
        mvc.perform(get("/api/profiles").param("page", "2147483647").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---------- missing resources ----------

    @Test
    void missingResourcesAre404() throws Exception {
        mvc.perform(get("/api/profiles/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Tutor profile 999 not found"))
                .andExpect(jsonPath("$.path").value("/api/profiles/999"))
                .andExpect(jsonPath("$.errors").isEmpty());
        mvc.perform(get("/api/listings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Tutoring offer 999 not found"));
        mvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Tutor profile 999 not found"));
        send(post("/api/listings"), "{\"title\":\"Orphan\",\"description\":\"Owner does not exist\",\"tags\":[],\"ownerId\":999}")
                .andExpect(status().isNotFound());
        send(patch("/api/profiles/999"), "{}").andExpect(status().isNotFound());
        send(put("/api/listings/999"), "{\"title\":\"Java\",\"description\":\"Lists and maps\",\"tags\":[],\"ownerId\":1}")
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/listings")).andExpect(jsonPath("$.totalElements").value(0));
    }

    // ---------- duplicate email ----------

    @Test
    void duplicateEmailIs409AndChangesNothing() throws Exception {
        createProfile("Asha Rao", "asha@example.test", "Teaches Java to beginners", "[\"java\"]");
        long ravi = createProfile("Ravi Kumar", "ravi@example.test", "Maths tutor", "[]");

        send(post("/api/profiles"), "{\"name\":\"Copy\",\"email\":\"ASHA@example.test\",\"bio\":\"Duplicate\",\"tags\":[]}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Contact email asha@example.test is already used by another profile"));
        send(put("/api/profiles/{id}", ravi), "{\"name\":\"Ravi K\",\"email\":\"asha@example.test\",\"bio\":\"Maths tutor\",\"tags\":[]}")
                .andExpect(status().isConflict());
        send(patch("/api/profiles/{id}", ravi), "{\"name\":\"Ravi K\",\"email\":\"Asha@Example.test\"}")
                .andExpect(status().isConflict());

        mvc.perform(get("/api/profiles/{id}", ravi))
                .andExpect(jsonPath("$.name").value("Ravi Kumar"))
                .andExpect(jsonPath("$.email").value("ravi@example.test"));
        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$.totalElements").value(2));

        send(patch("/api/profiles/{id}", ravi), "{\"email\":\"RAVI@example.test\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ravi@example.test"));
    }

    // ---------- malformed requests and framework errors ----------

    @Test
    void malformedRequestsAre400() throws Exception {
        send(post("/api/profiles"), "{\"name\":\"Broken\"")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"))
                .andExpect(jsonPath("$.errors").isEmpty());
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing"));
        send(post("/api/listings"), "{\"title\":\"Java\",\"description\":\"Lists and maps\",\"tags\":[],\"ownerId\":\"one\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").value("has an invalid type or value"));
        send(post("/api/listings"), "{\"title\":\"Java\",\"description\":\"Lists and maps\",\"tags\":[],\"ownerId\":1.5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());
        send(post("/api/profiles"), "{\"name\":123,\"email\":\"a@b.test\",\"bio\":\"Valid bio\",\"tags\":[]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("has an invalid type or value"));
        send(post("/api/profiles"), "{\"name\":\"Asha\",\"email\":\"a@b.test\",\"bio\":\"Valid bio\",\"tags\":\"java\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tags").exists());
        mvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").value("is required"));

        mvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/api/profiles").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
        mvc.perform(get("/api/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
        mvc.perform(get("/api/profiles")).andExpect(jsonPath("$.totalElements").value(0));
    }

    // ---------- helpers ----------

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createProfile(String name, String email, String bio, String tagsJson) throws Exception {
        return id(send(post("/api/profiles"), """
                {"name":"%s","email":"%s","bio":"%s","tags":%s}""".formatted(name, email, bio, tagsJson))
                .andExpect(status().isCreated()));
    }

    private long createListing(String title, long ownerId) throws Exception {
        return id(send(post("/api/listings"), """
                {"title":"%s","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":%d}"""
                .formatted(title, ownerId))
                .andExpect(status().isCreated()));
    }

    private long id(ResultActions result) throws Exception {
        JsonNode body = objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
        return body.get("id").asLong();
    }
}
