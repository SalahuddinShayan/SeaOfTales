package com.seaoftales.identity.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface UserRepository extends JpaRepository <User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameIgnoreCase(String username);
    java.util.List<User> findAllByRoleOrderByUsernameAsc(UserRole role);
    Page<User> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
    User findByEmail(String email);
    Boolean existsByUsername(String username);
    Boolean existsByEmail(String email);
    boolean existsByProfilePicture(String profilePicture);
    Page<User> findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String username, String email, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT user FROM User user WHERE user.username = :username")
    java.util.Optional<User> findByUsernameForUpdate(@Param("username") String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT user FROM User user WHERE user.id = :id")
    java.util.Optional<User> findByIdForUpdate(@Param("id") Long id);
}
