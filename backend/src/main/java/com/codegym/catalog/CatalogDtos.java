package com.codegym.catalog;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contratti dell'API del catalogo. `version` nelle richieste di modifica è quella letta dal client. */
public final class CatalogDtos {

    private CatalogDtos() {
    }

    /** Elemento della catena di navigazione (antenati) di un modulo, argomento o lezione. */
    public record Crumb(String kind, Long id, String title) {
    }

    /** Materia, modulo o argomento. `parentId` è null per le materie, `breadcrumb` solo nei dettagli. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ContainerResponse(Long id, Long parentId, String title, String description, Long version,
                                    List<Crumb> breadcrumb) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LessonResponse(Long id, Long parentId, String title, String content, Long version,
                                 List<Crumb> breadcrumb) {
    }

    public record ContainerRequest(
            @NotBlank(message = "Il titolo è obbligatorio") @Size(max = 200, message = "Massimo 200 caratteri") String title,
            @Size(max = 2000, message = "Massimo 2000 caratteri") String description,
            Long version) {
    }

    public record LessonRequest(
            @NotBlank(message = "Il titolo è obbligatorio") @Size(max = 200, message = "Massimo 200 caratteri") String title,
            @Size(max = 200000, message = "Massimo 200000 caratteri") String content,
            Long version) {
    }
}
