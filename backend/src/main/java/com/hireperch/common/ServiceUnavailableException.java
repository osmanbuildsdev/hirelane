package com.hireperch.common;

/** A dependency (the AI provider) is switched off or not responding. */
public class ServiceUnavailableException extends RuntimeException {
  private final String title;

  public ServiceUnavailableException(String title, String message) {
    super(message);
    this.title = title;
  }

  public String getTitle() {
    return title;
  }
}
