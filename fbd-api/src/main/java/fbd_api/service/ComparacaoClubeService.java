package fbd_api.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fbd_api.dto.AtletaDetalheResponseDTO;
import fbd_api.dto.ClubeComparacaoDetalheDTO;
import fbd_api.dto.ComparacaoClubesResponseDTO;
import fbd_api.dto.ComparacaoJogadoresResponseDTO;
import fbd_api.dto.DestaqueSetorDTO;
import fbd_api.dto.MetricaComparacaoDTO;
import fbd_api.dto.ProbabilidadesPartidaDTO;
import fbd_api.model.Atleta;
import fbd_api.model.Clube;
import fbd_api.model.EstatisticaGoleiro;
import fbd_api.model.EstatisticaLinha;
import fbd_api.repository.AtletaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class ComparacaoClubeService {

    private record SetorDefinicao(String codigo, String rotulo) {
    }

    private record MetricaItem(
            String chave,
            String rotulo,
            double valor,
            String texto,
            boolean menorMelhor) {
    }

    private static final List<SetorDefinicao> SETORES = List.of(
            new SetorDefinicao("GK", "Goleiro"),
            new SetorDefinicao("DF", "Defensor"),
            new SetorDefinicao("MF", "Meio-Campo"),
            new SetorDefinicao("FW", "Atacante"));

    private final EstatisticaConsultaService consultaService;
    private final AtletaRepository atletaRepository;

    public ComparacaoClubesResponseDTO compararClubes(Long clubeAId, Long clubeBId) {
        log.info("Comparando clubes com ids {} e {}.", clubeAId, clubeBId);
        Clube clubeA = consultaService.obterClubeEntidadePorId(clubeAId);
        Clube clubeB = consultaService.obterClubeEntidadePorId(clubeBId);

        ClubeComparacaoDetalheDTO detalheA = montarDetalheClube(clubeA);
        ClubeComparacaoDetalheDTO detalheB = montarDetalheClube(clubeB);
        ProbabilidadesPartidaDTO probabilidades = calcularProbabilidadesPoisson(clubeA, clubeB);

        return new ComparacaoClubesResponseDTO(detalheA, detalheB, probabilidades);
    }

    public ComparacaoJogadoresResponseDTO compararJogadores(Long jogadorAId, Long jogadorBId) {
        log.info("Comparando jogadores com ids {} e {}.", jogadorAId, jogadorBId);
        Atleta atletaA = consultaService.obterAtletaEntidadePorId(jogadorAId);
        Atleta atletaB = consultaService.obterAtletaEntidadePorId(jogadorBId);

        if (atletaA.isGoleiro() != atletaB.isGoleiro()) {
            throw new IllegalArgumentException(
                    "A comparação exige dois jogadores da mesma categoria (ambos goleiros ou ambos de linha).");
        }

        List<MetricaItem> itensA = extrairMetricasJogador(atletaA);
        List<MetricaItem> itensB = extrairMetricasJogador(atletaB);

        List<MetricaComparacaoDTO> comparacoes = new ArrayList<>();
        for (int i = 0; i < itensA.size(); i++) {
            MetricaItem a = itensA.get(i);
            MetricaItem b = itensB.get(i);
            String vencedor = resolverVencedor(a.valor(), b.valor(), a.menorMelhor());
            comparacoes.add(new MetricaComparacaoDTO(
                    a.chave(),
                    a.rotulo(),
                    a.valor(),
                    b.valor(),
                    a.texto(),
                    b.texto(),
                    a.menorMelhor(),
                    vencedor));
        }

        AtletaDetalheResponseDTO dtoA = consultaService.toAtletaDetalheResponseDTO(atletaA);
        AtletaDetalheResponseDTO dtoB = consultaService.toAtletaDetalheResponseDTO(atletaB);

        return new ComparacaoJogadoresResponseDTO(dtoA, dtoB, comparacoes);
    }

    private ClubeComparacaoDetalheDTO montarDetalheClube(Clube clube) {
        List<Atleta> elenco = atletaRepository.findByClubeId(clube.getId());
        int totalPartidas = clube.getTotalPartidas() != null ? clube.getTotalPartidas() : 0;

        List<DestaqueSetorDTO> destaques = SETORES.stream()
                .map(setor -> {
                    Atleta destaque = calcularMelhorDoSetor(elenco, setor.codigo(), totalPartidas);
                    return new DestaqueSetorDTO(
                            setor.codigo(),
                            setor.rotulo(),
                            destaque != null ? destaque.getId() : null,
                            destaque != null ? destaque.getNome() : null);
                })
                .toList();

        return new ClubeComparacaoDetalheDTO(
                consultaService.toClubeResumoDTO(clube),
                destaques);
    }

    private Atleta calcularMelhorDoSetor(List<Atleta> elenco, String setor, int totalPartidas) {
        double limitePartidas = 0.2 * totalPartidas;
        List<Atleta> elegiveis = elenco.stream()
                .filter(j -> j.getPosicoes() != null && j.getPosicoes().contains(setor))
                .filter(j -> valorDouble(j.getMediaPartidas()) >= limitePartidas)
                .toList();

        if (elegiveis.isEmpty()) {
            return null;
        }

        double maxPctDefesa = maxMetrica(elegiveis, "porcentagem_defesa");
        double maxCleanSheets = maxMetrica(elegiveis, "jogos_sem_sofrer_gols");
        double maxDesarmes = maxMetrica(elegiveis, "desarmes");
        double maxAssistencias = maxMetrica(elegiveis, "assistencias");
        double maxGols = maxMetrica(elegiveis, "gols");
        double maxChutesNoGol = maxMetrica(elegiveis, "chutes_no_gol");
        double maxAtk = elegiveis.stream()
                .mapToDouble(j -> metrica(j, "gols") + metrica(j, "assistencias"))
                .max()
                .orElse(0.0);

        return elegiveis.stream()
                .max(Comparator.comparingDouble(j -> {
                    double base = switch (setor) {
                        case "GK" -> 0.7 * normalizar(metrica(j, "porcentagem_defesa"), maxPctDefesa)
                                + 0.3 * normalizar(metrica(j, "jogos_sem_sofrer_gols"), maxCleanSheets);
                        case "DF" -> 0.5 * normalizar(metrica(j, "desarmes"), maxDesarmes)
                                + 0.3 * normalizar(metrica(j, "assistencias"), maxAssistencias)
                                + 0.2 * normalizar(metrica(j, "gols"), maxGols);
                        case "MF" -> 0.4 * normalizar(metrica(j, "assistencias"), maxAssistencias)
                                + 0.35 * normalizar(metrica(j, "desarmes"), maxDesarmes)
                                + 0.25 * normalizar(metrica(j, "chutes_no_gol"), maxChutesNoGol);
                        case "FW" -> {
                            double g = metrica(j, "gols");
                            double a = metrica(j, "assistencias");
                            double cng = metrica(j, "chutes_no_gol");
                            double c = metrica(j, "chutes");
                            double p1 = 0.5 * normalizar(g + a, maxAtk);
                            double p2 = 0.3 * normalizar(g, cng);
                            double p3 = 0.2 * normalizar(cng, c);
                            yield p1 + p2 + p3;
                        }
                        default -> 0.0;
                    };

                    double p90 = Math.max(valorDouble(j.getMediaPartidas()), 1e-9);
                    double amarelos = valorInt(j.getCartaoAmarelo());
                    double vermelhos = valorInt(j.getCartaoVermelho());
                    double penalidade = 0.5 * (amarelos / p90) + 2.5 * (vermelhos / p90);
                    return base - penalidade;
                }))
                .orElse(null);
    }

    private ProbabilidadesPartidaDTO calcularProbabilidadesPoisson(Clube clubeA, Clube clubeB) {
        double pjA = Math.max(valorInt(clubeA.getTotalPartidas()), 0);
        double pjB = Math.max(valorInt(clubeB.getTotalPartidas()), 0);

        double atqA = pjA > 0 ? valorInt(clubeA.getGolsMarcados()) / pjA : 0.0;
        double defA = pjA > 0 ? valorInt(clubeA.getGolsSofridos()) / pjA : 0.0;
        double atqB = pjB > 0 ? valorInt(clubeB.getGolsMarcados()) / pjB : 0.0;
        double defB = pjB > 0 ? valorInt(clubeB.getGolsSofridos()) / pjB : 0.0;

        double lambdaA = (atqA + defB) / 2.0;
        double lambdaB = (atqB + defA) / 2.0;

        double somaA = 0.0;
        double somaE = 0.0;
        double somaB = 0.0;

        for (int x = 0; x <= 6; x++) {
            for (int y = 0; y <= 6; y++) {
                double p = poisson(lambdaA, x) * poisson(lambdaB, y);
                if (x > y) {
                    somaA += p;
                } else if (x == y) {
                    somaE += p;
                } else {
                    somaB += p;
                }
            }
        }

        double total = somaA + somaE + somaB;
        if (total == 0.0) {
            return new ProbabilidadesPartidaDTO(0.0, 100.0, 0.0);
        }

        double pa = Math.round((somaA / total) * 1000.0) / 10.0;
        double pb = Math.round((somaB / total) * 1000.0) / 10.0;
        double pe = Math.round((100.0 - pa - pb) * 10.0) / 10.0;

        return new ProbabilidadesPartidaDTO(pa, pe, pb);
    }

    private List<MetricaItem> extrairMetricasJogador(Atleta atleta) {
        double partidas = valorDouble(atleta.getMediaPartidas());
        int amarelos = valorInt(atleta.getCartaoAmarelo());
        int segundosAmarelos = valorInt(atleta.getSegundoCartaoAmarelo());
        int vermelhos = valorInt(atleta.getCartaoVermelho());

        List<MetricaItem> lista = new ArrayList<>();
        lista.add(new MetricaItem("partidas", "Partidas Jogadas", partidas, formatarDecimal1(partidas), false));

        if (atleta.isGoleiro()) {
            EstatisticaGoleiro g = atleta.getEstatisticaGoleiro();
            int defesas = g != null ? valorInt(g.getDefesas()) : 0;
            int golsSofridos = g != null ? valorInt(g.getGolsSofridos()) : 0;
            double pctDefesa = g != null ? valorDouble(g.getPorcentagemDefesa()) : 0.0;
            int cleanSheets = g != null ? valorInt(g.getJogosSemSofrerGols()) : 0;

            lista.add(new MetricaItem("defesas", "Defesas Feitas", defesas, String.valueOf(defesas), false));
            lista.add(new MetricaItem("gols_sofridos", "Gols Sofridos", golsSofridos, String.valueOf(golsSofridos),
                    true));
            lista.add(
                    new MetricaItem("pct_defesa", "% de Defesas", pctDefesa, formatarDecimal1(pctDefesa) + "%", false));
            lista.add(new MetricaItem("jogos_sem_sofrer", "Jogos sem Sofrer Gols", cleanSheets,
                    String.valueOf(cleanSheets), false));
        } else {
            EstatisticaLinha l = atleta.getEstatisticaLinha();
            int gols = l != null ? valorInt(l.getGols()) : 0;
            int assistencias = l != null ? valorInt(l.getAssistencias()) : 0;
            int chutes = l != null ? valorInt(l.getChutes()) : 0;
            int chutesNoGol = l != null ? valorInt(l.getChutesNoGol()) : 0;
            int desarmes = l != null ? valorInt(l.getDesarmes()) : 0;
            int cruzamentos = l != null ? valorInt(l.getCruzamentos()) : 0;

            lista.add(new MetricaItem("gols", "Gols", gols, String.valueOf(gols), false));
            lista.add(
                    new MetricaItem("assistencias", "Assistências", assistencias, String.valueOf(assistencias), false));
            lista.add(new MetricaItem("chutes", "Chutes", chutes, String.valueOf(chutes), false));
            lista.add(
                    new MetricaItem("chutes_no_gol", "Chutes no Gol", chutesNoGol, String.valueOf(chutesNoGol), false));
            lista.add(new MetricaItem("desarmes", "Desarmes", desarmes, String.valueOf(desarmes), false));
            lista.add(new MetricaItem("cruzamentos", "Cruzamentos", cruzamentos, String.valueOf(cruzamentos), false));
        }

        lista.add(new MetricaItem("amarelos", "Cartões Amarelos", amarelos, String.valueOf(amarelos), true));
        lista.add(new MetricaItem("segundos_amarelos", "Segundos Amarelos", segundosAmarelos,
                String.valueOf(segundosAmarelos), true));
        lista.add(new MetricaItem("vermelhos", "Cartões Vermelhos", vermelhos, String.valueOf(vermelhos), true));

        return lista;
    }

    private String resolverVencedor(double valorA, double valorB, boolean menorMelhor) {
        if (Double.compare(valorA, valorB) == 0) {
            return "EMPATE";
        }
        boolean venceA = menorMelhor ? valorA < valorB : valorA > valorB;
        return venceA ? "A" : "B";
    }

    private double maxMetrica(List<Atleta> elenco, String chave) {
        return elenco.stream().mapToDouble(j -> metrica(j, chave)).max().orElse(0.0);
    }

    private double normalizar(double valor, double maximo) {
        if (maximo <= 0.0) {
            return 0.0;
        }
        return (valor / maximo) * 100.0;
    }

    private double metrica(Atleta atleta, String chave) {
        EstatisticaGoleiro g = atleta.getEstatisticaGoleiro();
        EstatisticaLinha l = atleta.getEstatisticaLinha();
        return switch (chave) {
            case "porcentagem_defesa" -> g != null ? valorDouble(g.getPorcentagemDefesa()) : 0.0;
            case "jogos_sem_sofrer_gols" -> g != null ? valorInt(g.getJogosSemSofrerGols()) : 0.0;
            case "desarmes" -> l != null ? valorInt(l.getDesarmes()) : 0.0;
            case "assistencias" -> l != null ? valorInt(l.getAssistencias()) : 0.0;
            case "gols" -> l != null ? valorInt(l.getGols()) : 0.0;
            case "chutes_no_gol" -> l != null ? valorInt(l.getChutesNoGol()) : 0.0;
            case "chutes" -> l != null ? valorInt(l.getChutes()) : 0.0;
            default -> 0.0;
        };
    }

    private double poisson(double lambda, int k) {
        return (Math.exp(-lambda) * Math.pow(lambda, k)) / fatorial(k);
    }

    private double fatorial(int k) {
        double resultado = 1.0;
        for (int i = 2; i <= k; i++) {
            resultado *= i;
        }
        return resultado;
    }

    private String formatarDecimal1(double valor) {
        return String.format(Locale.US, "%.1f", valor);
    }

    private int valorInt(Integer v) {
        return v != null ? v : 0;
    }

    private double valorDouble(Double v) {
        return v != null ? v : 0.0;
    }
}