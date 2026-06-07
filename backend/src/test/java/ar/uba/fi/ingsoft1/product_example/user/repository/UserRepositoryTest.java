package ar.uba.fi.ingsoft1.product_example.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;

import ar.uba.fi.ingsoft1.product_example.user.entity.User;
import ar.uba.fi.ingsoft1.product_example.user.entity.UserRole;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User saveUser(String username, UserRole role) {
        return userRepository.save(new User(username, "password", role));
    }

    @Test
    void findBySlug_matchesEmailPrefixCaseInsensitive() {
        User provider = saveUser("juan@test.com", UserRole.ADMIN);

        List<User> result = userRepository.findBySlug(UserRole.ADMIN, "JUAN");

        assertThat(result).extracting(User::getId).containsExactly(provider.getId());
    }

    @Test
    void findBySlug_matchesUsernameWithoutAtSign() {
        User provider = saveUser("pedro", UserRole.ADMIN);

        List<User> result = userRepository.findBySlug(UserRole.ADMIN, "pedro");

        assertThat(result).extracting(User::getId).containsExactly(provider.getId());
    }

    @Test
    void findBySlug_ignoresNonAdminUsers() {
        saveUser("ana@test.com", UserRole.USER);

        List<User> result = userRepository.findBySlug(UserRole.ADMIN, "ana");

        assertThat(result).isEmpty();
    }

    @Test
    void findBySlug_doesNotMatchPartialPrefix() {
        saveUser("juan@test.com", UserRole.ADMIN);

        List<User> result = userRepository.findBySlug(UserRole.ADMIN, "jua");

        assertThat(result).isEmpty();
    }

    @Test
    void findBySlug_unknownSlugReturnsEmpty() {
        saveUser("juan@test.com", UserRole.ADMIN);

        List<User> result = userRepository.findBySlug(UserRole.ADMIN, "noexiste");

        assertThat(result).isEmpty();
    }
}