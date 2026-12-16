# Comunicação · Beta 0.10

## Registro físico de 15/12/2026, horário de Brasília

| Hora | Versão e ação | Observação do proprietário |
|---|---|---|
| 20h27min31s | 0.7 CLEAN | Iniciou fisicamente. |
| 20h29 | POWERbot-E HOME | Retornou à base apesar de o Wall-E mostrar offline. |
| 20h50min49s | 0.9 CLEAN | Segundo início físico confirmado. |
| 20h51min16s | 0.9 STOP | HTTP 200 ACCEPTED. Sem resposta física. |
| 20h51min37s | 0.9 HOME | HTTP 200 ACCEPTED. Sem resposta física. |
| 20h51min57s | 0.9 consulta | SmartThings online, 95%, último registro às 20h50min50s, movimento desconhecido. Histórico preservado. |

O último registro precede STOP por 26 segundos e HOME por 47 segundos. Esses dados não permitem concluir em qual serviço o comando parou. O proprietário confirmou o efeito de CLEAN na 0.7 e na 0.9. Ainda falta teste físico da 0.10. Não foram criadas entradas fictícias no celular.

## Comandos e observação

No perfil fornecido, a rota de CLEAN continua em main, robotCleanerCleaningMode, setRobotCleanerCleaningMode(auto). STOP usa stop na mesma capacidade. HOME usa robotCleanerMovement, setRobotCleanerMovement(homing). São rotas inferidas do perfil e da implementação 0.9. A prova exata de cada requisição anterior depende do respectivo recibo. O perfil informado não oferecia robotCleanerOperatingState, operationalState ou refresh. Não há base para enviar goHome de outra capacidade ou interpretar pause, um valor de leitura, como comando automaticamente disponível.

O registro mais recente da 0.9 agregava todos os atributos. Mesmo que um deles tenha 67 segundos, movimento pode estar ausente, antigo ou com horário inválido. O painel separa as datas a partir da 0.10. Acompanhamento em primeiro plano na rede sem franquia e com saúde online começa cerca de 4 segundos após o envio. As próximas leituras ocorrem aproximadamente aos 10, 22 e 34 segundos, mais latência. Encerra antes ao obter movimento compatível. Perda de foco, troca de rede, interrupções, erros, outro comando ou limite de requisições podem reduzir essa janela. Só são repetidas consultas GET. O monitor opcional em segundo plano não oferece tempo real.

O diagnóstico mantém as últimas 16 linhas de acompanhamento, com caminho, horário, resposta, saúde e amostras filtradas. NO_NEW_MOTION inclui horários ausentes ou anteriores ao envio. OTHER_REPORT indica outro movimento e CONSISTENT_REPORT identifica dado posterior compatível. Nem carregamento após HOME nem um novo registro de limpeza demonstram causalidade. O horário do telefone deve estar correto. A confirmação física continua independente.

## Comparação com o original e B8

Revisei o inventário estático de métodos e chamadas extraído anteriormente do APK POWERbot-E. LoginViewModel.login3X usa AccountService.loginWithAccount e há atualização de token associada ao Firebase. MSDeviceControlManager oferece composição de comandos, consulta e análise de estado. MSDeviceDirectConnection referencia métodos de autorização, configuração e BLE. Essa evidência não determina os bytes usados no VR05R5050WK/AZ, o caminho MQTT ou LAN após o pareamento, nem uma autorização transferível. O retorno no aplicativo original não identifica o transporte utilizado. Não há prova de equivalência entre a conta Samsung, a sessão OEM, um token de notificações e as credenciais locais V3.

A busca Wi-Fi 0.10 registra contagens de respostas válidas, rejeitadas e compatíveis. Salva no cofre o último IPv4 de um candidato único. Na falta de candidato na primeira rodada, a segunda inclui esse endereço se ainda pertencer à sub-rede privada atual /16 a /30. Envia apenas a pergunta pública de descoberta. Não autentica pelo IP. TCP 6444 aberto ainda requer validação V3 com material próprio. A leitura experimental B8 legada exige autenticação e validação de integridade e identidade. A variante AA01 segue sem decodificação. Não há escrita local nem provisionamento de Wi-Fi.

