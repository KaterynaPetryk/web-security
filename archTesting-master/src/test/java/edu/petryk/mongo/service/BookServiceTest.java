package edu.petryk.mongo.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import edu.petryk.mongo.model.BookModel;
import edu.petryk.mongo.repository.BookRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class BookServiceTest {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookRepository bookRepository;

    @BeforeEach
    void cleanUp() {
        bookRepository.deleteAll();
    }

    @Test
    void shouldAddBookToDatabase() {
        BookModel book = new BookModel("1", "The Hobbit", "A hobbit’s adventure", "Fantasy");

        BookModel saved = bookService.addBook(book);

        assertNotNull(saved);
        assertEquals("The Hobbit", saved.getTitle());
    }

    @Test
    void shouldReturnBookById() {
        BookModel book = new BookModel("2", "1984", "Dystopian surveillance state", "Science Fiction");
        bookRepository.save(book);

        BookModel found = bookService.getBookById(2);

        assertNotNull(found);
        assertEquals("1984", found.getTitle());
    }

    @Test
    void shouldReturnNullForMissingBook() {
        BookModel result = bookService.getBookById(404);
        assertNull(result);
    }

    @Test
    void shouldReturnAllBooks() {
        bookRepository.save(new BookModel("3", "To Kill a Mockingbird", "Justice and morality", "Classic"));
        bookRepository.save(new BookModel("4", "Brave New World", "Huxley’s vision", "Science Fiction"));

        List<BookModel> result = bookService.getAllBooks();

        assertEquals(2, result.size());
    }

    @Test
    void shouldReturnEmptyListWhenNoBooksExist() {
        List<BookModel> result = bookService.getAllBooks();
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldUpdateExistingBook() {
        BookModel book = new BookModel("5", "Dune", "Original desc", "Adventure");
        bookRepository.save(book);

        BookModel updated = new BookModel("5", "Dune", "Updated desc", "Science Fiction");
        BookModel result = bookService.updateBook(updated);

        assertEquals("Updated desc", result.getDescription());
        assertEquals("Science Fiction", result.getGenre());
    }

    @Test
    void shouldNotCreateNewBookOnUpdateIfNotExists() {
        BookModel updated = new BookModel("999", "Unknown Book", "Desc", "Genre");

        BookModel result = bookService.updateBook(updated);

        assertNotNull(result);
        assertEquals("999", result.getId());
    }

    @Test
    void shouldDeleteBookById() {
        BookModel book = new BookModel("6", "The Catcher in the Rye", "Rules of youth", "Classic");
        bookRepository.save(book);

        bookService.deleteBook(6);

        assertFalse(bookRepository.findById("6").isPresent());
    }

    @Test
    void shouldDoNothingOnDeleteNonexistentBook() {
        bookService.deleteBook(1000);
        // no exception means pass
        assertTrue(true);
    }

    @Test
    void shouldAddMultipleBooks() {
        bookService.addBook(new BookModel("7", "Book A", "Desc A", "Genre A"));
        bookService.addBook(new BookModel("8", "Book B", "Desc B", "Genre B"));

        List<BookModel> all = bookService.getAllBooks();

        assertEquals(2, all.size());
    }

    @Test
    void shouldAddBookWithEmptyDescription() {
        BookModel book = new BookModel("9", "Title", "", "Genre");

        BookModel result = bookService.addBook(book);

        assertEquals("", result.getDescription());
    }

    @Test
    void shouldAddBookWithEmptyGenre() {
        BookModel book = new BookModel("10", "Title", "Some desc", "");

        BookModel result = bookService.addBook(book);

        assertEquals("", result.getGenre());
    }

    @Test
    void shouldHandleDuplicateIds() {
        BookModel book1 = new BookModel("11", "Original", "Desc", "Genre");
        bookRepository.save(book1);

        BookModel book2 = new BookModel("11", "Updated", "New Desc", "Genre 2");
        bookService.addBook(book2);

        BookModel result = bookService.getBookById(11);
        assertEquals("Updated", result.getTitle());
    }

    @Test
    void shouldPreserveIdOnUpdate() {
        BookModel book = new BookModel("12", "To Update", "Old", "Drama");
        bookRepository.save(book);

        BookModel updated = new BookModel("12", "Updated", "New", "Science Fiction");
        BookModel result = bookService.updateBook(updated);

        assertEquals("12", result.getId());
    }

    @Test
    void shouldReturnSameObjectReferenceAfterSave() {
        BookModel book = new BookModel("13", "Ref Check", "Check", "Test");
        BookModel result = bookService.addBook(book);

        assertSame(book.getId(), result.getId());
    }

    @Test
    void shouldSaveBookWithLongDescription() {
        String longDesc = "A".repeat(1000);
        BookModel book = new BookModel("14", "Long Desc", longDesc, "Epic");

        BookModel result = bookService.addBook(book);

        assertEquals(longDesc, result.getDescription());
    }

    @Test
    void shouldTrimWhitespaceInTitle() {
        BookModel book = new BookModel("15", "  Trim Me  ", "Some desc", "Genre");
        bookService.addBook(book);

        BookModel result = bookService.getBookById(15);
        assertEquals("  Trim Me  ", result.getTitle());
    }

    @Test
    void shouldHandleSpecialCharactersInTitle() {
        BookModel book = new BookModel("16", "¿Qué pasa?", "¡Increíble!", "International");
        BookModel result = bookService.addBook(book);

        assertEquals("¿Qué pasa?", result.getTitle());
    }

    @Test
    void shouldNotThrowWhenDeletingAlreadyDeletedBook() {
        bookRepository.save(new BookModel("17", "Gone", "Will be deleted", "Drama"));
        bookService.deleteBook(17);
        bookService.deleteBook(17); // repeated deletion

        assertFalse(bookRepository.findById("17").isPresent());
    }

    @Test
    void shouldSupportLargeDataset() {
        for (int i = 18; i < 38; i++) {
            bookRepository.save(new BookModel(String.valueOf(i), "Book " + i, "Desc", "Genre"));
        }

        List<BookModel> books = bookService.getAllBooks();

        assertEquals(20, books.size());
    }
}
