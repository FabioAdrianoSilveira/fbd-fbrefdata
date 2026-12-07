# Cliente HTTP responsável pelo envio dos dados puros para a API

from dataclasses import asdict
import logging
import httpx

from config.configuracao_api import ConfiguracaoApi

LOGGER = logging.getLogger(__name__)


class ClienteApi:
    # Serializa os modelos extraídos e envia o lote ao endpoint de ingestão.

    def __init__(self, configuracao: ConfiguracaoApi) -> None:
        self.configuracao = configuracao

    def enviar_lote_bruto(self, dados_extraidos: dict[str, list[object]]) -> dict[str, object]:
        # Envia clubes, atletas, goleiros e linhas para a API associar no banco.
        payload = {
            "clubes": [asdict(item) for item in dados_extraidos.get("clubes", [])],
            "atletas": [asdict(item) for item in dados_extraidos.get("atletas", [])],
            "goleiros": [asdict(item) for item in dados_extraidos.get("goleiros", [])],
            "linhas": [asdict(item) for item in dados_extraidos.get("linhas", [])],
        }
        url = f"{self.configuracao.base_url}{self.configuracao.endpoint_ingestao}"

        with httpx.Client(timeout=self.configuracao.timeout_segundos) as cliente:
            resposta = cliente.post(url, json=payload)
            if resposta.is_error:
                LOGGER.error("Falha HTTP %s ao enviar lote: %s", resposta.status_code, resposta.text)
            resposta.raise_for_status()
            return resposta.json() if resposta.content else {"status": resposta.status_code}