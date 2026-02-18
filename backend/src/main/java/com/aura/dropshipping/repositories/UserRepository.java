package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);

    Optional<User> findByResetToken(String resetToken);

    Optional<User> findByEmailVerificationToken(String token);

    boolean existsByEmail(String email);

    Page<User> findByRolesContaining(String role, Pageable pageable);

    List<User> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query("{ 'status': ?0 }")
    List<User> findByStatus(User.AccountStatus status);

    @Query("{ 'email': { $regex: ?0, $options: 'i' } }")
    Page<User> searchByEmail(String email, Pageable pageable);

    @Query("{ 'lastLoginAt': { $lt: ?0 } }")
    List<User> findInactiveUsers(LocalDateTime cutoff);

    // Additional methods for UserRepository

    @Query(value = "{ 'createdAt': { $gte: ?0, $lte: ?1 } }", count = true)
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    @Query(value = "{ 'lastLoginAt': { $gte: ?0 } }", count = true)
    long countByLastLoginAtAfter(LocalDateTime date);

    @Query(value = "{ 'createdAt': { $lt: ?0 } }", count = true)
    long countByCreatedAtBefore(LocalDateTime date);

    @Query(value = "{ 'lastLoginAt': { $gte: ?0 }, 'createdAt': { $lt: ?1 } }", count = true)
    long countByLastLoginAtAfterAndCreatedAtBefore(LocalDateTime loginDate, LocalDateTime createdDate);

    @Query(value = "{ }", sort = "{ 'createdAt': -1 }")
    List<User> findTop5ByOrderByCreatedAtDesc();

    @Query("{ 'email': { $regex: ?0, $options: 'i' }, 'active': true }")
    Page<User> searchActiveUsers(String email, Pageable pageable);
}