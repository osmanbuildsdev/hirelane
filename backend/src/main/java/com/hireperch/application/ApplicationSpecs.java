package com.hireperch.application;

import com.hireperch.company.Company;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.util.Collection;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

final class ApplicationSpecs {

  private ApplicationSpecs() {}

  static Specification<JobApplication> ownedBy(UUID userId) {
    return (root, query, cb) -> {
      // Fetch the company for list queries (not for the count query) to avoid N+1 selects.
      if (query != null
          && query.getResultType() != Long.class
          && query.getResultType() != long.class) {
        root.fetch("company", JoinType.INNER);
      }
      return cb.equal(root.get("userId"), userId);
    };
  }

  static Specification<JobApplication> statusIn(Collection<ApplicationStatus> statuses) {
    return (root, query, cb) -> root.get("status").in(statuses);
  }

  static Specification<JobApplication> sourceIs(Source source) {
    return (root, query, cb) -> cb.equal(root.get("source"), source);
  }

  /** Case-insensitive match on role title or company name. */
  static Specification<JobApplication> matches(String q) {
    String pattern = "%" + escapeLike(q.strip().toLowerCase(Locale.ROOT)) + "%";
    return (root, query, cb) -> {
      Join<JobApplication, Company> company = root.join("company", JoinType.INNER);
      return cb.or(
          cb.like(cb.lower(root.get("title")), pattern, '\\'),
          cb.like(cb.lower(company.get("name")), pattern, '\\'));
    };
  }

  static String escapeLike(String s) {
    return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
