package com.hireperch.company;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

  public record CompanySuggestion(UUID id, String name, String website) {}

  private final CompanyRepository companies;

  public CompanyService(CompanyRepository companies) {
    this.companies = companies;
  }

  /** Companies are unique per user by case-insensitive name. */
  @Transactional
  public Company findOrCreate(UUID userId, String name, String website) {
    String clean = name.strip();
    Company company =
        companies
            .findByUserIdAndNameIgnoreCase(userId, clean)
            .orElseGet(() -> companies.save(new Company(userId, clean, website)));
    if (website != null && !website.isBlank() && company.getWebsite() == null) {
      company.setWebsite(website);
    }
    return company;
  }

  @Transactional(readOnly = true)
  public List<CompanySuggestion> search(UUID userId, String q) {
    return companies
        .findTop20ByUserIdAndNameContainingIgnoreCaseOrderByNameAsc(
            userId, q == null ? "" : q.strip())
        .stream()
        .map(c -> new CompanySuggestion(c.getId(), c.getName(), c.getWebsite()))
        .toList();
  }
}
