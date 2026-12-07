package fbd_api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MetricaComparacaoDTO(
        String chave,
        String rotulo,
        double valorA,
        double valorB,
        String textoA,
        String textoB,
        boolean menorMelhor,
        String vencedor) {
}