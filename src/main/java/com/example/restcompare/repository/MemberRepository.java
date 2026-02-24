package com.example.restcompare.repository;

import com.example.restcompare.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByMembershipNo(String membershipNo);
    Optional<Member> findByEmail(String email);
}
