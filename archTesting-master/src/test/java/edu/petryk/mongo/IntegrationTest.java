package edu.petryk.mongo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import edu.petryk.mongo.model.BookModel;
import edu.petryk.mongo.repository.BookRepository;
import edu.petryk.mongo.request.CreateBookRequest;
import edu.petryk.mongo.request.UpdateBookRequest;
import edu.petryk.mongo.utils.JsonConverter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@AutoConfigureMockMvc
public class IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository repository;

    private List<BookModel> initialBooks = new ArrayList<>();

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        initialBooks.clear();
        initialBooks.add(BookModel.builder().id("5").title("Initial Book 1").description("Desc 1").genre("Genre A").createDate(LocalDateTime.now()).updateDate(new ArrayList<>()).build());
        initialBooks.add(BookModel.builder().id("6").title("Initial Book 2").description("Desc 2").genre("Genre B").createDate(LocalDateTime.now()).updateDate(new ArrayList<>()).build());
        initialBooks.add(BookModel.builder().id("7").title("Initial Book 3").description("Desc 3").genre("Genre C").createDate(LocalDateTime.now()).updateDate(new ArrayList<>()).build());

        repository.saveAll(initialBooks);
    }

    @AfterEach
    void tearsDown(){
        repository.deleteAll();
    }

    @DisplayName("POST /api/v1/books/dto - Create new Book. Happy Path")
    @Test
    void itShouldCreateNewBook() throws Exception {
        CreateBookRequest request = new CreateBookRequest(
                "New Book Title", "New Book Description", "New Genre");

        ResultActions perform = mockMvc.perform(post("/api/v1/books/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(request)));

        perform.andExpect(status().isOk());
        assertThat(repository.existsByTitle(request.title())).isTrue();

        BookModel createdBook = repository.findByTitle(request.title()).orElse(null);

        assertNotNull(createdBook);
        assertNotNull(createdBook.getId());
        assertThat(createdBook.getId()).isNotEmpty();
        assertThat(createdBook.getId().length()).isEqualTo(24);
        assertThat(createdBook.getDescription()).isEqualTo(request.description());
        assertThat(createdBook.getTitle()).isEqualTo(request.title());
        assertThat(createdBook.getGenre()).isEqualTo(request.genre());
        assertThat(createdBook.getUpdateDate()).isEmpty();
        assertThat(createdBook.getCreateDate()).isNotNull();

        perform.andExpect(jsonPath("$.title").value(request.title()))
               .andExpect(jsonPath("$.description").value(request.description()))
               .andExpect(jsonPath("$.genre").value(request.genre()));
    }

    @DisplayName("POST /api/v1/books/dto - Should not create Book with existing Title")
    @Test
    void itShouldNotCreateBookWithExistingTitle() throws Exception {
        CreateBookRequest request = new CreateBookRequest("Initial Book 1", "Some Description", "Some Genre");

        ResultActions perform = mockMvc.perform(post("/api/v1/books/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(request)));

        perform.andExpect(status().isBadRequest());
        assertThat(repository.findAll().size()).isEqualTo(initialBooks.size());
    }

    @DisplayName("PUT /api/v1/books/dto - Update existing Book. Happy path")
    @Test
    void itShouldUpdateBookSuccessfully() throws Exception {
        BookModel existingBook = initialBooks.get(0);

        UpdateBookRequest updateRequest = new UpdateBookRequest(
                existingBook.getId(),
                "Updated Book Title",
                "Updated Description",
                "Updated Genre"
        );

        ResultActions perform = mockMvc.perform(put("/api/v1/books/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(updateRequest)));

        perform.andExpect(status().isOk());

        BookModel updatedBook = repository.findById(existingBook.getId()).orElseThrow();

        assertThat(updatedBook.getTitle()).isEqualTo("Updated Book Title");
        assertThat(updatedBook.getDescription()).isEqualTo("Updated Description");
        assertThat(updatedBook.getGenre()).isEqualTo("Updated Genre");
        assertThat(updatedBook.getUpdateDate()).hasSize(1);
        perform.andExpect(jsonPath("$.title").value("Updated Book Title"));
    }

    @DisplayName("PUT /api/v1/books/dto - Should fail to update Nonexistent Book")
    @Test
    void itShouldFailToUpdateNonexistentBook() throws Exception {
        String nonExistentId = "000000000000000000000000";
        UpdateBookRequest request = new UpdateBookRequest(
                nonExistentId, "Ghost Book", "Ghost Desc", "Ghost Genre");

        ResultActions perform = mockMvc.perform(put("/api/v1/books/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(request)));

        perform.andExpect(status().isNotFound());
    }

    @DisplayName("PUT /api/v1/books/dto - Should not update Book with Duplicate Title")
    @Test
    void itShouldNotUpdateBookWithDuplicateTitle() throws Exception {
        // given
        BookModel bookToUpdate = initialBooks.get(0);
        BookModel otherBook = initialBooks.get(1);
        UpdateBookRequest request = new UpdateBookRequest(
                bookToUpdate.getId(),
                otherBook.getTitle(),
                "Updated description",
                "Updated genre"
        );

        ResultActions perform = mockMvc.perform(put("/api/v1/books/dto")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(request)));

        perform.andExpect(status().isBadRequest());
        Optional<BookModel> bookAfterUpdate = repository.findById(bookToUpdate.getId());
        assertThat(bookAfterUpdate).isPresent();
        assertThat(bookAfterUpdate.get().getTitle()).isEqualTo(bookToUpdate.getTitle());
    }

    @DisplayName("GET /api/v1/books/{id} - Return Book by ID")
    @Test
    void itShouldReturnBookById() throws Exception {
        BookModel existingBook = initialBooks.get(1);

        ResultActions perform = mockMvc.perform(get("/api/v1/books/{id}", existingBook.getId())
                .contentType(MediaType.APPLICATION_JSON));

        perform.andExpect(status().isOk());
        perform.andExpect(jsonPath("$.id").value(existingBook.getId()));
        perform.andExpect(jsonPath("$.title").value(existingBook.getTitle()));
        perform.andExpect(jsonPath("$.description").value(existingBook.getDescription()));
        perform.andExpect(jsonPath("$.genre").value(existingBook.getGenre()));
        assertNotNull(perform.andReturn().getResponse().getContentAsString());
        assertThat(perform.andReturn().getResponse().getContentAsString()).contains("\"createDate\"");
    }

    @DisplayName("GET /api/v1/books/{id} - Return Not Found when getting Nonexistent Book")
    @Test
    void itShouldReturnNotFoundWhenGettingNonexistentBook() throws Exception {
        String nonExistentId = "000000000000000000000000";

        ResultActions perform = mockMvc.perform(get("/api/v1/books/{id}", nonExistentId)
                .contentType(MediaType.APPLICATION_JSON));

        perform.andExpect(status().isNotFound());
    }

    @DisplayName("DELETE /api/v1/books/{id} - Delete Book Successfully")
    @Test
    void itShouldDeleteBookSuccessfully() throws Exception {
        BookModel toDelete = initialBooks.get(2);

        ResultActions perform = mockMvc.perform(delete("/api/v1/books/{id}", toDelete.getId()));
        perform.andExpect(status().isNoContent());
        assertThat(repository.findById(toDelete.getId())).isEmpty();
        assertThat(repository.findAll().size()).isEqualTo(initialBooks.size() - 1);
    }

    @DisplayName("GET /api/v1/books/ - Return All Books")
    @Test
    void itShouldReturnAllBooks() throws Exception {
        ResultActions perform = mockMvc.perform(get("/api/v1/books/")
                .contentType(MediaType.APPLICATION_JSON));

        perform.andExpect(status().isOk());
        perform.andExpect(jsonPath("$.length()").value(initialBooks.size()));
        perform.andExpect(jsonPath("$[0].id").value(initialBooks.get(0).getId()));
        perform.andExpect(jsonPath("$[1].title").value(initialBooks.get(1).getTitle()));
    }

    @DisplayName("POST /api/v1/books/ - Add Book with BookModel body")
    @Test
    void itShouldAddBookWithBookModelBody() throws Exception {
        BookModel newBook = BookModel.builder()
                .title("Book From Model Post")
                .description("Description from model")
                .genre("Model Genre")
                .build();

        ResultActions perform = mockMvc.perform(post("/api/v1/books/")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(newBook)));

        perform.andExpect(status().isOk());
        perform.andExpect(jsonPath("$.title").value("Book From Model Post"));
        perform.andExpect(jsonPath("$.id").isNotEmpty());
        assertThat(repository.existsByTitle("Book From Model Post")).isTrue();
        assertThat(repository.findAll().size()).isEqualTo(initialBooks.size() + 1);
    }

    @DisplayName("PUT /api/v1/books/{id} - Update Book with BookModel body")
    @Test
    void itShouldUpdateBookWithBookModelBody() throws Exception {
        BookModel existingBook = initialBooks.get(0);
        BookModel updatedBookData = BookModel.builder()
                .id(existingBook.getId())
                .title("Updated Title Via Model Put")
                .description("Updated Desc Via Model Put")
                .genre("Updated Genre Via Model Put")
                .createDate(existingBook.getCreateDate())
                .updateDate(new ArrayList<>(existingBook.getUpdateDate()))
                .build();

        ResultActions perform = mockMvc.perform(put("/api/v1/books/{id}", existingBook.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonConverter.toJson(updatedBookData)));

        perform.andExpect(status().isOk());
        BookModel bookAfterUpdate = repository.findById(existingBook.getId()).orElseThrow();
        assertThat(bookAfterUpdate.getTitle()).isEqualTo("Updated Title Via Model Put");
        assertThat(bookAfterUpdate.getDescription()).isEqualTo("Updated Desc Via Model Put");
        assertThat(bookAfterUpdate.getGenre()).isEqualTo("Updated Genre Via Model Put");
        perform.andExpect(jsonPath("$.title").value("Updated Title Via Model Put"));
    }
}
