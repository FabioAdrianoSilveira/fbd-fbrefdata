package fbd_api.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record AtletaIngestaoDTO(
    @NotBlank String nome,
    @NotBlank @JsonProperty("clube_nome") String clubeNome,
    @NotBlank String nacionalidade,
    @NotNull List<String> posicoes,
    @NotNull @PositiveOrZero @JsonProperty("media_partidas") Double mediaPartidas,
    @NotNull @PositiveOrZero @JsonProperty("cartao_amarelo") Integer cartaoAmarelo,
    @NotNull @PositiveOrZero @JsonProperty("cartao_vermelho") Integer cartaoVermelho,
    @NotNull @PositiveOrZero @JsonProperty("segundo_cartao_amarelo") Integer segundoCartaoAmarelo
) {
}