package edu.petryk.mongo.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import edu.petryk.mongo.model.BookModel;
import edu.petryk.mongo.repository.BookRepository;
import edu.petryk.mongo.request.CreateBookRequest;
import edu.petryk.mongo.request.UpdateBookRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;

    private List<BookModel> books = new ArrayList<>();

    @PostConstruct
    void init() {
        books.add(new BookModel("1", "The Hobbit", "A fantasy adventure about Bilbo Baggins", "Fantasy"));
        books.add(new BookModel("2", "1984", "A dystopian novel about a totalitarian regime", "Science Fiction"));
        books.add(new BookModel("3", "To Kill a Mockingbird", "A story about justice and morality in the American South", "Classic"));
        bookRepository.deleteAll();
        bookRepository.saveAll(books);
    }

    public List<BookModel> getAllBooks() {
        return bookRepository.findAll();
    }

    public BookModel getBookById(int id) {
        return bookRepository.findById(String.valueOf(id)).orElse(null);
    }

    public BookModel addBook(BookModel book) {
        return bookRepository.save(book);
    }

    public BookModel create(CreateBookRequest request) {
        if (bookRepository.existsByTitle(request.title())) {
            throw new IllegalArgumentException("Title already exists");
        }
        BookModel book = mapToEntity(request);
        book.setCreateDate(LocalDateTime.now());
        book.setUpdateDate(new ArrayList<>());
        return bookRepository.save(book);
    }

    public BookModel updateBook(BookModel book) {
        return bookRepository.save(book);
    }

    public BookModel update(UpdateBookRequest request) {
        BookModel bookToUpdate = bookRepository.findById(request.id()).orElseThrow(
                () -> new IllegalArgumentException("Book not found")
        );

        if (!request.title().equals(bookToUpdate.getTitle())
                && bookRepository.existsByTitle(request.title())) {
            throw new IllegalArgumentException("Book already exists");
        }

        List<LocalDateTime> updateDates = bookToUpdate.getUpdateDate();
        updateDates.add(LocalDateTime.now());

        BookModel itemToUpdate = BookModel.builder()
                .id(request.id())
                .title(request.title())
                .genre(request.genre())
                .description(request.description())
                .createDate(bookToUpdate.getCreateDate())
                .updateDate(updateDates)
                .build();

        return bookRepository.save(itemToUpdate);
    }

    public void deleteBook(int id) {
        bookRepository.deleteById(String.valueOf(id));
    }

    private BookModel mapToEntity(CreateBookRequest request) {
        return new BookModel(request.title(), request.description(), request.genre());
    }
}
