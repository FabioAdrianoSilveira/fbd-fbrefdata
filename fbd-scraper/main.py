import asyncio
import json
import logging

from config.configuracao_api import ConfiguracaoApi
from config.fontes_fbref import LINKS_ATLETAS, URL_CLUBES
from service.cliente_api import ClienteApi
from service.extractor_fbref import ExtratorFbref

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s - %(message)s",
)
LOGGER = logging.getLogger("bra_scraper")


async def main() -> None:
    # Executa o scrap e envia os dados puros à API Java."""
    extrator = ExtratorFbref(pausa_entre_requisicoes=10.0)
    cliente_api = ClienteApi(ConfiguracaoApi())

    LOGGER.info("Iniciando extração de clubes e atletas no FBref...")
    dados = await extrator.executar_extracao(URL_CLUBES, LINKS_ATLETAS)

    LOGGER.info(
        "Extração finalizada: %d clubes, %d atletas, %d goleiros, %d linhas.",
        len(dados["clubes"]),
        len(dados["atletas"]),
        len(dados["goleiros"]),
        len(dados["linhas"]),
    )

    retorno = cliente_api.enviar_lote_bruto(dados)
    LOGGER.info("Resposta da API: %s", json.dumps(retorno, ensure_ascii=False))


if __name__ == "__main__":
    asyncio.run(main())