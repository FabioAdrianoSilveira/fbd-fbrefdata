package fbd_api.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record IngestaoResumoResponseDTO(
    Instant processadoEm,
    int clubesProcessados,
    int atletasProcessados,
    int goleirosProcessados,
    int linhasProcessadas,
    String mensagem
) {
}