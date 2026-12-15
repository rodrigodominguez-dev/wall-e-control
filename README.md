# Wall-E Control · Beta 0.5

Aplicativo Android experimental para o Samsung POWERbot-E VR05R5050WK/AZ. Projeto independente, sem anúncios, pagamentos ou alterações de firmware.

[APK da Beta 0.5](https://github.com/rodrigodominguez-dev/wall-e-control/releases/download/v0.5-beta/Wall-E-0.5.apk) · pacote dev.reviva.robot.beta · versão 5 · API 28 a 35 como mínimo e alvo, respectivamente.

## Teste no Galaxy S25 Ultra

1. Abra o APK no Chrome com a conta do GitHub conectada. Instale sobre a Beta 0.4 sem desinstalar nem limpar dados. Aguarde a retomada da sessão salva. Use as permissões de leitura e execução já concedidas. Se o token venceu, renove no [portal da Samsung](https://account.smartthings.com/tokens).
2. Ao lado do aspirador, confira o nome e deixe a área livre. Abra **Controle → Teste supervisionado**. Os atalhos normais mantêm a proteção de cinco minutos.
3. Com o robô parado, teste **Iniciar**. No perfil antigo, a operação solicita o modo automático. Confirme as duas caixas somente se atender às condições. Toque em **Enviar uma vez** em até 30 segundos.
4. Aguarde e observe. Responda Sim, Não ou Não sei conforme a ação física. Se a resposta for incerta, confira o aparelho antes de repetir. Parar pode encerrar o ciclo. Para testar Base, confirme que o aspirador está fora da base. Nenhum comando é disparado na abertura.
5. **Ajustes → Compartilhar diagnóstico** contém o resultado resumido da última tentativa e a observação (0 sem confirmação, 1 sim, 2 não). Nunca compartilhe credenciais.

Se o teste estiver indisponível, confira se houve consulta recente, saúde ONLINE e se a ação aparece no perfil. A API pode manter atributos antigos. O teste não contorna indisponibilidade, ausência de capacidades, erros conhecidos ou recusa da Samsung.

## Sessão e recursos

Sair suspende o ciclo da tela. Voltar reavalia a rede e a sessão. Parar consultas é uma pausa voluntária persistente. O cofre usa AES-GCM com Android Keystore. A consulta normal ocorre a cada 30 segundos, com redução de frequência para dados antigos, rede com franquia e dispositivo offline. A confirmação de atualização usa intervalo menor temporariamente. A perda de internet do telefone é diferente de um robô offline.

Monitoramento opcional com JobScheduler em rede sem franquia, bateria não baixa e intervalo solicitado de 30 minutos. O Android pode adiar ou suspender o trabalho. Reabra após reiniciar o celular ou forçar parada. O monitor não mantém um socket V3. Alertas opcionais dependem de permissão e leituras observadas. Bateria até 20%, offline, erro literal e conclusão explícita podem gerar alertas. A integração pode nunca fornecer esses estados, sobretudo completed. Retorno à base não prova conclusão.

## Engenharia e validação

Session controla a retomada. Panel coordena as consultas. Profile, Reading e Actions restringem operações. Monitor e Alerts tratam consultas e avisos opcionais. Vault protege credenciais. Protocol e Main tratam o teste local. Veja [análise e plano de validação](ANALISE.md).

O fluxo manual de Actions executa build.sh com SDK 35 e gera uma chave de teste descartável. Não instale esse artefato sobre uma beta. A distribuição assinada usa chave externa ao repositório. Nesta entrega foram usados JDK 21, layoutlib do Android Studio com declarações auxiliares de compilação para Build.VERSION e JobService, D8, tools/pack.py e tools/Sign.java. Nenhuma dessas declarações é empacotada. tools/check.py verifica integridade e assinatura v2 e tools/update_check.py compara certificados e versão. Os testes Java usam as classes org.json executáveis do layoutlib. A execução local abrange Test, CloudTest, ReadingTest SessionTest e TrialTest. O fluxo manual padrão roda apenas Test.

SHA-256 do APK db39a8ef85f17fa10ab1935edbbae033e43ac283666ce9030cb93dbaabb10336
