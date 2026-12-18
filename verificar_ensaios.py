"""Sumariza relatos de campo. Não acessa rede, contas nem dispositivos."""
import csv
from collections import Counter
from pathlib import Path


def resumir(caminho):
    vistos = set()
    grupos = {}
    with caminho.open(encoding="utf-8-sig", newline="") as arquivo:
        for numero, linha in enumerate(csv.DictReader(arquivo), 2):
            chave = tuple(linha[k] for k in ("data", "hora_brasilia", "aplicativo", "comando"))
            if chave in vistos:
                raise ValueError(f"Linha {numero} duplicada")
            vistos.add(chave)
            efeito = linha["observacao_fisica"]
            if efeito not in {"executado", "sem_resposta", "inconclusivo"}:
                raise ValueError(f"Observação desconhecida na linha {numero}")
            grupo = grupos.setdefault((linha["aplicativo"], linha["comando"]), Counter())
            grupo[efeito] += 1
            if linha["resposta_api"] == "ACCEPTED" and efeito == "sem_resposta":
                grupo["aceito_sem_resposta"] += 1
    return grupos


if __name__ == "__main__":
    dados = resumir(Path(__file__).with_name("ensaios.csv"))
    print("Aplicativo | Comando | Executado | Sem resposta | Inconclusivo | Aceito sem resposta")
    for (app, comando), c in sorted(dados.items()):
        print(app, comando, c["executado"], c["sem_resposta"], c["inconclusivo"],
              c["aceito_sem_resposta"], sep=" | ")
