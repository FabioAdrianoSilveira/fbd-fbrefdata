package fbd_api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fbd_api.dto.ComparacaoClubesResponseDTO;
import fbd_api.dto.ComparacaoJogadoresResponseDTO;
import fbd_api.service.ComparacaoClubeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Tag(name = "comparacoes", description = "Endpoints de comparação lado a lado de clubes (com destaques e Poisson) e jogadores.")
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/comparacoes")
public class ComparacaoClubeController {

    private final ComparacaoClubeService comparacaoService;

    @Operation(summary = "Comparar dois clubes", description = "Retorna estatísticas, destaques por setor e probabilidades da partida via modelo de Poisson.")
    @GetMapping("/clubes")
    public ResponseEntity<ComparacaoClubesResponseDTO> compararClubes(
            @RequestParam Long clubeAId,
            @RequestParam Long clubeBId) {
        log.info("Recebida requisição para comparar clubes {} e {}.", clubeAId, clubeBId);
        return ResponseEntity.ok(comparacaoService.compararClubes(clubeAId, clubeBId));
    }

    @Operation(summary = "Comparar dois jogadores", description = "Compara estatísticas individuais de dois jogadores da mesma categoria e aponta o vencedor por métrica.")
    @GetMapping("/jogadores")
    public ResponseEntity<ComparacaoJogadoresResponseDTO> compararJogadores(
            @RequestParam Long jogadorAId,
            @RequestParam Long jogadorBId) {
        log.info("Recebida requisição para comparar jogadores {} e {}.", jogadorAId, jogadorBId);
        return ResponseEntity.ok(comparacaoService.compararJogadores(jogadorAId, jogadorBId));
    }
}