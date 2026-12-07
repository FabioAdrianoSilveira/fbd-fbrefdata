package fbd_api.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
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
@Table(name = "clubes")
public class Clube {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "O nome do clube é obrigatório.")
    @Column(nullable = false, unique = true, length = 100)
    private String nome;

    @NotNull
    @PositiveOrZero
    @Column(name = "total_partidas", nullable = false)
    private Integer totalPartidas;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer vitorias;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer empates;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    private Integer derrotas;

    @NotNull
    @PositiveOrZero
    @Column(name = "gols_marcados", nullable = false)
    private Integer golsMarcados;

    @NotNull
    @PositiveOrZero
    @Column(name = "gols_sofridos", nullable = false)
    private Integer golsSofridos;

    @OneToMany(mappedBy = "clube", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Atleta> atletas = new ArrayList<>();

    public Clube(
            String nome,
            Integer totalPartidas,
            Integer vitorias,
            Integer empates,
            Integer derrotas,
            Integer golsMarcados,
            Integer golsSofridos) {
        this.nome = nome;
        this.totalPartidas = totalPartidas;
        this.vitorias = vitorias;
        this.empates = empates;
        this.derrotas = derrotas;
        this.golsMarcados = golsMarcados;
        this.golsSofridos = golsSofridos;
    }

    public void atualizarEstatisticas(
            Integer novoTotalPartidas,
            Integer novasVitorias,
            Integer novosEmpates,
            Integer novasDerrotas,
            Integer novosGolsMarcados,
            Integer novosGolsSofridos) {
        this.totalPartidas = novoTotalPartidas;
        this.vitorias = novasVitorias;
        this.empates = novosEmpates;
        this.derrotas = novasDerrotas;
        this.golsMarcados = novosGolsMarcados;
        this.golsSofridos = novosGolsSofridos;
    }

    public void adicionarAtleta(Atleta atleta) {
        if (atleta != null && !this.atletas.contains(atleta)) {
            this.atletas.add(atleta);
            atleta.setClube(this);
        }
    }
}