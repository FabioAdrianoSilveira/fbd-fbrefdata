# Serviço de scraping das páginas do FBref

import asyncio
import logging
import unicodedata
from bs4 import BeautifulSoup, Tag
import nodriver as nd

from model.atleta import Atleta
from model.clube import Clube
from model.goleiro import Goleiro
from model.linha import Linha

LOGGER = logging.getLogger(__name__)


class ExtratorFbref:
    # Extrai dados puros de clubes, atletas, goleiros e linhas

    # Mapeamento de colunas (A=0, B=1, C=2...)
    # Tabela 1 da página da Série A (Clubes)
    COL_CLUBE_NOME = 1      # Coluna B
    COL_CLUBE_PJ = 2        # Coluna C
    COL_CLUBE_V = 3         # Coluna D
    COL_CLUBE_E = 4         # Coluna E
    COL_CLUBE_D = 5         # Coluna F
    COL_CLUBE_GM = 6        # Coluna G
    COL_CLUBE_GS = 7        # Coluna H

    # Tabela 6 da página do elenco (Atleta + cruzamentos/desarmes de Linha)
    COL_ATLETA_NOME = 0     # Coluna A
    COL_ATLETA_NAC = 1      # Coluna B
    COL_ATLETA_POS = 2      # Coluna C
    COL_ATLETA_MP = 4       # Coluna E
    COL_ATLETA_CA = 5       # Coluna F
    COL_ATLETA_CV = 6       # Coluna G
    COL_ATLETA_2CA = 7      # Coluna H
    COL_T6_CRUZAMENTOS = 11 # Coluna L
    COL_T6_DESARMES = 13    # Coluna N

    # Tabela 3 da página do elenco (Goleiro)
    COL_T3_GOLS_SOFRIDOS = 8      # Coluna I
    COL_T3_CHUTES_SOFRIDOS = 10   # Coluna K
    COL_T3_DEFESAS = 11           # Coluna L
    COL_T3_PCT_DEFESA = 12        # Coluna M
    COL_T3_JOGOS_SEM_SOFRER = 16  # Coluna Q

    # Tabela 1 da página do elenco (Linha: gols e assistências)
    COL_T1_GOLS = 8         # Coluna I
    COL_T1_ASSISTENCIAS = 9 # Coluna J

    # Tabela 4 da página do elenco (Linha: chutes e chutes no gol)
    COL_T4_CHUTES = 6       # Coluna G
    COL_T4_CHUTES_GOL = 7   # Coluna H

    def __init__(self, pausa_entre_requisicoes: float = 15.0) -> None:
        self.pausa_entre_requisicoes = pausa_entre_requisicoes

    async def _obter_html(self, navegador: nd.Browser, url: str) -> str:
        # Navega até a URL com nodriver, aguarda carregamento e retorna o HTML.
        LOGGER.info("Acessando URL: %s", url)
        pagina = await navegador.get(url)
        await asyncio.sleep(self.pausa_entre_requisicoes)
        return await pagina.get_content()

    @staticmethod
    def _normalizar_texto(texto: str) -> str:
        # Remove espaços excedentes e padroniza hífens/travessões para comparação.
        limpo = texto.strip().replace("–", "-").replace("—", "-")
        return " ".join(limpo.split())

    @classmethod
    def _chave_comparacao(cls, texto: str) -> str:
        # Gera chave sem acentos e em minúsculas para cruzar nomes entre tabelas.
        base = cls._normalizar_texto(texto).lower()
        sem_acento = "".join(
            ch for ch in unicodedata.normalize("NFD", base)
            if unicodedata.category(ch) != "Mn"
        )
        return sem_acento

    @staticmethod
    def _extrair_linhas_corpo(tabela: Tag, excluir_ultimas: int = 0) -> list[list[str]]:
        # Lê as linhas de <tbody> ignorando cabeçalhos intermediários e linhas finais.
        corpo = tabela.find("tbody")
        if not corpo:
            return []

        linhas_validas: list[list[str]] = []
        for tr in corpo.find_all("tr", recursive=False):
            classes = tr.get("class") or []
            if "thead" in classes or "spacer" in classes:
                continue
            celulas = [
                c.get_text(strip=True)
                for c in tr.find_all(["th", "td"], recursive=False)
            ]
            if celulas:
                linhas_validas.append(celulas)

        if excluir_ultimas > 0 and len(linhas_validas) > excluir_ultimas:
            linhas_validas = linhas_validas[:-excluir_ultimas]

        return linhas_validas

    @staticmethod
    def _parse_int(valor: str) -> int:
        # Converte string numérica para inteiro, retornando 0 se vazio.
        limpo = "".join(ch for ch in valor if ch.isdigit() or ch == "-")
        if not limpo or limpo == "-":
            return 0
        return int(limpo)

    @staticmethod
    def _parse_float(valor: str) -> float:
        # Converte string decimal para float, retornando 0.0 se vazio.
        limpo = valor.replace(",", ".").strip()
        filtrada = "".join(ch for ch in limpo if ch.isdigit() or ch in ".-")
        if not filtrada or filtrada in {"-", "."}:
            return 0.0
        return float(filtrada)

    @staticmethod
    def _separar_posicoes(texto_posicao: str) -> list[str]:
        # Separa posições de 2 caracteres procurando vírgulas quando len > 2.
        limpo = texto_posicao.strip().upper()
        if not limpo:
            return []
        if len(limpo) > 2:
            if "," in limpo:
                return [parte.strip()[:2] for parte in limpo.split(",") if parte.strip()]
            return [limpo[i:i + 2] for i in range(0, len(limpo), 2)]
        return [limpo]

    @staticmethod
    def _celula(linha: list[str], indice: int) -> str:
        # Retorna o conteúdo da célula pelo índice com proteção contra IndexError.
        return linha[indice] if 0 <= indice < len(linha) else ""

    def parse_clubes(self, html: str) -> list[Clube]:
        # Extrai os clubes da primeira tabela da página de classificação da Série A.
        sopa = BeautifulSoup(html, "html.parser")
        tabelas = sopa.find_all("table")
        if not tabelas:
            return []

        linhas = self._extrair_linhas_corpo(tabelas[0], excluir_ultimas=0)
        clubes: list[Clube] = []

        for cols in linhas:
            nome = self._normalizar_texto(self._celula(cols, self.COL_CLUBE_NOME))
            if not nome:
                continue
            clubes.append(
                Clube(
                    nome=nome,
                    total_partidas=self._parse_int(self._celula(cols, self.COL_CLUBE_PJ)),
                    vitorias=self._parse_int(self._celula(cols, self.COL_CLUBE_V)),
                    empates=self._parse_int(self._celula(cols, self.COL_CLUBE_E)),
                    derrotas=self._parse_int(self._celula(cols, self.COL_CLUBE_D)),
                    gols_marcados=self._parse_int(self._celula(cols, self.COL_CLUBE_GM)),
                    gols_sofridos=self._parse_int(self._celula(cols, self.COL_CLUBE_GS)),
                )
            )
        return clubes

    def parse_elenco_clube(
        self, html: str, nome_clube: str
    ) -> tuple[list[Atleta], list[Goleiro], list[Linha]]:
        """Extrai Atleta (tab. 6), Goleiro (tab. 3) e Linha (tabs. 1, 4 e 6)."""
        sopa = BeautifulSoup(html, "html.parser")
        tabelas = sopa.find_all("table")

        atletas: list[Atleta] = []
        goleiros: list[Goleiro] = []
        linhas_stats: list[Linha] = []

        if len(tabelas) < 6:
            LOGGER.warning("Clube %s retornou apenas %d tabelas.", nome_clube, len(tabelas))
            return atletas, goleiros, linhas_stats

        chaves_goleiros: set[str] = set()
        colunas_t6_linha: dict[str, tuple[str, list[str]]] = {}

        # 1. Tabela 6 (índice 5): dados base do Atleta
        for cols in self._extrair_linhas_corpo(tabelas[5], excluir_ultimas=2):
            jogador = self._normalizar_texto(self._celula(cols, self.COL_ATLETA_NOME))
            if not jogador:
                continue

            nacionalidade_raw = self._celula(cols, self.COL_ATLETA_NAC).strip()
            nacionalidade = nacionalidade_raw[-3:].upper() if nacionalidade_raw else ""

            posicoes_raw = self._celula(cols, self.COL_ATLETA_POS).strip()
            posicoes = self._separar_posicoes(posicoes_raw)

            atletas.append(
                Atleta(
                    nome=jogador,
                    clube_nome=nome_clube,
                    nacionalidade=nacionalidade,
                    posicoes=posicoes,
                    media_partidas=self._parse_float(self._celula(cols, self.COL_ATLETA_MP)),
                    cartao_amarelo=self._parse_int(self._celula(cols, self.COL_ATLETA_CA)),
                    cartao_vermelho=self._parse_int(self._celula(cols, self.COL_ATLETA_CV)),
                    segundo_cartao_amarelo=self._parse_int(self._celula(cols, self.COL_ATLETA_2CA)),
                )
            )

            chave_jogador = self._chave_comparacao(jogador)
            if "GK" in posicoes:
                chaves_goleiros.add(chave_jogador)
            else:
                colunas_t6_linha[chave_jogador] = (jogador, cols)

        # 2. Tabela 3 (índice 2): estatísticas de Goleiro
        for cols in self._extrair_linhas_corpo(tabelas[2], excluir_ultimas=2):
            jogador = self._normalizar_texto(self._celula(cols, self.COL_ATLETA_NOME))
            if not jogador or self._chave_comparacao(jogador) not in chaves_goleiros:
                continue

            goleiros.append(
                Goleiro(
                    atleta_nome=jogador,
                    clube_nome=nome_clube,
                    gols_sofridos=self._parse_int(self._celula(cols, self.COL_T3_GOLS_SOFRIDOS)),
                    chutes_sofridos=self._parse_int(self._celula(cols, self.COL_T3_CHUTES_SOFRIDOS)),
                    defesas=self._parse_int(self._celula(cols, self.COL_T3_DEFESAS)),
                    porcentagem_defesa=self._parse_float(self._celula(cols, self.COL_T3_PCT_DEFESA)),
                    jogos_sem_sofrer_gols=self._parse_int(self._celula(cols, self.COL_T3_JOGOS_SEM_SOFRER)),
                )
            )

        # 3. Tabela 1 (índice 0): gols e assistências de Linha
        t1_por_chave: dict[str, tuple[int, int]] = {}
        for cols in self._extrair_linhas_corpo(tabelas[0], excluir_ultimas=2):
            jogador = self._normalizar_texto(self._celula(cols, self.COL_ATLETA_NOME))
            chave_jogador = self._chave_comparacao(jogador)
            if not jogador or chave_jogador in chaves_goleiros:
                continue
            t1_por_chave[chave_jogador] = (
                self._parse_int(self._celula(cols, self.COL_T1_GOLS)),
                self._parse_int(self._celula(cols, self.COL_T1_ASSISTENCIAS)),
            )

        # 4. Tabela 4 (índice 3): chutes e chutes no gol de Linha
        t4_por_chave: dict[str, tuple[int, int]] = {}
        for cols in self._extrair_linhas_corpo(tabelas[3], excluir_ultimas=2):
            jogador = self._normalizar_texto(self._celula(cols, self.COL_ATLETA_NOME))
            chave_jogador = self._chave_comparacao(jogador)
            if not jogador or chave_jogador in chaves_goleiros:
                continue
            t4_por_chave[chave_jogador] = (
                self._parse_int(self._celula(cols, self.COL_T4_CHUTES)),
                self._parse_int(self._celula(cols, self.COL_T4_CHUTES_GOL)),
            )

        # 5. Consolida todos os dados de Linha a partir das tabelas 6, 1 e 4
        for chave_jogador, (nome_original, cols_t6) in colunas_t6_linha.items():
            gols, assistencias = t1_por_chave.get(chave_jogador, (0, 0))
            chutes, chutes_no_gol = t4_por_chave.get(chave_jogador, (0, 0))
            linhas_stats.append(
                Linha(
                    atleta_nome=nome_original,
                    clube_nome=nome_clube,
                    cruzamentos=self._parse_int(self._celula(cols_t6, self.COL_T6_CRUZAMENTOS)),
                    desarmes=self._parse_int(self._celula(cols_t6, self.COL_T6_DESARMES)),
                    gols=gols,
                    assistencias=assistencias,
                    chutes=chutes,
                    chutes_no_gol=chutes_no_gol,
                )
            )

        return atletas, goleiros, linhas_stats

    async def executar_extracao(
        self, url_clubes: str, links_atletas: list[tuple[str, str]]
    ) -> dict[str, list[object]]:
        # Orquestra o scraping dos 20 clubes e seus respectivos elencos
        navegador = None
        try:
            navegador = await nd.start(headless=False)
            html_clubes = await self._obter_html(navegador, url_clubes)
            clubes = self.parse_clubes(html_clubes)

            todos_atletas: list[Atleta] = []
            todos_goleiros: list[Goleiro] = []
            todas_linhas: list[Linha] = []

            for url_elenco, nome_clube in links_atletas:
                clube_limpo = self._normalizar_texto(nome_clube)
                html_elenco = await self._obter_html(navegador, url_elenco)
                atletas, goleiros, linhas = self.parse_elenco_clube(html_elenco, clube_limpo)
                todos_atletas.extend(atletas)
                todos_goleiros.extend(goleiros)
                todas_linhas.extend(linhas)

            return {
                "clubes": clubes,
                "atletas": todos_atletas,
                "goleiros": todos_goleiros,
                "linhas": todas_linhas,
            }
        finally:
            if navegador is not None:
                navegador.stop()