# Beta 0.8 · Observações de campo e recuperação da comunicação

## Evidências registradas em 15/12/2026, horário de Brasília

| Hora | Aplicativo | Operação | Efeito observado pelo proprietário |
|---|---|---|---|
| 20h01min13s | Wall-E 0.5 | STOP, HTTP 200, ACCEPTED | Continuou andando. Não executado. Rota exata não registrada. |
| 20h27min31s | Wall-E 0.7, teste supervisionado | CLEAN via SmartThings, main, robotCleanerCleaningMode, setRobotCleanerCleaningMode(auto), HTTP 200, ACCEPTED | **Execução física confirmada pelo usuário. O robô iniciou a limpeza.** |
| 20h29 | POWERbot-E original | Retorno à base enquanto o Wall-E indicava offline | Retorno executado. O aplicativo original informou Recarregando. |

Estes são registros do relato do proprietário. Não se injetam dados no histórico do celular. O sucesso de CLEAN confirma uma operação de nuvem nesse aparelho. O retorno no original não valida goHome ou homing no Wall-E. O teste não isolou internet, Wi-Fi e Bluetooth.

## Por que os controles divergiram

Na 0.7, Actions.reason exigia uma consulta de até 45 segundos e movimento e modo com até cinco minutos. Para o perfil antigo, Iniciar exigia stop e charging ou idle. Trial.route permitia auto e estados antigos com supervisão e consulta de até 90 segundos. A indicação offline explícita de Dashboard.explanation dependia de healthCode igual a OFFLINE, vindo de GET /devices/{id}/health. Ausência de bateria nova não gerava esse valor. A versão podia reter a indicação anterior e esperar 120 segundos para consultar outra vez. Falta o corpo e o horário da resposta real daquele minuto. Não se sabe se o serviço estava desatualizado, se a conexão de parceiro se perdeu ou se houve outro problema na origem.

Na documentação oficial, lastUpdatedDate é a data da última mudança da conexão. Não equivale à consulta do telefone nem ao horário da bateria. O estado UNHEALTHY é intermediário. A API de parceiro pode discordar da sessão OEM. O POWERbot-E tem referências a consulta de estado, conexão direta e MQTT, mas a rota usada às 20h29 não pode ser determinada por este teste.

## Alterações

- Reachability valida a identidade do dispositivo. Uma indicação OFFLINE mantém a nuvem em verificação e prevê nova leitura em 12 segundos. Duas respostas OFFLINE separadas por pelo menos 10 segundos na mesma sequência são identificadas como relato repetido do SmartThings. Podem repetir a mesma informação do servidor. Não são prova de indisponibilidade física. ONLINE libera nova avaliação, falhas e UNHEALTHY voltam a desconhecido. A janela de reconsulta durante instabilidade varia entre 12 e 60 segundos, respeitando o recuo para erros HTTP e rede.
- A saúde é reconsultada após comandos e em tentativas de recuperação. A leitura do estado operacional e a bateria usam timestamps independentes. A rede doméstica tem teste TCP datado separado. Em caso de primeira indicação negativa, se habilitada, a busca local pode ser renovada após um minuto sem interromper socket ativo. Uma conexão TCP não autoriza movimento. Falhas de leitura não acionam alerta de robô offline. A notificação negativa exige dupla verificação em primeiro plano.
- As requisições HTTP do processo foram serializadas entre a tela e o monitor. O registro de diagnóstico distingue saúde, atualidade dos atributos e movimento informado após CLEAN. NEW_CLEANING, NEW_OTHER e NO_NEW_MOTION descrevem novas leituras de movimento segundo o relógio do telefone, sem atribuir causalidade. O teste físico é informado à parte. Diferenças de relógio podem afetar essa comparação.
- A rota de limpeza foi mantida. Iniciar usa a mesma seleção de Trial para o perfil antigo. Um toque requer autorização prévia específica daquele ID, saúde online, consulta de até 45 segundos, movimento recente em idle ou charging, modo recente auto ou stop e ausência de estado recente contraditório. A confirmação pela conta Samsung continua necessária. Nova leitura de perfil, status e saúde precede o envio. O mesmo início direto respeita um minuto entre tentativas consecutivas. O envio de movimento não é repetido automaticamente.
- Pausar, parar e retornar continuam protegidos. A API documenta stop como modo e homing como destino do movimento. O perfil operacional moderno possui pause e goHome condicionados à lista atual de comandos. Não há evidência de que STOP tenha parado o Samsung. A autenticação LAN continua exigindo Token e Key próprios. Não há equivalência demonstrada entre a conta OEM e APIs de credenciais Midea.

