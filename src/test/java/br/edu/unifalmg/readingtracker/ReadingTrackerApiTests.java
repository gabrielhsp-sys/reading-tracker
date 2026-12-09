package br.edu.unifalmg.readingtracker;

import br.edu.unifalmg.readingtracker.seed.SeedService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end checks of the REST API against an in-memory database loaded with seed.json. */
@SpringBootTest
class ReadingTrackerApiTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SeedService seed;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        seed.reset(); // every test starts from the seed
    }

    private long firstId(String path) throws Exception {
        MvcResult result = mvc.perform(get(path)).andReturn();
        String body = result.getResponse().getContentAsString();
        int start = body.indexOf("\"id\":") + 5;
        int end = start;
        while (Character.isDigit(body.charAt(end))) {
            end++;
        }
        return Long.parseLong(body.substring(start, end));
    }

    private long idOf(MvcResult result) throws Exception {
        String location = result.getResponse().getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void seedIsLoaded() throws Exception {
        mvc.perform(get("/api/countries")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(27)));
        mvc.perform(get("/api/authors")).andExpect(jsonPath("$", hasSize(101)));
        mvc.perform(get("/api/themes")).andExpect(jsonPath("$", hasSize(135)));
        mvc.perform(get("/api/books")).andExpect(jsonPath("$", hasSize(143)));
        mvc.perform(get("/api/readings")).andExpect(jsonPath("$", hasSize(143)));
    }

    @Test
    void createsAuthorAndRejectsDuplicateNameIgnoringCase() throws Exception {
        mvc.perform(post("/api/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ursula K. Le Guin\",\"birthDate\":\"1929-10-21\",\"deathDate\":\"2018-01-22\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Ursula K. Le Guin"))
                .andExpect(jsonPath("$.birthDate").value("1929-10-21"));

        mvc.perform(post("/api/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  ursula k. le guin \"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors", hasSize(0)));
    }

    @Test
    void authorValidationReturnsFieldMessages() throws Exception {
        mvc.perform(post("/api/authors").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"countryId\":999999,\"birthDate\":\"1900-01-01\",\"deathDate\":\"1899-12-31\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'countryId')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'deathDate')]").exists());
    }

    @Test
    void linkedAuthorCannotBeDeleted() throws Exception {
        long authorId = idOf(mvc.perform(post("/api/authors").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test Author\"}")).andReturn());
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Test Book\",\"authorIds\":[" + authorId + "]}"))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/authors/" + authorId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Author is linked to 1 book: Test Book"));
    }

    @Test
    void readValidationAndStatusRules() throws Exception {
        long bookId = idOf(mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Rules\",\"publicationYear\":2000}")).andReturn());

        mvc.perform(post("/api/books/" + bookId + "/readings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Read\",\"grade\":7.3,\"priority\":\"High\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'yearRead')].message")
                        .value("Year read is required when status is Read"))
                .andExpect(jsonPath("$.errors[?(@.field == 'grade')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'priority')]").exists());

        mvc.perform(post("/api/books/" + bookId + "/readings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Read\",\"yearRead\":1999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("yearRead"));

        long readingId = idOf(mvc.perform(post("/api/books/" + bookId + "/readings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"Want to read\",\"priority\":\"High\",\"recommendedBy\":\"Teco\"}"))
                .andExpect(status().isCreated()).andReturn());

        mvc.perform(put("/api/readings/" + readingId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"Read\",\"yearRead\":2025,\"grade\":8.5,\"recommendedBy\":\"Teco\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Read"))
                .andExpect(jsonPath("$.grade").value(8.5))
                .andExpect(jsonPath("$.recommendedBy").value("Teco"));

        // The publication year can no longer move after a year read of this book.
        mvc.perform(put("/api/books/" + bookId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Rules\",\"publicationYear\":2026}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("publicationYear"));
    }

    @Test
    void bookYearZeroAndUnknownValuesAreRejected() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"X\",\"publicationYear\":0,\"form\":\"Romance\",\"authorIds\":[999999]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(3)));

        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Oedipus\",\"publicationYear\":-429,\"form\":\"Play\",\"mode\":\"Drama\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicationYear").value(-429));
    }

    @Test
    void deletingBookDeletesItsReadings() throws Exception {
        long bookId = idOf(mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Twice\"}")).andReturn());
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/books/" + bookId + "/readings").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"Paused\"}")).andExpect(status().isCreated());
        }
        mvc.perform(get("/api/books/" + bookId + "/readings")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/readings")).andExpect(jsonPath("$", hasSize(145)));

        mvc.perform(delete("/api/books/" + bookId)).andExpect(status().isNoContent());

        mvc.perform(get("/api/books/" + bookId)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(get("/api/readings")).andExpect(jsonPath("$", hasSize(143)));
    }

    @Test
    void themesAreUniqueIgnoringCase() throws Exception {
        mvc.perform(post("/api/themes").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Cyberpunk\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/themes").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"CYBERPUNK\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/themes").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void resetRestoresTheSeed() throws Exception {
        long firstBook = firstId("/api/books");
        mvc.perform(delete("/api/books/" + firstBook)).andExpect(status().isNoContent());
        mvc.perform(get("/api/books")).andExpect(jsonPath("$", hasSize(142)));

        mvc.perform(post("/api/reset")).andExpect(status().isNoContent());

        mvc.perform(get("/api/books")).andExpect(jsonPath("$", hasSize(143)));
        mvc.perform(get("/api/readings")).andExpect(jsonPath("$", hasSize(143)));
        mvc.perform(get("/api/books")).andExpect(jsonPath("$[0].title").value(containsString("Dom Quixote")));
    }
}
