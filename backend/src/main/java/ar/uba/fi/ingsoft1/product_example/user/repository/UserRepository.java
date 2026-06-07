package ar.uba.fi.ingsoft1.product_example.user.repository;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    Optional<User> findByTelegramToken(String telegramToken);

    @Query("SELECT u FROM users u WHERE u.role = :role "
            + "AND (LOWER(u.username) = LOWER(:slug) OR LOWER(u.username) LIKE LOWER(CONCAT(:slug, '@%')))")
    List<User> findBySlug(@Param("role") UserRole role, @Param("slug") String slug);
}