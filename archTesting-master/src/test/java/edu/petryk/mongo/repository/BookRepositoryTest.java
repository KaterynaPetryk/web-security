package edu.petryk.mongo.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import edu.petryk.mongo.model.BookModel;
import edu.petryk.mongo.repository.BookRepository;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Optional;

@SpringBootTest
public class BookRepositoryTest {

    @Autowired
    private BookRepository underTest;

    private BookModel book1;
    private BookModel book2;
    private BookModel book3;

    @BeforeEach
    void setUp() {
        underTest.deleteAll();

        book1 = new BookModel("The Hobbit", "A fantasy adventure about Bilbo Baggins", "Fantasy");
        book2 = new BookModel("1984", "A dystopian novel about surveillance and control", "Science Fiction");
        book3 = new BookModel("To Kill a Mockingbird", "A story of justice and racism in the American South", "Classic");

        underTest.saveAll(List.of(book1, book2, book3));
    }

    @AfterEach
    void tearDown() {
        underTest.deleteAll();
    }

    @Test
    void shouldSaveBookAndGenerateId() {
        BookModel newBook = new BookModel("Brave New World", "A futuristic world driven by technology and control", "Science Fiction");
        BookModel savedBook = underTest.save(newBook);

        assertNotNull(savedBook.getId());
        assertEquals("Brave New World", savedBook.getTitle());
        assertEquals("A futuristic world driven by technology and control", savedBook.getDescription());
        assertEquals("Science Fiction", savedBook.getGenre());
    }

    @Test
    void shouldFindBookById() {
        BookModel bookToFind = new BookModel("Fahrenheit 451", "A story about censorship and rebellion", "Dystopian");
        BookModel savedBookToFind = underTest.save(bookToFind);

        Optional<BookModel> foundBookOptional = underTest.findById(savedBookToFind.getId());
        assertTrue(foundBookOptional.isPresent());
        BookModel foundBook = foundBookOptional.get();
        assertEquals("Fahrenheit 451", foundBook.getTitle());
        assertEquals("A story about censorship and rebellion", foundBook.getDescription());
        assertEquals("Dystopian", foundBook.getGenre());
        assertEquals(savedBookToFind.getId(), foundBook.getId());
    }

    @Test
    void shouldReturnEmptyWhenIdNotFound() {
        String nonExistentId = "non_existent_id_12345";
        Optional<BookModel> foundBook = underTest.findById(nonExistentId);
        assertFalse(foundBook.isPresent());
    }

    @Test
    void shouldFindAllBooks() {
        List<BookModel> books = underTest.findAll();
        assertNotNull(books);
        assertEquals(3, books.size());
        assertTrue(books.contains(book1));
        assertTrue(books.contains(book2));
        assertTrue(books.contains(book3));
    }

    @Test
    void shouldUpdateBook() {
        BookModel bookToUpdate = new BookModel("Animal Farm", "A satirical tale about power and corruption", "Political Fiction");
        BookModel savedBookToUpdate = underTest.save(bookToUpdate);

        savedBookToUpdate.setDescription("A powerful satire on the dangers of totalitarianism");
        savedBookToUpdate.setGenre("Classic");
        underTest.save(savedBookToUpdate);
        Optional<BookModel> updatedBookOptional = underTest.findById(savedBookToUpdate.getId());

        assertTrue(updatedBookOptional.isPresent());
        BookModel updatedBook = updatedBookOptional.get();
        assertEquals("Animal Farm", updatedBook.getTitle());
        assertEquals("A powerful satire on the dangers of totalitarianism", updatedBook.getDescription());
        assertEquals("Classic", updatedBook.getGenre());
        assertEquals(savedBookToUpdate.getId(), updatedBook.getId());
    }

    @Test
    void shouldDeleteBookById() {
        BookModel bookToDelete = new BookModel("Moby Dick", "The quest for a legendary white whale", "Adventure");
        BookModel savedBookToDelete = underTest.save(bookToDelete);
        String bookIdToDelete = savedBookToDelete.getId();
        assertNotNull(bookIdToDelete);
        underTest.deleteById(bookIdToDelete);
        Optional<BookModel> deletedBook = underTest.findById(bookIdToDelete);
        assertFalse(deletedBook.isPresent());
        assertEquals(3, underTest.count());
    }

    @Test
    void shouldDeleteAllBooks() {
        assertEquals(3, underTest.count());
        underTest.deleteAll();
        List<BookModel> books = underTest.findAll();
        assertTrue(books.isEmpty());
        assertEquals(0, underTest.count());
    }

    @Test
    void shouldSaveMultipleBooks() {
        underTest.deleteAll();
        BookModel bookA = new BookModel("The Catcher in the Rye", "A story of teenage angst and alienation", "Classic");
        BookModel bookB = new BookModel("The Great Gatsby", "A tragic story of wealth and love in the Jazz Age", "Classic");
        List<BookModel> savedBooks = underTest.saveAll(List.of(bookA, bookB));

        assertNotNull(savedBooks);
        assertEquals(2, savedBooks.size());
        savedBooks.forEach(book -> assertNotNull(book.getId()));
        assertEquals(2, underTest.count());
    }

    @Test
    void shouldCountBooks() {
        long count = underTest.count();
        assertEquals(3L, count);
    }

    @Test
    void shouldCheckIfBookExistsById() {
        BookModel bookToCheck = new BookModel("The Alchemist", "A shepherd's journey to fulfill his dream", "Philosophical Fiction");
        BookModel savedBookToCheck = underTest.save(bookToCheck);
        String bookIdToCheck = savedBookToCheck.getId();
        String nonExistentId = "another_non_existent_id_9876";
        boolean exists = underTest.existsById(bookIdToCheck);
        boolean notExists = underTest.existsById(nonExistentId);
        assertTrue(exists);
        assertFalse(notExists);
    }
}
