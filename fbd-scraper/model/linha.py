# Modelo de dados brutos de linha

from dataclasses import dataclass


@dataclass
class Linha:

    atleta_nome: str
    clube_nome: str
    cruzamentos: int = 0
    desarmes: int = 0
    gols: int = 0
    assistencias: int = 0
    chutes: int = 0
    chutes_no_gol: int = 0