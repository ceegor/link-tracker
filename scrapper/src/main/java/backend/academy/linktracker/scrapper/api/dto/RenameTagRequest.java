package backend.academy.linktracker.scrapper.api.dto;

import jakarta.validation.constraints.NotBlank;

public record RenameTagRequest(@NotBlank String name) {}
