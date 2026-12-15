# Wall-E Control · Beta 0.6

Aplicativo Android experimental para o Samsung POWERbot-E VR05R5050WK/AZ. Projeto independente, sem anúncios, pagamentos ou alterações de firmware.

[APK da Beta 0.6](https://github.com/rodrigodominguez-dev/wall-e-control/releases/download/v0.6-beta/Wall-E-0.6.apk) · pacote dev.reviva.robot.beta · versão 6 · API 28 a 35 como mínimo e alvo, respectivamente.

## Telemetria

A tela principal mostra “Estado atual desconhecido” quando não há movimento ou operação recente. A bateria tem validade independente. Veja Últimos registros para o histórico datado e Ajustes → Compartilhar diagnóstico para as idades em segundos. Com o app em primeiro plano, aguarde consultas sucessivas sem reabrir. Se Atualizar agora estiver disponível, use Solicitar para testar refresh e aguarde até um minuto. Confira se a idade de movimento diminuiu.

[Beta 0.5 anterior](https://github.com/rodrigodominguez-dev/wall-e-control/releases/tag/v0.5-beta)

## Teste no Galaxy S25 Ultra

1. Abra o APK no Chrome com a conta do GitHub conectada. Instale sobre a Beta 0.4 ou 0.5 sem desinstalar nem limpar dados. Aguarde a retomada da sessão salva. Use as permissões de leitura e execução já concedidas. Se o token venceu, renove no [portal da Samsung](https://account.smartthings.com/tokens).
2. Ao lado do aspirador, confira o nome e deixe a área livre. Abra **Controle → Teste supervisionado**. Os atalhos normais mantêm a proteção de cinco minutos.
3. Com o robô parado, teste **Iniciar**. No perfil antigo, a operação solicita o modo automático. Confirme as duas caixas somente se atender às condições. Toque em **Enviar uma vez** em até 30 segundos.
4. Aguarde e observe. Responda Sim, Não ou Não sei conforme a ação física. Se a resposta for incerta, confira o aparelho antes de repetir. Parar pode encerrar o ciclo. Para testar Base, confirme que o aspirador está fora da base. Nenhum comando é disparado na abertura.
5. **Ajustes → Compartilhar diagnóstico** contém o resultado resumido da última tentativa e a observação (0 sem confirmação, 1 sim, 2 não observado na 0.5, 3 não respondeu). Nunca compartilhe credenciais.

Se o teste estiver indisponível, confira se houve consulta recente, saúde ONLINE e se a ação aparece no perfil. A API pode manter atributos antigos. O teste não contorna indisponibilidade, ausência de capacidades, erros conhecidos ou recusa da Samsung.

## Sessão e recursos

Sair suspende o ciclo da tela. Voltar reavalia a rede e a sessão. Parar consultas é uma pausa voluntária persistente. O cofre usa AES-GCM com Android Keystore. A consulta normal ocorre a cada 30 segundos, com redução de frequência para dados antigos, rede com franquia e dispositivo offline. A confirmação de atualização usa intervalo menor temporariamente. A perda de internet do telefone é diferente de um robô offline.

Monitoramento opcional com JobScheduler em rede sem franquia, bateria não baixa e intervalo solicitado de 30 minutos. O Android pode adiar ou suspender o trabalho. Reabra após reiniciar o celular ou forçar parada. O monitor não mantém um socket V3. Alertas opcionais dependem de permissão e leituras observadas. Bateria até 20%, offline, erro literal e conclusão explícita podem gerar alertas. A integração pode nunca fornecer esses estados, sobretudo completed. Retorno à base não prova conclusão.

## Engenharia e validação

Session controla a retomada. Panel coordena as consultas. Profile, Reading e Actions restringem operações. Monitor e Alerts tratam consultas e avisos opcionais. Vault protege credenciais. Protocol e Main tratam o teste local. Veja [análise e plano de validação](ANALISE.md).

O fluxo manual de Actions executa build.sh com SDK 35 e gera uma chave de teste descartável. Não instale esse artefato sobre uma beta. A distribuição assinada usa chave externa ao repositório. Nesta entrega foram usados JDK 21, layoutlib do Android Studio com declarações auxiliares de compilação para Build.VERSION e JobService, D8, tools/pack.py e tools/Sign.java. Nenhuma dessas declarações é empacotada. tools/check.py verifica integridade e assinatura v2 e tools/update_check.py compara certificados e versão. Os testes Java usam as classes org.json executáveis do layoutlib. A execução local abrange Test, CloudTest, ReadingTest SessionTest TrialTest TelemetryTest e LocalTest. O fluxo manual padrão roda apenas Test.

## Consulta B8 experimental

Use a mesma rede doméstica do aparelho. Ajustes → Buscar na rede local. Confira o IP no roteador e o perfil robot_b8 V3, subtipo 2, TCP 6444. Somente se possuir Token e Key locais legítimos, abra o teste V3 e marque a consulta única de bateria e estado. Não use o token SmartThings. A sessão de leitura se encerra após a resposta e o painel identifica a última leitura experimental. Não há atuação local habilitada. Para um resultado anterior, Controle → Registrar resultado do último comando → Não respondeu. Isso não reenvia a ação.

SHA-256 do APK d1813b2d9ac440be7355e36f3847bc690ba5e974262b9c9ef262c5504d3adb21
