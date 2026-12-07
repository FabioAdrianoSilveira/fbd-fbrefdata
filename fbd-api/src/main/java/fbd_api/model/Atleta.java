package fbd_api.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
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
@Table(name = "atletas")
public class Atleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "O nome do atleta e obrigatório.")
    @Column(nullable = false, length = 120)
    private String nome;

    @NotBlank
    @Column(nullable = false, length = 10)
    private String nacionalidade;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "atleta_posicoes", joinColumns = @JoinColumn(name = "atleta_id"))
    @Column(name = "posicao", nullable = false, length = 5)
    private List<String> posicoes = new ArrayList<>();

    @NotNull
    @PositiveOrZero
    @Column(name = "media_partidas", nullable = false)
    private Double mediaPartidas;

    @NotNull
    @PositiveOrZero
    @Column(name = "cartao_amarelo", nullable = false)
    private Integer cartaoAmarelo;

    @NotNull
    @PositiveOrZero
    @Column(name = "cartao_vermelho", nullable = false)
    private Integer cartaoVermelho;

    @NotNull
    @PositiveOrZero
    @Column(name = "segundo_cartao_amarelo", nullable = false)
    private Integer segundoCartaoAmarelo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clube_id", nullable = false)
    private Clube clube;

    @OneToOne(mappedBy = "atleta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private EstatisticaGoleiro estatisticaGoleiro;

    @OneToOne(mappedBy = "atleta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private EstatisticaLinha estatisticaLinha;

    public Atleta(
            String nome,
            String nacionalidade,
            List<String> posicoes,
            Double mediaPartidas,
            Integer cartaoAmarelo,
            Integer cartaoVermelho,
            Integer segundoCartaoAmarelo,
            Clube clube) {
        this.nome = nome;
        this.nacionalidade = nacionalidade;
        this.posicoes = posicoes != null ? new ArrayList<>(posicoes) : new ArrayList<>();
        this.mediaPartidas = mediaPartidas;
        this.cartaoAmarelo = cartaoAmarelo;
        this.cartaoVermelho = cartaoVermelho;
        this.segundoCartaoAmarelo = segundoCartaoAmarelo;
        this.clube = clube;
    }

    public boolean isGoleiro() {
        return posicoes != null && posicoes.contains("GK");
    }

    public void atualizarDados(
            String novaNacionalidade,
            List<String> novasPosicoes,
            Double novaMediaPartidas,
            Integer novoCartaoAmarelo,
            Integer novoCartaoVermelho,
            Integer novoSegundoCartaoAmarelo,
            Clube novoClube) {
        this.nacionalidade = novaNacionalidade;
        this.posicoes = novasPosicoes != null ? new ArrayList<>(novasPosicoes) : new ArrayList<>();
        this.mediaPartidas = novaMediaPartidas;
        this.cartaoAmarelo = novoCartaoAmarelo;
        this.cartaoVermelho = novoCartaoVermelho;
        this.segundoCartaoAmarelo = novoSegundoCartaoAmarelo;
        this.clube = novoClube;
    }

    public void vincularEstatisticaGoleiro(EstatisticaGoleiro estatistica) {
        this.estatisticaGoleiro = estatistica;
        this.estatisticaLinha = null;
        if (estatistica != null) {
            estatistica.setAtleta(this);
        }
    }

    public void vincularEstatisticaLinha(EstatisticaLinha estatistica) {
        this.estatisticaLinha = estatistica;
        this.estatisticaGoleiro = null;
        if (estatistica != null) {
            estatistica.setAtleta(this);
        }
    }
}