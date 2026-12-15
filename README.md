# Wall-E Control · Beta 0.8

[Baixar APK assinado](https://github.com/rodrigodominguez-dev/wall-e-control/releases/download/v0.8-beta/Wall-E-0.8.apk) · [Registro dos testes físicos e diagnóstico](ANALISE.md) · [Versão 0.7](https://github.com/rodrigodominguez-dev/wall-e-control/releases/tag/v0.7-beta)

Atualize sobre a Beta 0.7 sem desinstalar. Mesmo pacote dev.reviva.robot.beta, versão 8, mesmo certificado e cofre. Não há mudança de firmware ou de pareamento.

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

SHA-256 do APK 909082c1d4cae72c26c0f61b94ff7d867da731cd8a5c6b21f7533d3382da2915
