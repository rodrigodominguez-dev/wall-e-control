# Wall-E Control · Beta 0.10

[Baixar APK assinado](https://github.com/rodrigodominguez-dev/wall-e-control/releases/download/v0.10-beta/Wall-E-0.10.apk) · [Registro dos testes físicos e diagnóstico](ANALISE.md) · [Versão 0.9](https://github.com/rodrigodominguez-dev/wall-e-control/releases/tag/v0.9-beta)

Atualize sobre a Beta 0.9 sem desinstalar. Mesmo pacote dev.reviva.robot.beta, versão 10, mesmo certificado e cofre. Não há mudança de firmware ou de pareamento.

## Comunicação na 0.10

[Resultados físicos da 0.9, investigação de STOP e HOME, autorização e testes](COMUNICACAO.md)

O APK não ativa o login OAuth sem registro e servidor. Use o acesso salvo enquanto válido. O app retoma o aspirador vinculado e separa datas de bateria e movimento. Use Desconectar SmartThings para sair sem remover as credenciais locais. O controle continua via SmartThings. Não repita comandos sem resposta. O teste local é apenas de leitura.

346 verificações Java e teste de integração local do servidor passaram. A versão 0.10 aguarda teste físico. O servidor não foi implantado.

## Correção da 0.9

Se o SmartThings mantiver OFFLINE com a mesma data de mudança há pelo menos cinco minutos, aguarde duas consultas bem-sucedidas separadas por pelo menos dez segundos. Iniciar pode então oferecer uma tentativa presencial de CLEAN no perfil compatível. Confirme apenas perto do robô parado, em área livre. O comando pode atrasar ou falhar. Não repita. O app revalida identidade, perfil, estado e saúde antes de enviar. A data antiga não comprova que o serviço esteja errado. O modo de um toque continua exigindo ONLINE e dados recentes.

A descoberta também envia a consulta para o endereço de broadcast da sub-rede Wi-Fi privada em redes /16 a /30. Não há alteração de pareamento. A descoberta não substitui a autenticação local.

Em caso de HTTP 401, a 0.9 pausa as consultas e mantém a credencial criptografada para uma tentativa manual em Renovar acesso → Usar salvo. Se a versão anterior já apagou o token, insira um válido no próprio app.

## Primeiro uso

1. Aguarde a identificação da rede e a retomada do SmartThings. Se o token tiver vencido, renove apenas no portal Samsung e insira no próprio aplicativo.
2. Para o aspirador que já iniciou em modo automático no teste físico, abra Ajustes → SmartThings → Autorizar início com um toque. Confira o nome. Essa autorização é opcional, local e específica do dispositivo. Pode ser desativada no mesmo botão.
3. Com o caminho livre, use Iniciar em Início ou Controle. A indicação Um toque exige perfil compatível, SmartThings online e informação recente de espera ou carga. O aplicativo refaz as consultas antes de enviar. Um toque pode movimentar o robô imediatamente. Com dados antigos, quando elegível, o botão abre a confirmação presencial. Com conexão incerta o aplicativo aguarda uma nova verificação.
4. Após o teste, mantenha a tela aberta por cerca de um minuto. Registre o resultado físico em Controle → Registrar resultado do último comando. A aba Histórico mantém até 50 registros de envios deste celular. Os registros são locais, sem tokens nem IDs. Apagar credenciais também limpa o histórico. A 0.7 guardava apenas a última tentativa. Não há como reconstituir tentativas apagadas.
5. Se houver divergência, use Ajustes → Compartilhar diagnóstico. Ele inclui até oito observações recentes de saúde da sessão, os horários de consulta e mudança informados pelo serviço, leituras de movimento após CLEAN e resultado do teste de rede local. Não publique credenciais.

## Teste doméstico sem senha

1. Conecte o Galaxy ao Wi-Fi doméstico do robô. Não acione o modo de pareamento.
2. Abra Ajustes → Assistente Wi-Fi. Aguarde cerca de oito segundos. Se necessário toque em Localizar e testar conexão. A descoberta e o teste TCP não dependem de login.
3. Confira a família, subtipo, resultado da porta e latência. TCP disponível confirma somente a conexão. O painel informa se ainda falta autenticação. O botão opcional Ver redes de configuração usa resultados recentes do Android, requer permissão de localização e pode não mostrar nenhuma rede após o pareamento.
4. Em Ajustes use Compartilhar diagnóstico. O relatório omite endereço IP, nome de rede, MAC, identificador e credenciais.
5. Somente com credenciais V3 autorizadas do aparelho, abra o teste no cartão correspondente. Confirme o IP no roteador, escolha a consulta e, opcionalmente, o monitoramento. Compare parado e em movimento pelo original. Não cole um token SmartThings.

## Teste opcional do app original sem internet

Somente se puder interromper a internet da casa sem afetar outras pessoas e serviços. Primeiro confirme que o app original consegue controlar o robô com internet. Feche o Wall-E Control para evitar outra sessão local. Desligue dados móveis e Bluetooth no Galaxy. Mantenha Wi-Fi e roteador ligados. Se houver entrada WAN Ethernet removível e identificada, desconecte apenas esse cabo brevemente. Não toque em fibra, energia, reset ou pareamento. Se não houver essa opção, pule o teste.

Confira que uma página nova não abre. Ao lado do robô e com a área livre, use uma ação segura no POWERbot-E e observe o efeito. Volte ao Assistente Wi-Fi → Teste offline do POWERbot-E e registre o resultado antes de restaurar a internet. Reconecte o cabo e restaure as configurações do telefone. Teste curto, sem repetições automáticas. Algumas interfaces Wi-Fi podem ficar instáveis sem internet.

O indicador WIFI_UNVERIFIED significa ausência de validação do Android. Não comprova por si só que a internet foi removida de ambos. O relato é manual. Sucesso sem internet sugere um caminho local já autorizado. Falha pode decorrer de sessão, roteamento ou comportamento do módulo, sem concluir que não há LAN.

## Compilação



Session controla a retomada. Panel coordena as consultas. Profile, Reading e Actions restringem operações. Monitor e Alerts tratam consultas e avisos opcionais. Vault protege credenciais. Protocol e Main tratam o teste local. Veja [análise e plano de validação](ANALISE.md).

O fluxo manual de Actions executa build.sh com SDK 35 e gera uma chave de teste descartável. Não instale esse artefato sobre uma beta. A distribuição assinada usa chave externa ao repositório. Nesta entrega foram usados JDK 21, layoutlib do Android Studio com declarações auxiliares de compilação para Build.VERSION e JobService, D8, tools/pack.py e tools/Sign.java. Nenhuma dessas declarações é empacotada. tools/check.py verifica integridade e assinatura v2 e tools/update_check.py compara certificados e versão. Os testes Java usam as classes org.json executáveis do layoutlib. A execução local abrange Test, CloudTest, ReadingTest SessionTest TrialTest TelemetryTest e LocalTest. O fluxo manual padrão roda apenas Test.

SHA-256 do APK 4c32b18cc60fbed287c4ea3e3de6d90ac598493cb7d084e051a15beaca7309d9
