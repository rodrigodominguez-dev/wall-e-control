# Quando a nuvem aceita e o robô não responde

**Estudo de caso sobre interoperabilidade entre aplicativos Android e um aspirador conectado**

Rodrigo Dominguez · Análise e Desenvolvimento de Sistemas · Universidade Católica de Brasília · Dezembro de 2026

[Projeto](README.md) · [Dados de campo](ensaios.csv) · [Protocolo técnico](COMUNICACAO.md)

## Resumo

O estudo investiga se a aceitação de comandos pela API SmartThings permite inferir o comportamento de um aspirador Samsung POWERbot-E VR5000. O trabalho combina análise estática de dois aplicativos Android com ensaios exploratórios em um aparelho. Em três tentativas, a API retornou HTTP 200 e ACCEPTED sem que o operador observasse a ação solicitada. Esse resultado fundamentou uma decisão de projeto. O aplicativo registra separadamente o aceite do servidor, a atualização dos sensores e a observação humana.

**Palavras-chave** · Internet das Coisas · engenharia reversa · Android · interoperabilidade · telemetria

## 1. Questões de pesquisa

1. Quais indícios sustentam a hipótese de que os dois aplicativos compartilham componentes de comunicação?
2. Uma resposta de aceitação do servidor é suficiente para classificar uma ação como executada?
3. É possível reutilizar o pareamento existente para consultar o equipamento pela rede local?

## Amostras

### Samsung POWERbot-E

