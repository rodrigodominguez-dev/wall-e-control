# Wall-E Control

**Interoperabilidade em IoT e confiabilidade de comandos em um robô aspirador**

[Rodrigo Dominguez](https://github.com/rodrigodominguez-dev) · Análise e Desenvolvimento de Sistemas · Universidade Católica de Brasília (UCB)  
Projeto independente de portfólio acadêmico · Android e Java · Engenharia reversa para interoperabilidade · Beta 0.10

[Estudo comparativo](ESTUDO.md) · [Dados de campo](ensaios.csv) · [Código Android](src) · [Testes](tests) · [Versões experimentais](https://github.com/rodrigodominguez-dev/wall-e-control/releases)

## O que acontece depois que a API aceita um comando?

Em um ensaio com o Samsung POWERbot-E VR5000, o servidor aceitou um pedido de parada e o robô continuou andando. O projeto investiga como um aplicativo Android pode comunicar essa divergência ao usuário e evitar que ele confunda uma resposta da nuvem com a execução de uma tarefa.

O protótipo registra separadamente a resposta HTTP, a data de cada leitura do SmartThings e o resultado observado pelo operador. Uma segunda frente investiga a comunicação na rede doméstica pelo protocolo B8 V3.

## Aplicativos analisados

| Objeto de estudo | Versão analisada | Questão investigada |
|---|---|---|
| [Samsung POWERbot-E](https://play.google.com/store/apps/details?id=com.midea.app.oem) | 2.2.1 | Como o aplicativo reconhece o equipamento, vincula a conta e consulta o estado? |
| [Midea SmartHome](https://play.google.com/store/apps/details?id=com.midea.ai.overseas) | 3.21.0 | Quais elementos de configuração e transporte aparecem também no aplicativo da Samsung? |

As [fichas dos dois aplicativos](ESTUDO.md#amostras) identificam os APKs por pacote, versão, tamanho e SHA-256. O repositório distribui a implementação própria e os instrumentos de análise. Os aplicativos de terceiros permanecem com seus respectivos distribuidores.

## Resultados no equipamento

O estudo acompanhou um **VR05R5050WK/AZ** e um **Galaxy S25 Ultra**. Os registros abaixo resumem os ensaios do Wall-E Control de 15 de dezembro de 2026. Cada tentativa foi classificada pela observação do operador.

| Operação | Ensaios registrados | Resultado físico |
|---|---|---|
| Iniciar limpeza | 0.7 e 0.9 | O robô iniciou a limpeza nas duas tentativas. |
| Parar | 0.5 e 0.9 | O robô continuou em movimento nas duas tentativas. |
| Voltar à base | 0.9 | O operador não observou o retorno. |

No POWERbot-E original, o retorno à base funcionou em outro momento. O ensaio não isolou qual transporte foi usado. A descoberta local identificou `robot_b8`, V3, subtipo 2 e TCP 6444. A autenticação local do equipamento continua pendente. A Beta 0.10 acrescenta diagnóstico e aguarda validação física.

## Arquitetura

```mermaid
flowchart LR
    A[Aplicativo Android] --> B[Controle de sessão e permissões]
    B --> C[API SmartThings]
    C --> D[Leituras por atributo]
    D --> E[Histórico e diagnóstico]
    F[Observação do operador] --> E
    A --> G[Descoberta UDP]
    G --> H[Teste TCP 6444]
    H -. exige credenciais próprias .-> I[Leitura B8 experimental]
```

- [Panel](src/Panel.java) coordena a reconexão e as consultas. [Trial](src/Trial.java) verifica perfil, estado e autorização antes do envio.
- [Reading](src/Reading.java) avalia cada horário e identifica mudanças posteriores ao comando. [Journal](src/Journal.java) guarda a observação física.
- [Protocol](src/Protocol.java) e [LocalStatus](src/LocalStatus.java) tratam a descoberta, a sessão experimental e a validação dos quadros B8.
- [Vault](src/Vault.java) protege os dados salvos com AES-GCM e Android Keystore. O servidor [OAuth](broker.mjs) é um protótipo de laboratório, inativo no APK publicado.

## Como reproduzir

Para conferir os resultados da tabela a partir do CSV, execute com Python 3.11 ou superior, na raiz do projeto.

```bash
python verificar_ensaios.py
```

Para testar a descoberta com dados de laboratório, use um JDK 17 ou 21. O teste do servidor requer Node.js e usa um provedor local de teste. Nenhuma dessas etapas envia comandos ao aspirador.

```bash
javac --release 8 -encoding UTF-8 -d out/tests src/Protocol.java tests/Test.java
java -cp out/tests dev.reviva.robot.Test
node broker.test.mjs
```

Para compilar o Android em Linux, configure `ANDROID_HOME`, SDK 35, Build Tools 35.0.0, JDK 17, Bash, zip e OpenSSL. Execute `bash build.sh`. O [fluxo manual do GitHub Actions](.github/workflows/android.yml) usa o mesmo script. A chave de teste é descartável e não atualiza as versões assinadas da série beta.

A verificação local da Beta 0.10 somou **346 verificações Java** em oito classes, além do teste do servidor e da verificação do APK. Os comandos acima executam apenas um subconjunto. O [estudo](ESTUDO.md) detalha a cobertura e as limitações.

## Documentação e uso responsável

- [Estudo de caso e referências](ESTUDO.md)
- [Comunicação, autenticação e protocolo de teste da Beta 0.10](COMUNICACAO.md)
- [Caderno técnico das versões anteriores](ANALISE.md)

Use apenas equipamentos próprios ou autorizados. Não publique credenciais, arquivos de assinatura ou capturas de conta. O aplicativo é experimental. Mantenha supervisão presencial nos testes de movimento e não dependa da parada remota.

Projeto pessoal desenvolvido com apoio de IA na programação e na documentação. O proprietário realizou os ensaios físicos. A menção à UCB identifica o curso do autor. O projeto não representa a universidade, a Samsung ou a Midea.
