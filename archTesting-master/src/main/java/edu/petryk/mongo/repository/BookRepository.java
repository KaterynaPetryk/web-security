package edu.petryk.mongo.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import edu.petryk.mongo.model.BookModel;

import java.util.Optional;


@Repository
public interface BookRepository extends MongoRepository<BookModel, String> {

    boolean existsByTitle(String title);
    Optional<BookModel> findByTitle(String title);
}
