package com.hirelane.capture;

import com.hirelane.application.dto.ApplicationResponse;

/** {@code created=false} means this posting was already saved; nothing was duplicated. */
public record CaptureResponse(boolean created, ApplicationResponse application) {}
