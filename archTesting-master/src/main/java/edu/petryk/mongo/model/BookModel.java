package edu.petryk.mongo.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Data
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Document
public class BookModel {

    @Id
    private String id;
    private String title;
    private String description;
    private String genre;

    private LocalDateTime createDate;
    private List<LocalDateTime> updateDate;

    public BookModel(String title, String description, String genre) {
        this.title = title;
        this.description = description;
        this.genre = genre;
    }

    public BookModel(String id, String title, String description, String genre) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.genre = genre;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof BookModel book)) return false;
        return Objects.equals(id, book.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
