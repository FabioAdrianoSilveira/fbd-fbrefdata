# Configuração de conexão HTTP com a API

from dataclasses import dataclass
import os


@dataclass(frozen=True)
class ConfiguracaoApi:
    # Armazena parâmetros imutáveis de integração com o back-end Java.

    base_url: str = os.getenv("BRA_API_URL", "http://localhost:8081")
    endpoint_ingestao: str = "/api/v1/ingestoes-brasileirao"
    timeout_segundos: float = 300.0