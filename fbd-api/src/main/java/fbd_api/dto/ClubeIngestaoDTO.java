package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ClubeIngestaoDTO(
    @NotBlank String nome,
    @NotNull @PositiveOrZero @JsonProperty("total_partidas") Integer totalPartidas,
    @NotNull @PositiveOrZero Integer vitorias,
    @NotNull @PositiveOrZero Integer empates,
    @NotNull @PositiveOrZero Integer derrotas,
    @NotNull @PositiveOrZero @JsonProperty("gols_marcados") Integer golsMarcados,
    @NotNull @PositiveOrZero @JsonProperty("gols_sofridos") Integer golsSofridos
) {
}