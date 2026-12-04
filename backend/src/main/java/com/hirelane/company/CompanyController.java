package com.hirelane.company;

import com.hirelane.common.CurrentUser;
import com.hirelane.company.CompanyService.CompanySuggestion;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {

  private final CompanyService companyService;

  public CompanyController(CompanyService companyService) {
    this.companyService = companyService;
  }

  /** Autocomplete for the company field. */
  @GetMapping
  public List<CompanySuggestion> search(
      @AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "") String q) {
    return companyService.search(CurrentUser.id(jwt), q);
  }
}
