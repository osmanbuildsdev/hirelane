package com.hireperch.common;

/** A resource does not exist, or belongs to another user (we never reveal which). */
public class NotFoundException extends RuntimeException {
  public NotFoundException(String message) {
    super(message);
  }
}
