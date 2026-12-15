# Wall-E Control • Beta 0.2

Aplicativo independente para Android 9 ou superior. Instala em paralelo à 0.1 com o pacote dev.reviva.robot.beta e outra chave experimental. O teste físico da 0.1 confirmou descoberta de robot_b8 V3, subtipo 2, TCP 6444. A 0.2 aguarda validação física.

## Teste recomendado sem credenciais locais

1. Mantenha o pareamento e o aplicativo original. Use a mesma rede Wi-Fi e toque em **Buscar na rede local**. A descoberta não autentica o dispositivo.
2. Se o robô já aparecer no SmartThings, abra **Gerar token no site da Samsung**. Entre apenas no site da Samsung e gere um PAT com leitura de dispositivos (r:devices:*), sem controle. O PAT pessoal vale 24 horas. Não o envie em mensagens ou capturas.
3. Em **Consultar SmartThings**, informe o PAT e selecione o aspirador. O aplicativo consulta a primeira página de até 200 dispositivos e filtra os que anunciam recursos robotCleaner no componente main. Verifique a identidade pela conta. Não há associação automática entre nuvem e rede local.
4. Após resposta autenticada, a tela exibe somente atributos recebidos (bateria, movimento, modo ou estado) com carimbos de tempo quando disponíveis. Consultas HTTPS a cada 15 segundos enquanto a tela está aberta. A nuvem pode devolver dados antigos. HTTP 401 ou 403 encerra a consulta. Falha transitória após a primeira conexão gera nova tentativa em 30, 60 ou 120 segundos. A consulta inicial à lista requer repetição manual.
5. Se não aparecer aspirador compatível, anote apenas a mensagem. Não redefina nem remova o dispositivo. O PAT não substitui Token e Key V3.

## Canal local

Apenas para proprietário com o par V3 legítimo. O botão V3 aparece para a variante observada. A descoberta pode ser falsificada. Confira o IP no roteador e use somente em rede confiável. O token local é transmitido diretamente ao dispositivo sem TLS. O teste valida a resposta de autenticação, mantém o socket e repete o handshake após desconexão na mesma rede e endereço, até três vezes (2, 4 e 8 segundos). Rejeição explícita encerra a tentativa. Troca de Wi-Fi, nova busca ou saída da tela encerra a sessão. Não há consulta de estado local nem envio de comandos. A camada de controle está bloqueada. Uma conexão ociosa pode ser encerrada pelo firmware.

O armazenamento é opcional. AES-256-GCM com chave do Android Keystore, sem backup. Credenciais locais vinculadas ao identificador de descoberta e IP. Dados da nuvem separados. Para remover todos, toque em Apagar credenciais salvas. Revogue o PAT no portal da Samsung quando terminar. O aplicativo não consulta contas de terceiros, não registra segredos e não altera firmware.

## Compilação e validação

Execute bash build.sh com JDK 17, ANDROID_HOME, plataforma 35 e build-tools 35.0.0. O workflow manual gera outra assinatura. A versão distribuída foi compilada localmente com JDK 21, layoutlib, D8 e ferramentas de empacotamento offline. SHA-256 do APK 4972f4a23431b7c93df982278bb87a12e2ba930431ab18c64467f4e7e9e1c2ff.

13 verificações em tests/Test.java e 21 em tests/CloudTest.java. O segundo teste requer implementação funcional de org.json no classpath (layoutlib no teste local). O build.sh executa apenas a suíte local de protocolo. São verificações com dados de laboratório. Não testam o Android Keystore, os servidores, a reconexão física ou o robô. Consulte ANALISE.md para as evidências.
