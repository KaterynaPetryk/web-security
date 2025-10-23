package edu.petryk.mongo.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.context.SpringBootTest;

import edu.petryk.mongo.model.BookModel;
import edu.petryk.mongo.repository.BookRepository;
import edu.petryk.mongo.request.CreateBookRequest;
import edu.petryk.mongo.request.UpdateBookRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.BDDMockito.*;

@SpringBootTest
public class BookServiceMockTest {

    @Mock
    private BookRepository mockRepository;

    private BookService underTest;

    @Captor
    private ArgumentCaptor<BookModel> argumentCaptor;

    private AutoCloseable autoCloseable;

    @BeforeEach
    void setUp() {
        autoCloseable = MockitoAnnotations.openMocks(this);
        underTest = new BookService(mockRepository);
        argumentCaptor = ArgumentCaptor.forClass(BookModel.class);
    }

    @AfterEach
    void tearsDown() throws Exception {
        autoCloseable.close();
    }

    @DisplayName("Create new Book. Happy Path")
    @Test
    void whenInsertNewBookAndTitleNotExistsThenOk() {
        CreateBookRequest request = new CreateBookRequest("The Hobbit", "A fantasy adventure", "Fantasy");

        given(mockRepository.existsByTitle(request.title())).willReturn(false);

        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> {
            BookModel savedBook = invocation.getArgument(0);
            if (savedBook.getId() == null) savedBook.setId("generated-id-123");
            if (savedBook.getCreateDate() == null) savedBook.setCreateDate(LocalDateTime.now());
            if (savedBook.getUpdateDate() == null) savedBook.setUpdateDate(new ArrayList<>());
            return savedBook;
        });

        BookModel result = underTest.create(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel itemToSave = argumentCaptor.getValue();

        assertThat(itemToSave.getTitle()).isEqualTo(request.title());
        assertThat(itemToSave.getDescription()).isEqualTo(request.description());
        assertThat(itemToSave.getGenre()).isEqualTo(request.genre());
        assertNotNull(itemToSave.getCreateDate());

        assertTrue(itemToSave.getCreateDate().isBefore(LocalDateTime.now().plusSeconds(1)));
        assertThat(itemToSave.getUpdateDate()).isEmpty();
        assertNotNull(result);
        assertThat(result.getId()).isEqualTo("generated-id-123");
        assertThat(result).isEqualTo(itemToSave);
        then(mockRepository).should(times(1)).existsByTitle(request.title());
        then(mockRepository).should(times(1)).save(any(BookModel.class));
    }

    @Test
    @DisplayName("Update existing book. Happy path")
    void updateBook_whenValid_thenUpdated() {
        String id = "book-id-456";
        LocalDateTime created = LocalDateTime.of(2023, 10, 20, 10, 30);
        List<LocalDateTime> updates = new ArrayList<>();
        updates.add(LocalDateTime.of(2024, 1, 15, 11, 0));
        BookModel existing = BookModel.builder()
                .id(id)
                .title("Old Title")
                .description("Old Desc")
                .genre("Old Genre")
                .createDate(created)
                .updateDate(updates)
                .build();

        UpdateBookRequest request = new UpdateBookRequest(
                id,
                "Updated Title",
                "Updated Desc",
                "Updated Genre"
        );

        given(mockRepository.findById(id)).willReturn(Optional.of(existing));
        given(mockRepository.existsByTitle(request.title())).willReturn(false);
        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> invocation.getArgument(0));

