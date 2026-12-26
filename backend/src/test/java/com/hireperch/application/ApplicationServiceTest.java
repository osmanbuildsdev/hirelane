package com.hireperch.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hireperch.common.BadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

class ApplicationServiceTest {

  @Test
  void parseSortUsesWhitelistAndDirection() {
    Sort sort = ApplicationService.parseSort("company,asc");
    assertThat(sort.getOrderFor("company.name").getDirection()).isEqualTo(Sort.Direction.ASC);
    assertThat(ApplicationService.parseSort(null).getOrderFor("lastActivityAt").isDescending())
        .isTrue();
  }

  @Test
  void parseSortRejectsUnknownFields() {
    assertThatThrownBy(() -> ApplicationService.parseSort("userId,asc"))
        .isInstanceOf(BadRequestException.class);
  }

  @Test
  void likeEscaping() {
    assertThat(ApplicationSpecs.escapeLike("50%_off\\")).isEqualTo("50\\%\\_off\\\\");
  }
}
