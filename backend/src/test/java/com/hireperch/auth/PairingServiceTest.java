package com.hireperch.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hireperch.common.UnauthorizedException;
import com.hireperch.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PairingServiceTest {

  final Instant t0 = Instant.parse("2026-12-22T10:00:00Z");
  final List<PairingCode> stored = new ArrayList<>();
  final PairingCodeRepository codes = mock(PairingCodeRepository.class);
  final UserRepository users = mock(UserRepository.class);
  final AuthService auth = mock(AuthService.class);

  {
    // Stubbed once: stubbing again would invoke the previous answer with null arguments.
    when(codes.save(any()))
        .thenAnswer(i -> {
          stored.add(i.getArgument(0));
          return i.getArgument(0);
        });
    when(codes.findByCodeHash(any()))
        .thenAnswer(i ->
            stored.stream()
                .filter(c -> TokenHasherAccess.hash(c).equals(i.getArgument(0)))
                .toList());
  }

  PairingService at(Instant now) {
    return new PairingService(codes, users, auth, Clock.fixed(now, ZoneOffset.UTC));
  }

  @Test
  void codesAreSixDigitsAndExpireAfterTenMinutes() {
    var created = at(t0).create(UUID.randomUUID());
    assertThat(created.code()).matches("\\d{6}");
    assertThat(created.expiresAt()).isEqualTo(t0.plus(PairingService.TTL));

    var later = at(t0.plus(PairingService.TTL).plusSeconds(1));
    assertThatThrownBy(() -> later.pair(created.code())).isInstanceOf(UnauthorizedException.class);
    verify(users, never()).findById(any());
  }

  @Test
  void normalizesSpacesAndDashes() {
    assertThat(PairingService.normalize(" 123 456 ")).isEqualTo("123456");
    assertThat(PairingService.normalize("123-456")).isEqualTo("123456");
    assertThat(PairingService.normalize(null)).isEmpty();
  }

  /** Reads the stored hash without widening the entity's API for tests. */
  static final class TokenHasherAccess {
    static String hash(PairingCode c) {
      try {
        var f = PairingCode.class.getDeclaredField("codeHash");
        f.setAccessible(true);
        return (String) f.get(c);
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException(e);
      }
    }
  }
}
