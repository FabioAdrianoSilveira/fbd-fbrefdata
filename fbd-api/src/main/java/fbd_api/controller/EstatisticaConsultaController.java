package fbd_api.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fbd_api.dto.AtletaDetalheResponseDTO;
import fbd_api.dto.AtletaResumoDTO;
import fbd_api.dto.ClubeResumoDTO;
import fbd_api.service.EstatisticaConsultaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Tag(name = "estatisticas-consulta", description = "Endpoints de consulta de clubes, elencos e estatísticas individuais.")
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/estatisticas")
public class EstatisticaConsultaController {

    private final EstatisticaConsultaService consultaService;

    @Operation(summary = "Listar clubes", description = "Retorna todos os clubes cadastrados ordenados por nome.")
    @GetMapping("/clubes")
    public ResponseEntity<List<ClubeResumoDTO>> listarClubes() {
        log.info("Recebida requisição para listar clubes.");
        return ResponseEntity.ok(consultaService.listarClubes());
    }

    @Operation(summary = "Buscar clube por ID", description = "Retorna os dados resumidos e estatísticas da campanha de um clube.")
    @GetMapping("/clubes/{clubeId}")
    public ResponseEntity<ClubeResumoDTO> buscarClube(@PathVariable Long clubeId) {
        log.info("Recebida requisição para consultar clube id={}.", clubeId);
        return ResponseEntity.ok(consultaService.buscarClubePorId(clubeId));
    }

    @Operation(summary = "Listar elenco de um clube", description = "Filtra por tipo (goleiro/linha) e setor (defesa/meio/ataque) e ordena os atletas.")
    @GetMapping("/clubes/{clubeId}/atletas")
    public ResponseEntity<List<AtletaResumoDTO>> listarElenco(
            @PathVariable Long clubeId,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String setor) {
        log.info("Recebida requisição para listar elenco do clube id={}, tipo={}, setor={}.", clubeId, tipo, setor);
        return ResponseEntity.ok(consultaService.listarElenco(clubeId, tipo, setor));
    }

    @Operation(summary = "Consultar estatísticas de um atleta", description = "Retorna os dados do atleta e suas estatísticas de goleiro ou de linha.")
    @GetMapping("/atletas/{atletaId}")
    public ResponseEntity<AtletaDetalheResponseDTO> buscarAtleta(@PathVariable Long atletaId) {
        log.info("Recebida requisição para consultar atleta id={}.", atletaId);
        return ResponseEntity.ok(consultaService.buscarAtletaDetalhe(atletaId));
    }
}