        BookModel result = underTest.update(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel saved = argumentCaptor.getValue();

        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getTitle()).isEqualTo("Updated Title");
        assertThat(saved.getDescription()).isEqualTo("Updated Desc");
        assertThat(saved.getGenre()).isEqualTo("Updated Genre");
        assertThat(saved.getCreateDate()).isEqualTo(created);
        assertThat(saved.getUpdateDate()).hasSize(2);
        assertTrue(saved.getUpdateDate().contains(updates.get(0)));
        assertTrue(saved.getUpdateDate().get(1).isAfter(updates.get(0)));
        assertTrue(saved.getUpdateDate().get(1).isBefore(LocalDateTime.now().plusSeconds(1)));
        assertThat(result).isEqualTo(saved);
        then(mockRepository).should(times(1)).findById(id);
        then(mockRepository).should(times(1)).existsByTitle(request.title());
        then(mockRepository).should(times(1)).save(saved);
    }

    @Test
    @DisplayName("Do not update if the new book title already exists")
    void updateBook_whenNewTitleExists_thenThrowException() {
        String id = "some-id";
        String existingTitle = "Existing Book Title";
        UpdateBookRequest request = new UpdateBookRequest(
                id, existingTitle, "desc", "genre"
        );

        BookModel existing = BookModel.builder().id(id).title("Original Title").build();
        given(mockRepository.findById(id)).willReturn(Optional.of(existing));
        given(mockRepository.existsByTitle(existingTitle)).willReturn(true);

        assertThrows(IllegalArgumentException.class, () -> underTest.update(request),
                "Expected IllegalArgumentException when new title exists");

        then(mockRepository).should(times(1)).findById(id);
        then(mockRepository).should(times(1)).existsByTitle(existingTitle);
        then(mockRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("Do not create book if title already exists")
    void whenCreateBookWithExistingTitle_thenThrowException() {
        CreateBookRequest request = new CreateBookRequest("Existing Book Title", "desc", "genre");
        given(mockRepository.existsByTitle("Existing Book Title")).willReturn(true);

        assertThrows(IllegalArgumentException.class, () -> underTest.create(request),
                "Expected IllegalArgumentException when creating with existing title");

        then(mockRepository).should(times(1)).existsByTitle(request.title());
        then(mockRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("Do not update if book not found by ID")
    void updateBook_whenNotFound_thenThrowException() {
        String nonExistentId = "nonexistent-book-id";
        UpdateBookRequest request = new UpdateBookRequest(
                nonExistentId, "New Title", "desc", "genre"
        );

        given(mockRepository.findById(nonExistentId)).willReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> underTest.update(request),
                "Expected IllegalArgumentException when book not found");

        then(mockRepository).should(times(1)).findById(nonExistentId);
        then(mockRepository).should(never()).save(any());
        then(mockRepository).should(never()).existsByTitle(anyString());
    }

    @Test
    @DisplayName("Update with same data should still update timestamp")
    void updateBook_whenSameData_thenUpdateTimestamp() {
        String id = "book-id-789";
        LocalDateTime created = LocalDateTime.of(2023, 1, 1, 10, 0);
        List<LocalDateTime> updates = new ArrayList<>();
        BookModel existing = BookModel.builder()
                .id(id)
                .title("Same Title")
                .description("Same Desc")
                .genre("Same Genre")
                .createDate(created)
                .updateDate(updates)
                .build();

        UpdateBookRequest request = new UpdateBookRequest(
                id, "Same Title", "Same Desc", "Same Genre"
        );

        given(mockRepository.findById(id)).willReturn(Optional.of(existing));
        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> invocation.getArgument(0));

        BookModel result = underTest.update(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel saved = argumentCaptor.getValue();

        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getTitle()).isEqualTo("Same Title");
        assertThat(saved.getDescription()).isEqualTo("Same Desc");
        assertThat(saved.getGenre()).isEqualTo("Same Genre");
        assertThat(saved.getCreateDate()).isEqualTo(created);
        assertThat(saved.getUpdateDate()).hasSize(1);
        assertTrue(saved.getUpdateDate().get(0).isBefore(LocalDateTime.now().plusSeconds(1)));

        assertThat(result).isEqualTo(saved);
        then(mockRepository).should(times(1)).findById(id);
        then(mockRepository).should(times(1)).save(saved);
        then(mockRepository).should(never()).existsByTitle(anyString());
    }

    @Test
    @DisplayName("Create book with null values in request")
    void createBook_whenNullValues_thenHandleAppropriately() {
        CreateBookRequest request = new CreateBookRequest(null, "A book with no title or genre", null);
        given(mockRepository.existsByTitle(request.title())).willReturn(false);

        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> {
            BookModel savedBook = invocation.getArgument(0);
            if (savedBook.getId() == null) savedBook.setId("generated-id-456");
            if (savedBook.getCreateDate() == null) savedBook.setCreateDate(LocalDateTime.now());
            if (savedBook.getUpdateDate() == null) savedBook.setUpdateDate(new ArrayList<>());
            return savedBook;
        });

        BookModel result = underTest.create(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel captured = argumentCaptor.getValue();

        assertThat(captured.getTitle()).isNull();
        assertThat(captured.getDescription()).isEqualTo("A book with no title or genre");
        assertThat(captured.getGenre()).isNull();
        assertNotNull(captured.getCreateDate());
        assertTrue(captured.getCreateDate().isBefore(LocalDateTime.now().plusSeconds(1)));
        assertThat(captured.getUpdateDate()).isEmpty();

        assertNotNull(result);
        assertThat(result.getId()).isEqualTo("generated-id-456");
        assertThat(result).isEqualTo(captured);

        then(mockRepository).should(times(1)).existsByTitle(request.title());
        then(mockRepository).should(times(1)).save(any(BookModel.class));
    }

    @Test
    @DisplayName("Update book with only description changed")
    void updateBook_whenOnlyDescriptionChanged_thenUpdate() {
        String id = "book-id-987";
        LocalDateTime created = LocalDateTime.of(2024, 2, 10, 14, 0);
        List<LocalDateTime> updates = new ArrayList<>();

        BookModel existing = BookModel.builder()
                .id(id)
                .title("Book Title")
                .description("old desc")
                .genre("Genre")
                .createDate(created)
                .updateDate(updates)
                .build();

        UpdateBookRequest request = new UpdateBookRequest(
                id, "Book Title", "new desc", "Genre"
        );

        given(mockRepository.findById(id)).willReturn(Optional.of(existing));
        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> invocation.getArgument(0));

        BookModel result = underTest.update(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel updated = argumentCaptor.getValue();

        assertThat(updated.getDescription()).isEqualTo("new desc");
        assertThat(updated.getTitle()).isEqualTo("Book Title");
        assertThat(updated.getGenre()).isEqualTo("Genre");
        assertThat(updated.getCreateDate()).isEqualTo(created);
        assertThat(updated.getUpdateDate()).hasSize(1);
        assertTrue(updated.getUpdateDate().get(0).isBefore(LocalDateTime.now().plusSeconds(1)));

        assertThat(result).isEqualTo(updated);
        then(mockRepository).should(times(1)).findById(id);
        then(mockRepository).should(times(1)).save(updated);
        then(mockRepository).should(never()).existsByTitle(anyString());
    }

    @Test
    @DisplayName("Update book setting description to null")
    void updateBook_whenNullDescription_thenUpdatedWithNull() {
        String id = "book-id-1011";
        LocalDateTime created = LocalDateTime.of(2023, 12, 1, 9, 0);
        List<LocalDateTime> updates = new ArrayList<>();

        BookModel existing = BookModel.builder()
                .id(id)
                .title("Book Title 2")
                .description("initial desc")
                .genre("Genre 2")
                .createDate(created)
                .updateDate(updates)
                .build();

        UpdateBookRequest request = new UpdateBookRequest(
                id, "Book Title 2", null, "Genre 2"
        );

        given(mockRepository.findById(id)).willReturn(Optional.of(existing));
        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> invocation.getArgument(0));

        BookModel result = underTest.update(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel updated = argumentCaptor.getValue();

        assertThat(updated.getDescription()).isNull();
        assertThat(updated.getTitle()).isEqualTo("Book Title 2");
        assertThat(updated.getGenre()).isEqualTo("Genre 2");
        assertThat(updated.getCreateDate()).isEqualTo(created);
        assertThat(updated.getUpdateDate()).hasSize(1);
        assertTrue(updated.getUpdateDate().get(0).isBefore(LocalDateTime.now().plusSeconds(1)));

        assertThat(result).isEqualTo(updated);
        then(mockRepository).should(times(1)).findById(id);
        then(mockRepository).should(times(1)).save(updated);
        then(mockRepository).should(never()).existsByTitle(anyString());
    }

    @Test
    @DisplayName("Create book with empty string values")
    void createBook_whenEmptyStrings_thenCreateWithEmptyStrings() {
        CreateBookRequest request = new CreateBookRequest("", "A book with empty title and genre", "");
        given(mockRepository.existsByTitle(request.title())).willReturn(false);

        given(mockRepository.save(any(BookModel.class))).willAnswer(invocation -> {
            BookModel savedBook = invocation.getArgument(0);
            if (savedBook.getId() == null) savedBook.setId("generated-id-789");
            if (savedBook.getCreateDate() == null) savedBook.setCreateDate(LocalDateTime.now());
            if (savedBook.getUpdateDate() == null) savedBook.setUpdateDate(new ArrayList<>());
            return savedBook;
        });

        BookModel result = underTest.create(request);

        then(mockRepository).should().save(argumentCaptor.capture());
        BookModel captured = argumentCaptor.getValue();

        assertThat(captured.getTitle()).isEqualTo("");
        assertThat(captured.getDescription()).isEqualTo("A book with empty title and genre");
        assertThat(captured.getGenre()).isEqualTo("");
        assertNotNull(captured.getCreateDate());
        assertTrue(captured.getCreateDate().isBefore(LocalDateTime.now().plusSeconds(1)));
        assertThat(captured.getUpdateDate()).isEmpty();

        assertNotNull(result);
        assertThat(result.getId()).isEqualTo("generated-id-789");
        assertThat(result).isEqualTo(captured);
        then(mockRepository).should(times(1)).existsByTitle(request.title());
        then(mockRepository).should(times(1)).save(any(BookModel.class));
    }
}