[Distribuição oficial no Google Play](https://play.google.com/store/apps/details?id=com.midea.app.oem)

| Campo | Identificação da amostra |
|---|---|
| Pacote | `com.midea.app.oem` |
| Versão | 2.2.1 |
| Tamanho | 22.380.719 bytes |
| SHA-256 | `f8cd024f381c8c1b6c540d65e50be2312a05cba13f81d236ef2e95bb03384aff` |

O recurso XML identificado como `res/zS.xml` apresenta o padrão de configuração `robot_b8_xxxx`. O inventário encontrou referências ao prefixo do SSID em rotinas relacionadas à configuração Wi-Fi. A chamada de login da conta e a atualização de um token associado ao Firebase aparecem em caminhos distintos. Não se encontrou evidência suficiente para usar esse token de notificações na autenticação local V3.

### Midea SmartHome

[Distribuição oficial no Google Play](https://play.google.com/store/apps/details?id=com.midea.ai.overseas)

| Campo | Identificação da amostra |
|---|---|
| Pacote | `com.midea.ai.overseas` |
| Versão | 3.21.0 |
| Tamanho | 226.631.811 bytes |
| SHA-256 | `5ad9e745cc247f048707e598f8d41ffcfbc5c66a9d2b5cbb856085972fc4fdf2` |

O inventário encontrou referências a configuração por ponto de acesso, Bluetooth Low Energy e componentes mSmart. O índice padrão do DEX principal apresentou somente três classes definidas. Essa limitação reduz a cobertura da análise. Não foi possível identificar a regra completa de aceitação de redes `midea_b8` ou demonstrar que o aplicativo aceitaria a conta do POWERbot-E.

Os tamanhos e resumos digitais vieram do [inventário original](ANALISE.md). Uma instalação atual da loja pode fornecer versão ou empacotamento diferente. Os links identificam os produtos e não garantem acesso às versões estudadas.

## 2. Método

**Análise estática.** Foram inventariados o manifesto, recursos e nomes de classes e métodos presentes nos DEX. A pesquisa em recursos XML foi analisada separadamente da contagem de termos em DEX e bibliotecas. Assim, um exemplo de SSID no XML pode estar ausente da pesquisa textual em outros arquivos. Nomes de métodos são indícios de implementação. A chamada efetiva de um método para o modelo em estudo requer evidência adicional.

**Estudo de campo.** Um operador utilizou o Galaxy S25 Ultra com Android 17 e o aspirador VR05R5050WK/AZ já pareado. Os relatos distinguem a resposta do serviço e o comportamento visível. Os horários são de Brasília e os campos vazios indicam dados não informados. A observação do POWERbot-E original tem precisão de minuto. Os horários dos demais ensaios têm precisão de segundo. O CSV é uma transcrição dos relatos e não contém capturas de tráfego.

**Critério de classificação.** Executado indica que o operador viu o efeito. Sem resposta indica que ele não viu a ação solicitada no período observado. Uma reação posterior é possível. A ausência de relato não foi convertida em falha. O retorno pelo aplicativo original foi analisado separadamente.

## 3. Comparação técnica

| Camada | POWERbot-E | SmartHome | Interpretação |
|---|---|---|---|
| Configuração | Exemplo robot_b8 no XML e referências a APConfig | APConfig e BleWifiConfig | Existe vocabulário comum. A troca de prefixo não resolve a autorização. |
| Identidade | Conta do parceiro e funções de vínculo | Referências a acesso e renovação de token | Não há demonstração de credenciais intercambiáveis. |
| Comunicação | Consulta, composição de comandos e conexão direta | Funções de consulta e envio de controle | O conjunto de operações pode variar por perfil de produto. |
| Eventos | Paho e referências a broker MQTT | Referências a MQTT e assinatura de eventos | O protocolo ativo durante os ensaios não foi isolado. |
| Recursos | Referências a estado, autorização e mapa | O inventário também encontrou termos de água, sucção e zigue-zague | Presença de texto em um app multimodelo não valida um recurso no Samsung. |

**Resultado local.** A descoberta registrou a família robot_b8, subtipo 2, transporte V3 e porta 6444. O transporte V3 e o formato das mensagens B8 são problemas diferentes. O projeto mantém uma consulta experimental de leitura condicionada a credenciais próprias. A descoberta não comprova a variante B8 nem a identidade do fabricante físico. A equivalência com o Midea i5 SR permanece hipótese.

## 4. Resultados e discussão

Houve cinco tentativas no Wall-E Control e uma observação comparativa no POWERbot-E. Quatro das cinco tentativas no protótipo têm aceite da API documentado. Dessas quatro, uma teve execução confirmada e três não apresentaram resposta física. O segundo CLEAN teve confirmação física, mas o relato não especificou a resposta HTTP. Essas contagens não constituem estimativa de confiabilidade da plataforma.

Na Beta 0.9, o registro mais recente era das 20h50min50s. STOP foi enviado 26 segundos depois e HOME, 47 segundos depois. Às 20h51min57s, o registro mais recente ainda antecedia ambos. Ele não poderia confirmar nenhuma das duas ações. Como o aplicativo mostrava o maior horário entre atributos, também era possível exibir bateria recente sem conhecer o movimento atual.

A Beta 0.10 passou a mostrar horários separados e a acompanhar leituras posteriores ao envio sem repetir o comando. Mesmo um registro compatível pode ter sido causado por outra intervenção. Por isso o histórico mantém a confirmação do operador separada.

## 5. Reprodutibilidade

Em ambiente isolado, coloque cópias próprias e autorizadas dos dois APKs fora do repositório. Os nomes abaixo são convenções locais. Execute com Python 3.11 ou superior a partir da raiz.

```bash
python tools/inspect_apk.py ../amostras/POWERbot-E.apk ../amostras/SmartHome.apk
python tools/compare_oem.py ../amostras/POWERbot-E.apk ../amostras/SmartHome.apk
python tools/wifi_evidence.py ../amostras/POWERbot-E.apk ../amostras/SmartHome.apk
python tools/telemetry.py ../amostras/POWERbot-E.apk ../amostras/SmartHome.apk
python verificar_ensaios.py
```

O primeiro script calcula SHA-256. Se o resultado divergir das fichas, registre uma nova amostra. Os demais scripts pesquisam termos e referências candidatas. Consulte o [caderno de análise](ANALISE.md) para as limitações de cada etapa.

| Verificação local na versão 0.10 | Quantidade |
|---|---:|
| Descoberta e protocolo | 13 |
| API da nuvem | 26 |
| Leitura e validade temporal | 27 |
| Sessão, rede e comandos | 72 |
| Comandos supervisionados | 99 |
| Telemetria | 19 |
| Formatos locais | 27 |
| Saúde, histórico e autorização | 63 |
| **Total de verificações Java** | **346** |

A contagem corresponde às asserções das oito classes em [tests](tests). A execução local utilizou JDK 21, compatibilidade Java 8 e a biblioteca layoutlib do Android Studio para JSON, com declarações auxiliares de compilação para APIs Android. O teste do servidor OAuth utiliza um provedor local substituto. Esses testes não executam ações físicas. A validação em campo da Beta 0.10 está pendente.

## 6. Limitações e ética

Um único equipamento, ensaios em versões diferentes, ausência de janela de observação uniforme e falta de registros internos do serviço impedem atribuir a causa a uma camada específica. A conectividade do aplicativo original sem internet ainda precisa de teste controlado. A implementação mantém o pareamento e o firmware originais. As amostras proprietárias, credenciais e identificadores privados não integram o conjunto publicado.

O autor definiu os requisitos, acompanhou as iterações e realizou os ensaios físicos. A implementação e a organização dos documentos tiveram assistência de IA. O estudo é independente e não implica homologação institucional ou comercial.

## Referências técnicas

1. Samsung. [Configuração do POWERbot-E com SmartThings](https://www.samsung.com/br/support/home-appliances/como-configurar-o-powerbot-e-com-o-seu-celular-e-o-smartthings/).
2. SmartThings Developers. [Catálogo de capacidades](https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference) e [gestão de tokens](https://developer.smartthings.com/docs/service-integrations/token-management).
3. Midea Local. [Implementação pública da família B8](https://github.com/midea-lan/midea-local/tree/main/midealocal/devices/b8) e [discussão técnica 238](https://github.com/midea-lan/midea-local/discussions/238).
4. Midea AC LAN. [Descrição do protocolo B8](https://github.com/wuwentao/midea_ac_lan/blob/main/doc/B8.md).
5. Valetudo. [Interpretador de mensagens B8](https://github.com/Hypfer/Valetudo/blob/master/backend/lib/msmart/BEightParser.js). Referência documental, sem instalação no equipamento.
6. Android Developers. [Android Keystore](https://developer.android.com/privacy-and-security/keystore).
