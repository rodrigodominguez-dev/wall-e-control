# Comparação estática • 15/12/2026

Os arquivos em Downloads coincidiram em tamanho com os anexos. A transferência dos anexos falhou por DNS, portanto não foi possível comparar os hashes com os da conversa. Foram examinados manifesto binário, nomes de arquivos e sequências em DEX, bibliotecas e recursos. Não houve execução dos originais ou captura de tráfego.

| Evidência | POWERbot-E | SmartHome |
|---|---|---|
| Pacote | com.midea.app.oem | com.midea.ai.overseas |
| Versão encontrada | 2.2.1 | 3.21.0 |
| Bytes | 22380719 | 226631811 |
| SHA-256 | f8cd024f381c8c1b6c540d65e50be2312a05cba13f81d236ef2e95bb03384aff | 5ad9e745cc247f048707e598f8d41ffcfbc5c66a9d2b5cbb856085972fc4fdf2 |
| Configuração | APConfig, DeviceApConfigTask, APConfigStepUpdate | APConfig, DeviceApConfigTask, BleWifiConfig |
| Estado | queryDeviceStatus, refreshDeviceStatus, updateDeviceStatus | getDeviceStatus, DeviceStatus, sendControl |
| Indícios comuns | mSmart, MQTT, subscribe | mSmart, MQTT, subscribe |

Os termos robot_ e midea_ aparecem como substrings em ambos. Nenhum dos dois prefixos completos com b8 apareceu literalmente nos tipos de arquivos pesquisados. Concatenação dinâmica e recursos externos continuam possíveis. A sequência numérica informada aparece em diversos contextos e não comprova senha de pareamento. Não há comprovação de equivalência com i5 SR, giroscópio, protocolo de controle idêntico ou fabricante físico. Símbolos MQTT e métodos de consulta podem coexistir sem indicar qual transporte atende este modelo ou por que o status atrasa. Uma versão de aplicativo pode incluir bibliotecas inativas.

A implementação pública midea-local indica que a versão de transporte V3 e a variante da mensagem B8 são coisas diferentes. Uma amostra pública da discussão 238 decodificou para midea_b8 e TCP 6444. O teste não identifica o Samsung do usuário. O aplicativo limita a autenticação a uma resposta de desafio e não obtém uma sessão de controle. O primeiro resultado necessário é o prefixo e subtipo reais.

## Referências

- https://www.samsung.com/br/vacuum-cleaners/robot/robot-vr05r5050wk/
- https://github.com/wuwentao/midea_ac_lan
- https://github.com/midea-lan/midea-local/tree/main/midealocal/devices/b8
- https://github.com/midea-lan/midea-local/blob/main/midealocal/discover.py
- https://github.com/midea-lan/midea-local/blob/main/midealocal/security.py
- https://github.com/midea-lan/midea-local/discussions/238
- https://source.android.com/docs/security/features/apksigning/v2

Implementação Java própria baseada nos formatos de interoperabilidade. Não empacota os APKs, SDKs proprietários, credenciais ou bibliotecas dos projetos consultados. Antes da comercialização, revisar licenças, marca, assinatura de produção e privacidade.

