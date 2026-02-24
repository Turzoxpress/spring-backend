package com.example.restcompare.service;

import com.example.restcompare.dto.LoanRequest;
import com.example.restcompare.dto.LoanResponse;
import com.example.restcompare.dto.PageResult;
import com.example.restcompare.entity.Book;
import com.example.restcompare.entity.Loan;
import com.example.restcompare.entity.Member;
import com.example.restcompare.exception.ApiException;
import com.example.restcompare.exception.ResourceNotFoundException;
import com.example.restcompare.repository.BookRepository;
import com.example.restcompare.repository.LoanRepository;
import com.example.restcompare.repository.MemberRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    public LoanService(LoanRepository loanRepository, BookRepository bookRepository, MemberRepository memberRepository) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
    }

    public PageResult<LoanResponse> list(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by("id").descending());
        Page<LoanResponse> mapped = loanRepository.findAll(pageable).map(this::toResponse);
        return PageResult.fromPage(mapped, safePage, safeSize);
    }

    public LoanResponse get(Long id) {
        return toResponse(findEntity(id));
    }

    public LoanResponse create(LoanRequest req) {
        Loan entity = new Loan();
        apply(entity, req);
        return toResponse(loanRepository.save(entity));
    }

    public LoanResponse update(Long id, LoanRequest req) {
        Loan entity = findEntity(id);
        apply(entity, req);
        return toResponse(loanRepository.save(entity));
    }

    public void delete(Long id) {
        Loan entity = findEntity(id);
        loanRepository.delete(entity);
    }

    private Loan findEntity(Long id) {
        return loanRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Loan not found: " + id));
    }

    private void apply(Loan entity, LoanRequest req) {
        Book book = bookRepository.findById(req.getBookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + req.getBookId()));
        Member member = memberRepository.findById(req.getMemberId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found: " + req.getMemberId()));

        if (req.getDueDate().isBefore(req.getLoanDate())) {
            throw new ApiException("due_date cannot be earlier than loan_date");
        }
        if (req.getReturnedDate() != null && req.getReturnedDate().isBefore(req.getLoanDate())) {
            throw new ApiException("returned_date cannot be earlier than loan_date");
        }

        Loan.LoanStatus status;
        try {
            status = Loan.LoanStatus.valueOf(req.getStatus().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException("Invalid status. Use ACTIVE, RETURNED, or OVERDUE");
        }

        entity.setBook(book);
        entity.setMember(member);
        entity.setLoanDate(req.getLoanDate());
        entity.setDueDate(req.getDueDate());
        entity.setReturnedDate(req.getReturnedDate());
        entity.setStatus(status);
    }

    private LoanResponse toResponse(Loan entity) {
        LoanResponse dto = new LoanResponse();
        dto.setId(entity.getId());
        dto.setBookId(entity.getBook().getId());
        dto.setMemberId(entity.getMember().getId());
        dto.setLoanDate(entity.getLoanDate());
        dto.setDueDate(entity.getDueDate());
        dto.setReturnedDate(entity.getReturnedDate());
        dto.setStatus(entity.getStatus().name());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
