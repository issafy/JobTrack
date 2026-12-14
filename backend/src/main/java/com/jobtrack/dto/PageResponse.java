package com.jobtrack.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/** Liste paginée renvoyée au frontend (forme stable, indépendante de Spring Data). */
public record PageResponse<T>(List<T> contenu, int page, int taille, long totalElements, int totalPages) {

    public static <T> PageResponse<T> de(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
