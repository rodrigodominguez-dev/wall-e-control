# Beta 0.3 • Evidências e limites

O usuário confirmou a descoberta e a consulta na 0.2. O aplicativo original indicou carregamento e zigue-zague. O registro da nuvem indicou 57%, automático e horário do dia anterior. Não houve medição independente da carga. Há três explicações a distinguir no teste físico: atraso no envio, permanência da data da última mudança de valor e diferença semântica entre modo geral e padrão de trajetória. Não há base para converter automático em zigue-zague.

## Transporte local e OEM

A inspeção adicional do POWERbot-E em tools/transport.py encontrou MSDeviceControlManager.queryDeviceState, analyseStatus, getControlCmdWithParam e cleanAllDeviceLuaCache, além de MSDeviceDirectConnection.queryAuthStatus, addStatusChangeListener e queryDeviceStatus. Também aparecem Country.getMqttBroker, MSmartSDK.handlePushMessage e indicadores TCP e UDP. São símbolos compatíveis com consulta, tradução de mensagens e notificações. Não comprovam o uso simultâneo dessas rotas neste modelo. O APK também inclui suporte BLE. O nome DeviceTokenInterceptor não comprova que seu token corresponda ao segredo do protocolo V3.

Implementações comunitárias obtêm o par individual em nuvens específicas. Não se confirmou uma API autorizada compatível com a conta POWERbot-E para entregar o par local do subtipo 2. O login SmartThings continua separado. O transporte local de descoberta é independente da internet. Não há comprovação de operação integral offline. Nenhuma chave foi extraída dos aplicativos.

## Matriz de capacidades

| Função | Evidência a verificar no dispositivo | Decisão |
|---|---|---|
| Atualização | main.refresh e autorização de execução | Pedido manual confirmado, sem garantia de mudança |
| Limpeza e pausa | robotCleanerOperatingState e respectivos comandos do perfil | Bloqueados |
| Retorno | robotCleanerMovement com homing | Bloqueado |
| Automático e pontual | robotCleanerCleaningMode e valores aceitos | Sem inferir equivalência com trajetória |
| Direção, limite, zigue-zague | Comandos específicos de movimento e limpeza B8 | Nenhuma equivalência comprovada para o subtipo 2 |
| Sucção | robotCleanerTurboMode ou recurso específico | Turbo não comprova três potências |
| Água | B8WaterLevel no projeto comunitário | Sem suporte confirmado no equipamento |

A tela usa somente as capacidades declaradas no componente principal. A existência de um recurso no catálogo não valida seus comandos no robô. O cliente não aciona movimento. As datas vêm dos atributos da API. Health é uma consulta separada. A aceitação do comando refresh não substitui o recebimento de um novo registro.

- https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference
- https://developer.smartthings.com/docs/devices/cloud-connected/device-handler-types
- https://developer.smartthings.com/docs/devices/health/
- https://developer.smartthings.com/docs/service-integrations/app-setup
- https://github.com/midea-lan/midea-local/blob/main/midealocal/devices/b8/message.py
- https://github.com/midea-lan/midea-local/discussions/238

# Atualização Beta 0.2

O proprietário confirmou a descoberta V3 de robot_b8 subtipo 2 na porta 6444 usando a versão anterior. Nenhuma autenticação física foi demonstrada.

A inspeção estática do POWERbot-E encontrou LoginActivity.login, MSmartUserManager.getLoginId, LoginRes.getAccessToken, HomeViewModel.getDeviceToken, refreshDeviceToken, MSDeviceScanResult.getUdpId e MSDeviceDirectConnection.queryDeviceStatus. São indícios de etapas distintas de conta, descoberta e consulta. Não demonstram ordem de execução, tipo do token do dispositivo ou existência de exportação do par local.

No SmartHome a tabela DEX principal tem apenas 56 métodos referenciados. A análise complementar de nomes no conteúdo encontrou requestAccessToken, refreshAccessToken, getUdpId e queryDeviceStatus. Não foi possível reconstruir uma sequência completa. Nenhuma sessão de terceiros foi acessada. A discussão comunitária B8 menciona chaves via nuvem Midea, sem demonstrar autorização ou interoperabilidade com o OEM Samsung. O aplicativo não reutiliza segredos internos nem automatiza o login OEM.

O canal alternativo usa a API pública SmartThings com PAT do próprio titular e apenas GET para dispositivos e estado. O modelo pode não expor os atributos esperados. A autorização da nuvem não libera comandos locais.

- https://developer.smartthings.com/docs/getting-started/authorization-and-permissions
- https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference
- https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec

## Registro anterior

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

