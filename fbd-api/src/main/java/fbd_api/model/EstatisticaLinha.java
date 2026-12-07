package fbd_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Entity
@Table(name = "estatisticas_linha")
public class EstatisticaLinha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer cruzamentos;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer desarmes;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer gols;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer assistencias;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer chutes;

    @NotNull
    @PositiveOrZero
    @Column(name = "chutes_no_gol", nullable = false)
    private Integer chutesNoGol;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atleta_id", nullable = false, unique = true)
    private Atleta atleta;

    public EstatisticaLinha(
        Integer cruzamentos,
        Integer desarmes,
        Integer gols,
        Integer assistencias,
        Integer chutes,
        Integer chutesNoGol,
        Atleta atleta
    ) {
        this.cruzamentos = cruzamentos;
        this.desarmes = desarmes;
        this.gols = gols;
        this.assistencias = assistencias;
        this.chutes = chutes;
        this.chutesNoGol = chutesNoGol;
        this.atleta = atleta;
    }

    public void atualizarMetricas(
        Integer novosCruzamentos,
        Integer novosDesarmes,
        Integer novosGols,
        Integer novasAssistencias,
        Integer novosChutes,
        Integer novosChutesNoGol
    ) {
        this.cruzamentos = novosCruzamentos;
        this.desarmes = novosDesarmes;
        this.gols = novosGols;
        this.assistencias = novasAssistencias;
        this.chutes = novosChutes;
        this.chutesNoGol = novosChutesNoGol;
    }
}