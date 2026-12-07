package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record GoleiroIngestaoDTO(
    @NotBlank @JsonProperty("atleta_nome") String atletaNome,
    @NotBlank @JsonProperty("clube_nome") String clubeNome,
    @NotNull @PositiveOrZero @JsonProperty("gols_sofridos") Integer golsSofridos,
    @NotNull @PositiveOrZero @JsonProperty("chutes_sofridos") Integer chutesSofridos,
    @NotNull @PositiveOrZero Integer defesas,
    @NotNull @PositiveOrZero @JsonProperty("porcentagem_defesa") Double porcentagemDefesa,
    @NotNull @PositiveOrZero @JsonProperty("jogos_sem_sofrer_gols") Integer jogosSemSofrerGols
) {
}