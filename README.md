# Wall-E Control · Beta 0.4

Aplicativo Android experimental para o Samsung POWERbot-E VR05R5050WK/AZ. Projeto independente, sem anúncios, pagamentos ou alterações de firmware.

[APK da Beta 0.4](https://github.com/rodrigodominguez-dev/wall-e-control/releases/download/v0.4-beta/Wall-E-0.4.apk) · pacote dev.reviva.robot.beta · versão 4 · API 28 a 35 como mínimo e alvo, respectivamente.

## Instalação e primeiro teste

1. Abra o link no Chrome conectado à conta com acesso ao repositório privado. Atualize a 0.3 diretamente. Não desinstale nem limpe os dados.
2. Em Ajustes, consulte o SmartThings. Use “Usar salvo” se o token ainda estiver válido ou marque “Salvar no dispositivo”. Escolha o aspirador uma vez. A versão anterior não persistia a seleção da nuvem.
3. Para comandos, confira leitura e execução no [portal Samsung](https://account.smartthings.com/tokens). Os escopos r:devices:* e x:devices:* abrangem todos os dispositivos acessíveis. Prefira restringir ao robô quando possível. Para trocar o token, pare as consultas e informe o novo no aplicativo. Nunca envie tokens no diagnóstico. Um token já emitido não pode ganhar privilégios pelo aplicativo.
4. Abra Controle. Confira o motivo em cada linha. Puxe a tela inicial para consultar ou use Atualizar para pedir refresh quando disponível. Um horário novo de consulta não torna novo o estado antigo.
5. Perto do robô, com área livre, teste um comando permitido por vez. Confira o nome e a operação antes de confirmar. Informe se observou a ação. Se houver dúvida, verifique o robô antes de outro teste. Não há reenvio automático.
6. Para investigar bloqueios, use Ajustes → Compartilhar diagnóstico. O texto inclui indicadores técnicos e uma lista limitada de capacidades e comandos, sem identificadores pessoais, credenciais ou respostas brutas.

## Sessão e recursos

Sair suspende o ciclo da tela. Voltar reavalia a rede e a sessão. Parar consultas é uma pausa voluntária persistente. O cofre usa AES-GCM com Android Keystore. A consulta normal ocorre a cada 30 segundos, com redução de frequência para dados antigos, rede com franquia e dispositivo offline. A confirmação de atualização usa intervalo menor temporariamente. A perda de internet do telefone é diferente de um robô offline.

Monitoramento opcional com JobScheduler em rede sem franquia, bateria não baixa e intervalo solicitado de 30 minutos. O Android pode adiar ou suspender o trabalho. Reabra após reiniciar o celular ou forçar parada. O monitor não mantém um socket V3. Alertas opcionais dependem de permissão e leituras observadas. Bateria até 20%, offline, erro literal e conclusão explícita podem gerar alertas. A integração pode nunca fornecer esses estados, sobretudo completed. Retorno à base não prova conclusão.

## Engenharia e validação

Session controla a retomada. Panel coordena as consultas. Profile, Reading e Actions restringem operações. Monitor e Alerts tratam consultas e avisos opcionais. Vault protege credenciais. Protocol e Main tratam o teste local. Veja [análise e plano de validação](ANALISE.md).

O fluxo manual de Actions executa build.sh com SDK 35 e gera uma chave de teste descartável. Não instale esse artefato sobre uma beta. A distribuição assinada usa chave externa ao repositório. Nesta entrega foram usados JDK 21, layoutlib do Android Studio com declarações auxiliares de compilação para Build.VERSION e JobService, D8, tools/pack.py e tools/Sign.java. Nenhuma dessas declarações é empacotada. tools/check.py verifica integridade e assinatura v2 e tools/update_check.py compara certificados e versão. Os testes Java usam as classes org.json executáveis do layoutlib. A execução local abrange Test, CloudTest, ReadingTest e SessionTest. O fluxo manual padrão roda apenas Test.

SHA-256 do APK 61a5a6b737e1dc1610f05cfaa0309f94bb3826ec9771166d2bdbf1c5d581a6f3
