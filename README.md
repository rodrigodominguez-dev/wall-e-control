# Wall-E Control · Beta 0.7

[APK assinado](https://github.com/rodrigodominguez-dev/wall-e-control/releases/download/v0.7-beta/Wall-E-0.7.apk) · [Análise técnica](ANALISE.md) · [Beta 0.6](https://github.com/rodrigodominguez-dev/wall-e-control/releases/tag/v0.6-beta)

Atualize a versão anterior sem desinstalar. O app mantém o pacote dev.reviva.robot.beta e o cofre. O código de versão é 7.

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

SHA-256 do APK 2cbc038c65fc116db59783a3624ec8765597db19e01fdb730ebbbe95a9227ea0