## Autorização e custos

A distribuição 0.10 usa PAT. A Samsung documenta validade de 24 horas para PAT novo. A restauração usa o Android Keystore e AES-GCM, com a mesma assinatura, instalação e dados mantidos. Após uma atualização ou reinicialização, a tentativa ocorre ao abrir o app depois de desbloquear. Não há promessa de acesso irrevogável. Uma credencial recusada fica pausada. O cofre não recupera registros já removidos pela 0.8.

A opção Desconectar SmartThings remove os registros de acesso, seleção e início rápido no telefone, mantendo o histórico e o vínculo original. Remova o PAT também no portal para revogá-lo na origem. Quando o servidor OAuth estiver configurado, o app tentará remover a sessão remota. Uma falha de rede pode exigir remoção na conta. Desconectar não exclui o robô.

A Samsung requer uma conta, registro API Access App, plano Developer ou Business, domínio HTTPS com callback registrado e declaração de domínios CORS. O plano Developer anunciado por US$ 4,99 por mês inclui até 10 instalações e 100 mil chamadas mensais, para uso doméstico pessoal. Disponibilidade regional e tributos precisam de confirmação. Hospedagem e domínio não estão incluídos nessa estimativa. Distribuição comercial requer avaliação do plano Business e política de privacidade. Nenhum plano foi contratado, conta criada ou servidor publicado.

## OAuth preparado, inativo nesta distribuição

O Android seleciona OAuth somente em compilação configurada com uma origem HTTPS fixa em OAuth.ORIGIN. Não existe campo de servidor arbitrário. O fluxo usa navegador externo, state de uso único, cookie de sessão, desafio por instalação de login e código curto de vinculação inicial. Este código é gerado pelo servidor próprio e não é senha ou código de segurança Samsung. O app solicita leitura e execução de dispositivos. Em produção deve-se revisar o escopo disponível e selecionar apenas o aspirador. O cofre guarda a referência opaca da sessão. Tokens OAuth ficam criptografados no servidor e o acesso em memória no app tem prazo curto. O fluxo usa renovação sob demanda, inclusive antes de vencer. Depois de 401 permite no máximo uma nova leitura. Uma operação POST recusada nunca é reenviada pela aplicação.

O arquivo broker.mjs é um protótipo de servidor de instância única. Requer Node.js mantido, HTTPS público com proxy para loopback na porta 8741, callback GET /oauth/callback e variáveis PUBLIC_ORIGIN, PRIVATE_STORE (diretório privado absoluto estável fora do repositório), STORAGE_KEY (32 bytes aleatórios em hexadecimal), ST_CLIENT_ID e ST_CLIENT_SECRET fornecidas por cofre de implantação. Não publicar valores nem registrar consultas, corpos, cookies ou cabeçalhos de autenticação. Somente uma instância pode acessar o armazenamento. A renovação serializa por sessão e substitui o par por arquivo temporário e renomeação. Falha entre rotação remota e gravação pode exigir nova autorização.

Antes de ativar, validar a disponibilidade na conta, aplicar restrição de acesso, limites de requisições, expiração e revogação de sessões órfãs, revisão de segurança, termos, monitoramento de cotas e teste ponta a ponta com Samsung. Não expor diretamente o processo. Testar localmente com node broker.test.mjs. Esse teste usa provedor substituto em memória e loopback, sem conta Samsung ou movimento real.

## Referências

- [Registro](https://developer.smartthings.com/docs/service-integrations/app-setup)
- [OAuth](https://developer.smartthings.com/docs/service-integrations/oauth)
- [Rotação](https://developer.smartthings.com/docs/service-integrations/token-management)
- [Planos](https://developer.smartthings.com/smartthingsapi)
- [PAT](https://developer.smartthings.com/docs/getting-started/authorization-and-permissions)
- [Capacidades](https://developer.smartthings.com/docs/devices/capabilities/capabilities-reference)
- [Discussão B8](https://github.com/midea-lan/midea-local/discussions/238)

