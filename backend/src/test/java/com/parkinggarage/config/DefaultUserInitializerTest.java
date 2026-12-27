package com.parkinggarage.config;

import com.parkinggarage.domain.AppUser;
import com.parkinggarage.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultUserInitializerTest {

    private static final String USERNAME = "vahtimestari";

    @Mock
    private AppUserRepository repository;

    // A real encoder, so the test checks that the stored hash actually verifies the password.
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private DefaultUserInitializer initializer(String password) {
        return new DefaultUserInitializer(repository, encoder, USERNAME, password);
    }

    @Test
    void createsTheAccountWhenItDoesNotExist() {
        when(repository.findByUsername(USERNAME)).thenReturn(Optional.empty());

        initializer("salasana").run(null);

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo(USERNAME);
        assertThat(encoder.matches("salasana", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void leavesTheAccountAloneWhenThePasswordIsUnchanged() {
        AppUser existing = new AppUser(USERNAME, encoder.encode("salasana"));
        String originalHash = existing.getPasswordHash();
        when(repository.findByUsername(USERNAME)).thenReturn(Optional.of(existing));

        initializer("salasana").run(null);

        verify(repository, never()).save(any());
        assertThat(existing.getPasswordHash()).isEqualTo(originalHash);
    }

    @Test
    void replacesThePasswordWhenTheConfiguredOneHasChanged() {
        AppUser existing = new AppUser(USERNAME, encoder.encode("vanha"));
        when(repository.findByUsername(USERNAME)).thenReturn(Optional.of(existing));

        initializer("uusi").run(null);

        verify(repository).save(existing);
        assertThat(encoder.matches("uusi", existing.getPasswordHash())).isTrue();
        assertThat(encoder.matches("vanha", existing.getPasswordHash())).isFalse();
    }
}
