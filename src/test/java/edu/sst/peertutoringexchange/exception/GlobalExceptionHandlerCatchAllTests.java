package edu.sst.peertutoringexchange.exception;

import edu.sst.peertutoringexchange.controller.TutorProfileController;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Simulates an unexpected exception to check catchAll's safe 500 response. */
@WebMvcTest(TutorProfileController.class)
class GlobalExceptionHandlerCatchAllTests {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TutorProfileService profileService;

    @Test
    void unexpectedExceptionBecomesSafe500() throws Exception {
        given(profileService.findById(1L)).willThrow(new IllegalStateException("database password is hunter2"));

        mvc.perform(get("/api/profiles/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles/1"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(content().string(not(containsString("hunter2"))));
    }
}
