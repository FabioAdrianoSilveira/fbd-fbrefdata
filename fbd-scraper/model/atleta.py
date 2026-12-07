# Modelo de dados brutos de um atleta

from dataclasses import dataclass, field


@dataclass
class Atleta:

    nome: str
    clube_nome: str
    nacionalidade: str
    posicoes: list[str] = field(default_factory=list)
    media_partidas: float = 0.0
    cartao_amarelo: int = 0
    cartao_vermelho: int = 0
    segundo_cartao_amarelo: int = 0