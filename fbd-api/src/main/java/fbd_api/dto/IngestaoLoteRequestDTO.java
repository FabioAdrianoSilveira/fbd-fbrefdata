package fbd_api.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record IngestaoLoteRequestDTO(
    @NotNull @JsonProperty("clubes") List<@Valid ClubeIngestaoDTO> clubes,
    @NotNull @JsonProperty("atletas") List<@Valid AtletaIngestaoDTO> atletas,
    @NotNull @JsonProperty("goleiros") List<@Valid GoleiroIngestaoDTO> goleiros,
    @NotNull @JsonProperty("linhas") List<@Valid LinhaIngestaoDTO> linhas
) {
}
