package org.yearup.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.jdbc.Sql;
import org.yearup.models.Profile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Sql(scripts = "classpath:test-insert-data.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public class ProfileRepositoryTest {

    @Autowired
    ProfileRepository profileRepository;

    @Test
    public void findWithUserIdFindsAnExistingUser () {
        // arrange
        int userId = profileRepository.findAll().getFirst().getUserId();
        // act
        Optional<Profile> actual = profileRepository.findByUserId(userId);
        // assert
        assertTrue(actual.isPresent());
    }

    @Test
    public void findWithUserIdFailsToFindNonexistentUser() {
        // arrange
        int userId = 999;
        // act
        Optional<Profile> actual = profileRepository.findByUserId(userId);
        // assert
        assertTrue(actual.isEmpty());
    }
}
