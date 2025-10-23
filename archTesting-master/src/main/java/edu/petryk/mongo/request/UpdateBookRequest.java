package edu.petryk.mongo.request;

public record UpdateBookRequest(String id, String title, String description, String genre) {
}
