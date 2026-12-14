package com.jobtrack.dto;

import jakarta.validation.constraints.NotBlank;

public record RafraichirRequest(@NotBlank(message = "Le refreshToken est obligatoire.") String refreshToken) {}
