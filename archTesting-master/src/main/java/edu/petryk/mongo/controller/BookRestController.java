package edu.petryk.mongo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import edu.petryk.mongo.model.BookModel;
import edu.petryk.mongo.request.CreateBookRequest;
import edu.petryk.mongo.request.UpdateBookRequest;
import edu.petryk.mongo.service.BookService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
public class BookRestController {

    private final BookService bookService;

    @GetMapping
    public List<BookModel> getAllBooks() {
        return bookService.getAllBooks();
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookModel> getBookById(@PathVariable String id) {
        BookModel book = bookService.getBookById(Integer.parseInt(id));
        return book != null ? ResponseEntity.ok(book) : ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @PostMapping
    public BookModel addBook(@RequestBody BookModel book) {
        return bookService.addBook(book);
    }

    @PutMapping("/{id}")
    public BookModel updateBook(@PathVariable String id, @RequestBody BookModel book) {
        book.setId(id);
        return bookService.updateBook(book);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable String id) {
        bookService.deleteBook(Integer.parseInt(id));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/dto")
    public ResponseEntity<?> insert(@RequestBody CreateBookRequest request) {
        try {
            BookModel created = bookService.create(request);
            return ResponseEntity.ok(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/dto")
    public ResponseEntity<?> edit(@RequestBody UpdateBookRequest request) {
        try {
            BookModel updated = bookService.update(request);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            if (e.getMessage().equals("Book not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
            }
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
