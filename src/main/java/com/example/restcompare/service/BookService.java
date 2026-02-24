package com.example.restcompare.service;

import com.example.restcompare.dto.BookRequest;
import com.example.restcompare.dto.BookResponse;
import com.example.restcompare.dto.PageResult;
import com.example.restcompare.entity.Book;
import com.example.restcompare.exception.DuplicateResourceException;
import com.example.restcompare.exception.ResourceNotFoundException;
import com.example.restcompare.repository.BookRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookService {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public PageResult<BookResponse> list(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by("id").descending());
        Page<BookResponse> mapped = bookRepository.findAll(pageable).map(this::toResponse);
        return PageResult.fromPage(mapped, safePage, safeSize);
    }

    public BookResponse get(Long id) {
        return toResponse(findEntity(id));
    }

    public BookResponse create(BookRequest req) {
        bookRepository.findByIsbn(req.getIsbn()).ifPresent(existing -> {
            throw new DuplicateResourceException("Book ISBN already exists");
        });

        Book entity = new Book();
        apply(entity, req);
        return toResponse(bookRepository.save(entity));
    }

    public BookResponse update(Long id, BookRequest req) {
        Book entity = findEntity(id);
        bookRepository.findByIsbn(req.getIsbn()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Book ISBN already exists");
            }
        });
        apply(entity, req);
        return toResponse(bookRepository.save(entity));
    }

    public void delete(Long id) {
        Book entity = findEntity(id);
        bookRepository.delete(entity);
    }

    private Book findEntity(Long id) {
        return bookRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Book not found: " + id));
    }

    private void apply(Book entity, BookRequest req) {
        entity.setIsbn(req.getIsbn());
        entity.setTitle(req.getTitle());
        entity.setAuthor(req.getAuthor());
        entity.setPublishedYear(req.getPublishedYear());
        entity.setAvailableCopies(req.getAvailableCopies());
    }

    private BookResponse toResponse(Book entity) {
        BookResponse dto = new BookResponse();
        dto.setId(entity.getId());
        dto.setIsbn(entity.getIsbn());
        dto.setTitle(entity.getTitle());
        dto.setAuthor(entity.getAuthor());
        dto.setPublishedYear(entity.getPublishedYear());
        dto.setAvailableCopies(entity.getAvailableCopies());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