## Verificação

318 verificações locais (13 + 26 + 27 + 72 + 99 + 19 + 27 + 35). Cobrem recuperação após OFFLINE transitório ou repetido, estado intermediário, identidade, retenção de histórico e bloqueios de início direto. Compilação e assinatura locais, certificado da versão 7 comparado com o da versão 8. Testes físicos desta versão ainda pendentes. Consulte o roteiro em README.md. O fluxo manual de Actions não foi acionado.

[Saúde de dispositivos](https://developer.smartthings.com/docs/devices/health/) · [Comandos oficiais](https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference) · [Vínculo POWERbot-E](https://www.samsung.com/br/support/home-appliances/como-configurar-o-powerbot-e-com-o-seu-celular-e-o-smartthings/)

---

# Beta 0.7 · Samsung POWERbot-E VR05R5050WK/AZ

## Limite atual

Descoberta automática e teste TCP não precisam de acesso à nuvem. O teste conecta e fecha a porta do único candidato compatível sem transmitir dados da aplicação. Não há prova de identidade nessa etapa. A família robot_b8, V3, subtipo 2 e TCP 6444 formam o perfil observado neste aparelho. A identificação é provável. O nome exato, a equivalência com i5 SR e a variante de telemetria não podem ser determinados pelo prefixo.

O proprietário confirmou que o robô só está vinculado ao POWERbot-E e ao SmartThings. Não há vínculo conhecido na Midea. A documentação Samsung descreve o login POWERbot-E e o vínculo de parceiro no SmartThings. Não foi encontrada delegação oficial dessa sessão a um cliente LAN de terceiros. Preservamos o cadastro e a rede doméstica. Não há reprovisionamento de rede, login não oficial, instalação do Valetudo ou recuperação de chaves de outros aplicativos.

## Comparação dos fluxos

| Etapa | Samsung POWERbot-E | Midea e referências | Decisão no Wall-E |
|---|---|---|---|
| Rede | Samsung documenta robot_b8_xxxx. res/zS.xml exibe esse exemplo. APRobotWifiTipsActivity.queryRobotApConnect e APTransDataViewModel.configWifi referenciam ProductBean.getSsidPre. | midea_b8 relatado na avaliação de 04/06/2021 e em dispositivos da família. A análise do SmartHome não isolou um filtro literal completo. | Busca LAN primeiro. Lista opcional dos prefixos observados recentemente pelo Android, sem armazenar SSID ou trocar de rede. |
| Modelo | Configuração pela ficha do produto e parâmetros de AP. | Família B8 inclui variantes legada e moderna. Nome comercial não decide o formato. | Apenas robot_b8, V3, subtipo 2, TCP 6444 participa da prova TCP automática. Múltiplos candidatos impedem seleção silenciosa. |
| Proprietário | LoginViewModel.login3X indica AccountService.loginWithAccount. authVerifyCode, callWithLoginId e updateDeviceToken fazem parte da superfície do SDK. FirebaseMessaging.getToken também aparece. | O config_flow de Midea AC LAN separa login na nuvem, obtenção das chaves por aparelho e teste de conexão local. | Nenhum token de notificação, login ou SmartThings é tratado como chave V3. |
| Configuração e vínculo | MSDeviceConfigManager expõe métodos de início, retomada e parada. MSmartUserDeviceManager contém activeDevice, getDeiceBindInfo, getDeviceUserList e confirmDeviceInvitation. | SmartHome contém referências a APConfig, BLE e mSmart. As credenciais de um serviço não provam vínculo no outro. | Reutiliza o Wi-Fi já configurado. Não envia senha, solicita transferência ou convida usuários. |
| Sessão | MSDeviceDirectConnection inclui getBindCode e getConnectionType como referências, além de consulta de autorização. Há referências BLE na mesma área. | TCP V3 no Midea Local exige credenciais por aparelho e sessão validada. | Conexão testada sem credenciais primeiro. Para ler, exige par local autorizado, verifica resposta e deriva sessão efêmera. Cofre Keystore com gravação opcional após sucesso. |
| Estado e atuação | Consulta de estado, analyseStatus, getControlCmdWithParam, bibliotecas Lua e mSmart sugerem conversão por perfil. | Midea Local e Valetudo concordam com os offsets de leitura da variante legada. Valetudo opera em arquitetura distinta. | Só consulta B8 de leitura. Nenhum comando de movimento local sem perfil e validação física. |
| Eventos | Paho, getMqttBroker, handlePushMessage e addStatusChangeListener são indícios de múltiplas rotas. | Há MQTT no SmartHome e uma ponte MQTT no Valetudo. Não se demonstrou um broker Samsung acessível a terceiros. | Reconhece evento legado se recebido durante a leitura. Não assina tópicos OEM nem anuncia eventos em tempo real. |

A análise de referências de DEX em tools/wifi_evidence.py é um índice de candidatos. Pode haver falsos positivos ao percorrer as instruções. O DEX principal do SmartHome examinado contém apenas três definições de classe no índice padrão, apesar do grande volume de texto. Não se conclui ausência de recursos pela falta de referências. As etapas acima são reconstrução estática apoiada por documentação pública, sem captura da sessão do usuário. Termos como BindCode e DeviceToken não comprovam o fornecimento de Token e Key V3.

## Identificação do formato

Protocol trata a descoberta e a autenticação. LocalStatus abre o envelope V3 e valida tamanho, assinatura da sessão, integridade interna, identificador do aparelho, família e soma de verificação. Em seguida reconhece o formato observado. Não se enviam comandos alternativos em caso de formato desconhecido.

| Resposta | Estado e bateria no corpo, base zero | Diagnóstico |
|---|---|---|
| Consulta 32 01 | 2 e 12 | LEGACY_3201 |
| Evento 42 | 1 e 11 | LEGACY_42_EVENT |
| AA 01 | sem interpretação | AA01_UNSUPPORTED |
| Outro B8 válido | sem interpretação | UNKNOWN_B8 |

O valor de bateria deve estar entre 0 e 100 e o código de estado dentro da tabela conhecida. A classificação descreve o quadro recebido, não certifica o firmware. Sem reply autenticado, o formato continua UNVERIFIED. O monitoramento opcional em primeiro plano faz consultas a cada 30 segundos por até dez minutos e limita reconexões na mesma rede. A troca de rede exige nova autorização da sessão. A identificação local não depende de SmartThings. Os controles da nuvem continuam separados.

## Licenças e fontes

A implementação é Java própria. Não foram incorporados código OEM, imagens, bibliotecas ou trechos dos repositórios de referência. Os projetos Midea Local e Midea AC LAN indicam MIT e o Valetudo indica Apache-2.0. Foram consultados os formatos e as diferenças de arquitetura. Não se instalou Valetudo. A discussão 238 relata dificuldades com B8. O assunto de 364 é TSmartLife, não uma autorização para Samsung.

- https://github.com/midea-lan/midea-local
- https://github.com/midea-lan/midea-local/discussions/238
- https://github.com/wuwentao/midea_ac_lan
- https://github.com/wuwentao/midea_ac_lan/blob/main/doc/B8.md
- https://github.com/wuwentao/midea_ac_lan/issues/364
- https://github.com/Hypfer/Valetudo
- https://www.samsung.com/br/support/home-appliances/como-configurar-o-powerbot-e-com-o-seu-celular-e-o-smartthings/
- https://www.samsung.com/br/vacuum-cleaners/robot/robot-vr05r5050wk/
- https://github.com/midea-lan/midea-local/blob/main/midealocal/devices/b8/message.py
- https://github.com/midea-lan/midea-local/blob/main/midealocal/devices/b8/message_v2.py
- https://github.com/wuwentao/midea_ac_lan/blob/main/custom_components/midea_ac_lan/config_flow.py
- https://github.com/Hypfer/Valetudo/blob/master/backend/lib/msmart/BEightParser.js
- https://developer.android.com/develop/connectivity/wifi/wifi-permissions

## Validação da entrega

264 verificações locais (13 + 26 + 27 + 72 + 80 + 19 + 27). Compilação e assinatura locais com certificado comparado à 0.6. A descoberta anterior foi confirmada pelo proprietário na rede doméstica. O teste TCP automático da 0.7, o modo offline do POWERbot-E, a sessão V3, a interpretação de dados reais e a execução física ainda precisam do Galaxy e do Samsung. Não houve comando enviado nem alteração de firmware, pareamento ou cadastro.

---

# Beta 0.6 · Relatório de integração

## Resultado físico documentado

Na Beta 0.5 às 20h01min13s o usuário solicitou STOP. HTTP 200, ACCEPTED e robô continuou andando. Resultado físico informado pelo proprietário **não executado**. A rota não estava registrada na 0.5. Não é possível atribuir com certeza a falha ao adaptador, à nuvem OEM, à ausência de entrega ou à interpretação do modo. A 0.6 registra a rota, status HTTP, resposta normalizada, ausência de confirmação direta e observação manual. Após a tentativa, faz leituras de estado, nunca repete o POST de atuação. Uma atualização de atributo não comprova causalidade. A operação stop pode representar modo de limpeza em perfis antigos.

## Arquitetura e matriz

| Fonte | Identificação e acesso | Leitura | Atuação |
|---|---|---|---|
| Wi-Fi local | Protocol usa descoberta UDP e V3 em TCP 6444 com par próprio do aparelho | LocalStatus consulta única B8 legado somente após autenticação, integridade, identidade e formato conferidos. Interpretação experimental | Bloqueada sem perfil comprovado |
| Fabricante | mSmart, consulta direta e MQTT são candidatos | Sem API OEM autorizada para este aplicativo | Não habilitada |
| SmartThings | Profile e Cloud com token do proprietário | Reading distingue consulta, movimento e bateria | Trial exige confirmação, saúde, identidade e compatibilidade. start, pause, goHome ou alternativas conforme matriz da 0.5 |

A descoberta e a consulta local funcionam sem chamar SmartThings. Não há troca de transporte para reenviar comandos. Uma leitura B8 experimental é apresentada separadamente. A seleção automática como fonte principal aguarda a confirmação do formato do subtipo. O socket da leitura é encerrado ao terminar. O diagnóstico local mostra fase, latência, horário e reconexões. O teste de autenticação sem leitura mantém a política de reconexão limitada. A nuvem opcional mantém seu próprio ciclo.

## Comparativo de configuração e autenticação

tools/wifi_evidence.py e tools/compare_oem.py fazem inventário estático sem extrair segredos. No POWERbot-E, res/zS.xml tem o texto robot_b8_xxxx. Referências candidatas a robot em APTransDataViewModel.configWifi e a midea_ em APRobotWifiTipsActivity.queryRobotApConnect indicam tratamento pelo aplicativo. MSDeviceApConfigParams expõe parâmetros de AP e roteador. MSDeviceDirectConnection contém consulta de autenticação, início de autorização e escuta de estado. libmsmart.so arm64 tem referências a Lua. No SmartHome analisado não há .so embutida. DEX contém mSmart, APConfig, referências a configuração BLE e Paho. Os nomes de assets com b8 incluem trechos de hashes. Nada disso prova igualdade de SDK ou regras de vínculo. Não foi determinado o filtro exato do prefixo completo no SmartHome. O sufixo B8 e o subtipo não identificam sozinhos i5, i5 SR, i5C, ConnectGyro ou VR05R5050WK/AZ.

A referência pública Midea LAN requer conta proprietária compatível à qual o aparelho já esteja vinculado para a obtenção das credenciais. O vínculo POWERbot-E ou SmartThings não comprova essa autorização. Não foi comprovado fornecimento de Token/Key pelo AP. Sem credenciais V3, avançar com autorização oficial do fabricante para o OEM ou integração autorizada de conta já vinculada. Não migrar o pareamento. A consulta B8 implementada em Java segue o formato público de consulta legado. Não se importou código dos APKs ou de bibliotecas de terceiros.

[Referência de conta Midea](https://github.com/wuwentao/midea_ac_lan) · [Formato B8](https://github.com/midea-lan/midea-local/blob/main/midealocal/devices/b8/message.py) · [Transporte](https://github.com/midea-lan/midea-local/blob/main/midealocal/packet_builder.py)

## Verificações finais e roteiro físico

253 verificações Java, incluindo 16 adicionais de sessão e quadros B8 em laboratório. Cobrem assinatura de sessão, identidade divergente, integridade, resposta truncada e limites de bateria. Nenhum teste de laboratório comprova compatibilidade OEM. Mesmo pacote, certificado e cofre da 0.5. No Galaxy testar atualização, retomada, bloqueio de tela, perda e retorno do Wi-Fi, descoberta sem dados móveis e recuperação após reinicialização normal quando ocorrer. Com credenciais autorizadas, comparar leitura direta com o aparelho parado e depois em movimento pelo original. Sem credenciais testar somente descoberta. Validar comandos individualmente, em área livre, sem repetir o STOP que falhou. Anotar rota, hora e efeito. Não houve captura de rede nem execução física nesta compilação.

---

# Beta 0.6 · Telemetria e validade dos dados

## Evidência física da 0.4

Em 15/12/2026 o usuário viu o robô em limpeza enquanto a tela mostrava carregando e 99%. Entre o último registro exibido às 19h29min53s e a consulta às 19h58min12s passaram 1.699 segundos. O teste confirma divergência do movimento. Ele não determina a porcentagem real nem mede a latência completa. O horário agregado podia vir de outro atributo.

## Causa identificada e hipóteses

A tela antiga mantinha o último valor no destaque mesmo vencido. Também priorizava movimento sem comparar sua data com a operação. A 0.6 escolhe o registro recente mais novo entre movimento e operação, reavalia a validade no vencimento sem chamar a rede e trata a bateria à parte. Cache e dispositivo sem saúde online confirmada não alimentam o destaque. O histórico conserva a origem e a hora. A chegada de bateria sozinha não confirma atualização de movimento.

O GET de status consulta a nuvem. O comando refresh só é oferecido se declarado e exige consentimento. Uma aceitação não prova resposta do robô. A tela volta a consultar automaticamente. Para distinguir falha de consulta de ausência de novo evento, comparar dois diagnósticos com o app aberto. statusReads crescente com robotCleanerMovement age_s crescente indica que a nuvem continuou retornando um registro antigo. refresh indica a aceitação ou o avanço do estado. Se statusReads não crescer, verificar conectividade, sessão, pausa e recuo após falha. Não foi demonstrado se a origem do atraso está no equipamento, na integração OEM ou na plataforma SmartThings.

## Transporte e eventos

Nova inspeção estática nos DEX encontrou referências a Eclipse Paho, MqttClient e MqttCallback nos dois aplicativos. POWERbot-E contém Country.getMqttBroker, MqttDao.createCert, MSmartSDK.handlePushMessage, MSDeviceDirectConnection.queryAuthStatus, queryDeviceStatus e addStatusChangeListener. Essas referências não identificam o transporte em uso nesta unidade. Não se confirmou tópico MQTT, formato de evento ou concessão de credenciais para clientes externos. Uma referência a getDeviceToken não demonstra equivalência com o par local V3. Não houve captura do tráfego físico nem uso de segredos dos aplicativos. A leitura local requer credenciais V3 do usuário. O subtipo 2 ainda precisa de validação de consulta e resposta antes do uso como fonte.

O SmartThings oferece eventos por assinatura com integração registrada e webhook. Um receptor externo e sua autorização ainda não estão configurados. Eventos não recuperam uma alteração que a integração OEM nunca publicou. Não foi criado serviço externo ou contratado recurso pago.

[Eventos SmartThings](https://developer.smartthings.com/docs/service-integrations/subscribe-to-events) · [Fluxo de autorização](https://developer.smartthings.com/docs/service-integrations/architecture-and-auth-flow) · [Capacidades](https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference) · [B8](https://github.com/wuwentao/midea_ac_lan/blob/main/doc/B8.md)

## Validação

Na etapa inicial foram 237 verificações locais incluindo 19 novas de validade, diferença de 1.699 segundos, atualização isolada da bateria e vencimento com relógio controlado. Mesma assinatura da 0.5 e versão 6. A instalação e a observação do movimento real continuam pendentes. Nenhum comando foi enviado ao equipamento durante a compilação e os testes.

---

# Beta 0.5 · Controle supervisionado

O usuário observou 99% de bateria e bloqueios por dados antigos na 0.4. O perfil descrito é compatível com a rota antiga. A seleção real ocorre com os dados do dispositivo e independe dessa hipótese.

## Política implementada

Os controles comuns mantêm os limites de 45 segundos para a consulta e cinco minutos para o atributo. O teste em Controle é por ação e nunca fica ligado. Permite atributos antigos com data válida quando a consulta tem até 90 segundos. A confirmação presencial expira após 30 segundos. O envio exige nova consulta de perfil, estado e saúde ONLINE dentro de 30 segundos após confirmar. Verifica ID, nome, conjunto de capacidades, rota, rede ativa e permanência em primeiro plano. Alterações de rede, sessão ou foco invalidam a tentativa antes do envio. Uma solicitação já transmitida não pode ser retirada.

| Perfil | Rota supervisionada |
|---|---|
| robotCleanerOperatingState | start, pause ou goHome somente na lista atual e na lista geral quando presente |
| robotCleanerMovement com robotCleanerCleaningMode | setRobotCleanerCleaningMode(auto) ou setRobotCleanerCleaningMode(stop) para o perfil compatível |
| robotCleanerMovement | setRobotCleanerMovement(homing) para retorno |
| operationalState em aspirador compatível | pause ou stop se supportedCommands declarar o comando e o estado permitir |

A escolha de auto pode apenas mudar o modo. O valor pause em movimento não é autorização para escrever esse valor. A parada é separada. Não há tentativas alternativas automáticas. O intervalo de 15 segundos para repetir a mesma ação não impede tentar parar após iniciar.

A aplicação valida acesso de leitura, recusa anterior e declaração de execução pelo operador. Não foi identificado um método oficial de testar previamente o escopo de execução de um PAT sem realizar operação. A Samsung autoriza o POST. HTTP 401 exige renovação. HTTP 403 no comando impede outro envio até reconexão. A tela registra hora, ação, HTTP, estado da API em lista restrita e resposta do operador para a última tentativa. UNKNOWN representa resposta ausente ou não reconhecida. Nem ACCEPTED nem COMPLETED atestam movimento. A observação é manual.

## Comunicação direta

A documentação comunitária B8 descreve work_status, battery_percent e tempo de trabalho. Isso não confirma compatibilidade do subtipo 2 OEM. Não foi identificado fluxo oficial de emissão de Token e Key V3 para este modelo pelo SmartThings. A descoberta e o teste local com credenciais próprias permanecem disponíveis. Bateria e estado exibidos continuam vindo da nuvem. Firmware e pareamento não são modificados.

## Validação

218 verificações Java locais (13 + 26 + 27 + 72 + 80) com dados controlados. Cobrem atributos antigos, estados inseguros, dispositivo diferente, limites de confirmação, recusa de duplicação, argumentos e respostas. Comparados nomes do cofre, preferências e pacote. Verificada assinatura v2 e mesmo certificado da 0.4, versionCode 4 para 5. Compilação local conforme README. Sem envio real de comandos ou teste instrumental no celular. Confirmar no Galaxy a atualização, sessão, interrupção por bloqueio e execução física de cada rota.

[SmartThings](https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference) · [Permissões](https://developer.smartthings.com/docs/getting-started/authorization-and-permissions) · [Referência B8](https://github.com/wuwentao/midea_ac_lan/blob/main/doc/B8.md) · [Discussão B8](https://github.com/midea-lan/midea-local/discussions/238)

---

# Beta 0.4 · Evidências e limites

## Controles

A Beta 0.3 não enviava os três comandos. Vincular uma conta não demonstrava permissão de execução. A 0.4 lê o perfil main, status e saúde. Requer ONLINE, consulta de até 45 segundos, estado relevante de até cinco minutos e nova consulta antes do envio. O controle pode ficar visualmente disponível entre consultas e o toque é revalidado. O intervalo mínimo entre tentativas de comando é de 15 segundos. HTTP 401 pede renovação e 403 no teste bloqueia novos comandos até reconectar. O aplicativo não consegue ampliar o escopo de um PAT. O servidor decide a autorização. A resposta da API e a observação física do usuário são distintas.

| Perfil anunciado | Condição para teste | Operação |
|---|---|---|
| robotCleanerOperatingState | supportedOperatingStateCommands inclui a ação, supportedCommands também se presente, estado coerente | start, pause ou goHome |
| robotCleanerMovement sem perfil operacional moderno | cleaning, pause ou idle | setRobotCleanerMovement(homing) |
| Movimento e robotCleanerCleaningMode sem perfil moderno | idle ou charging e modo stop | setRobotCleanerCleaningMode(auto), teste de modo automático sem garantia de início |

O perfil moderno tem precedência. Nenhuma tentativa alternativa automática. stop não equivale a pause. O perfil particular deste aparelho precisa ser confirmado no diagnóstico da 0.4. Não houve chamada de controle ao robô físico. O último valor pode continuar antigo mesmo depois de refresh. Não inferir a bateria de um ícone.

## Transporte e autenticação

tools/telemetry.py consultou vocabulário fixo nos DEX dos dois APKs originais. Ambos contêm queryAuthStatus, queryDeviceStatus, getControlCmdWithParam e mapData. Somente o SmartHome apresentou neste recorte cleanMode, fanSpeed, goHome, waterLevel, waterTank e zigzag. Correspondência textual não identifica um comando B8 ou comprova capacidade. O subtipo 2 foi informado por descoberta no aparelho. Não há parâmetros confirmados para envio local, dados de sensores, área, duração ou percurso. Descoberta e teste de autenticação V3 com credenciais fornecidas não dão telemetria. A nuvem continua necessária para as leituras. Nenhum segredo foi extraído.

## Testes locais e testes pendentes

137 verificações Java (13 + 25 + 27 + 72) com respostas de teste e relógio controlado. Incluem retomada após 1, 5 e 15 minutos, mudanças de visibilidade e rede, expiração, limites de idade, alertas e seleção de comandos. Verificados estaticamente nomes do cofre e preferências, pacote e ausência de chamadas diretas de log. APK verificado com o mesmo certificado da 0.3. Não houve emulador ou celular conectado.

No Galaxy S25 Ultra, testar atualização preservando nome, tema e cofre. Selecionar uma vez e minimizar por 1, 5 e 15 minutos. Bloquear, desbloquear, fechar e abrir. Desativar e restaurar Wi-Fi, alternar com dados móveis. Verificar nova consulta sem comando repetido, ausência de alerta falso, retomada após token inválido e efeito físico de cada ação. Medir consumo de bateria, dados e memória no aparelho e comportamento do JobScheduler em repouso. Esses resultados continuam pendentes.

## Beta 0.5

Priorizar relatório real de capacidades, integração OAuth registrada com retorno autorizado e renovação segura, widget com dados datados e confirmação, eventos de manutenção e fim de ciclo com semântica comprovada. Investigar canal local autorizado, prioridade local com alternativa de nuvem, sucção, água, direção e mapas. Validar Android 17 e permissão de rede local ao elevar target. Antes da loja, revisar identidade, política de privacidade, assinatura de produção, testes instrumentados e AAB.

[Capacidades SmartThings](https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference) · [Escopos](https://developer.smartthings.com/docs/service-integrations/app-setup) · [OAuth](https://developer.smartthings.com/docs/service-integrations/token-management) · [Agendamento Android](https://developer.android.com/reference/android/app/job/JobInfo.Builder) · [Rede local](https://developer.android.com/privacy-and-security/local-network-permission)

---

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

