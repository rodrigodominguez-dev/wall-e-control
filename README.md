# Wall-E Control • Beta 0.3

Cliente Android experimental para diagnóstico do POWERbot-E VR5000. Android 9 ou superior. O APK desta release usa o pacote dev.reviva.robot.beta e o certificado da 0.2. O versionCode passou de 2 para 3. Instale sobre a 0.2 sem redefinir o aspirador. Preserve o aplicativo original. Se houver erro de assinatura, interrompa a instalação e confira a origem.

## Primeiro uso

1. No assistente, escolha SmartThings se o dispositivo já estiver vinculado. Em Ajustes, use o token pessoal da Samsung com leitura de dispositivos. O botão Usar salvo aparece se o armazenamento opcional já tiver sido usado. Nunca envie tokens em capturas ou mensagens.
2. Selecione o aspirador. O nome da conta aparece junto à origem da leitura. O apelido do painel é editável e não altera o cadastro na Samsung.
3. Compare o estado com o POWERbot-E. Confira a data e a hora de cada registro no fuso do telefone. Um valor de bateria com data antiga pode estar correto ou desatualizado. O aplicativo não presume qual das duas situações ocorreu.
4. Consultar servidor lê o estado disponível. Atualizar agora pode pedir uma nova leitura se o dispositivo declarar refresh no componente main. O aplicativo solicita confirmação antes do envio. A Samsung pode exigir permissão de execução, mais ampla que a leitura. A leitura simples continua disponível sem essa permissão.
5. Após solicitação aceita, observe se algum registro avançou. Uma nova data de movimento não atualiza a idade da bateria. Compartilhe apenas o texto do resultado e as datas sem identificadores.
6. Na aba Controle, confira as capacidades declaradas pela conta. Nenhum comando de limpeza ou movimento está ativo. Histórico de limpeza e agendamentos estão previstos para versões futuras.
7. Em Ajustes, escolha nome, tema ou idioma. Mudanças de aparência recriam a tela e encerram as consultas. O diagnóstico avançado mantém a busca local e a autenticação V3 separadas da nuvem.

## Leitura e segurança

- Dados SmartThings consultados a cada 15 segundos em primeiro plano. A saúde é consultada na primeira leitura e a cada quatro ciclos. Online indica a avaliação do serviço. Não prova atualidade dos atributos. Horários inválidos, ausentes ou futuros ficam incertos. Mais de 300 segundos caracteriza registro antigo por decisão deste cliente. Nenhum registro da nuvem é classificado como tempo real.
- Somente a solicitação explícita de refresh usa POST, limitada a uma por minuto durante a sessão. Não há reenvio automático desse comando. O cliente lê de novo após quatro segundos e compara os carimbos recebidos. Falhas transitórias das leituras têm nova tentativa em 30, 60 e 120 segundos. Um 429 suspende tentativas de leitura por 120 segundos. A seleção inicial requer nova tentativa manual em caso de erro. A lista é limitada à primeira página de 200 dispositivos.
- Credenciais opcionais ficam protegidas por AES-GCM e Android Keystore. A ação de apagar credenciais remove os dados locais e a chave, sem revogar o PAT no site. O PAT não substitui o par V3. O token V3 segue diretamente ao IP selecionado sem TLS. Confira o endereço no roteador antes de autenticar em uma rede confiável. A descoberta não verifica a identidade.
- O canal local mantém o TCP após validar a resposta V3 e tenta até três reconexões na mesma rede e endereço. Ao sair da tela do aplicativo, nova busca ou troca de rede, a sessão é encerrada. Não há leitura local de bateria nem obtenção automática de segredos. O aplicativo não altera o pareamento ou firmware.

## Implementação e testes

Dashboard e Art usam Views, Canvas, temas, transições e WindowInsets com design inspirado no Material 3. Não há dependência da biblioteca Material Components. Profile concentra as capacidades, Reading interpreta horários e estados, Cloud limita as operações remotas, Panel coordena a sessão, Protocol trata a descoberta B8 e Vault protege os dados locais. Novos perfis devem validar o modelo e a semântica dos comandos antes de liberar escrita.

65 verificações locais com entradas de laboratório. Test.java verifica o protocolo (13), CloudTest.java cobre filtragem, limites e políticas (25) e ReadingTest.java verifica horários, tradução e refresh (27). Para os testes de nuvem adicione uma implementação funcional de org.json ao classpath. Usamos layoutlib local. Os testes não autenticam na conta real. A instalação da 0.3, a renderização no celular e o comportamento dos provedores aguardam teste físico.

Para compilar com SDK 35, build-tools 35.0.0 e JDK 17, execute bash build.sh. O workflow manual inclui somente a suíte de protocolo e usa assinatura descartável. Não use o APK do workflow para atualizar a instalação assinada. A release foi compilada localmente com Java 21, layoutlib, declaração de compilação para SDK_INT fora do APK, D8 e ferramentas offline. tools/check.py valida a integridade do pacote offline e tools/update_check.py compara os dois APKs. Nunca envie material de assinatura para o GitHub.

SHA-256 do APK 58c01cf944be71bd6a72020fe09362c5ab2e35175a89134131bca3f749d1f155
