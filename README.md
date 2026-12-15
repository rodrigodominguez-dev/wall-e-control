# Wall-E Control • 0.1 experimental

Diagnóstico local do Samsung VR05R5050WK/AZ. Aplicativo independente, sem vínculo com a Samsung ou Midea. Pacote dev.reviva.robot, Android 9+ (API 28), alvo 35. Não há biblioteca nativa, anúncio, telemetria ou servidor. A interface acompanha o idioma do sistema (pt, en, es) e o modo noturno.

## Primeiro teste no Galaxy S25 Ultra

1. Baixe Wall-E-0.1.apk da sua conta. O SHA-256 desta versão é 25B0EF82A04E8BFF84945F1F3ED250D0153BF9B9848E435EB1E29E0C33B682A9.
2. Abra o arquivo em Meus Arquivos. Se necessário, autorize a instalação apenas para essa origem e revogue depois. Se houver bloqueio de segurança, registre a mensagem e interrompa o teste.
3. Mantenha o robô ligado e já cadastrado no POWERbot-E. Verifique se ele está online. Conecte o telefone à mesma rede doméstica, fora da rede de convidados. Preserve a configuração do robô.
4. Abra o aplicativo e toque em Buscar na rede local. Aguarde cerca de cinco segundos. Repita uma vez com o robô acordado se não aparecer.
5. Registre contagem B8, outras respostas, prefixo, versão, subtipo e porta. Oculte IP e demais identificadores nas capturas. A ausência de resposta pode indicar isolamento de clientes, bloqueio de broadcast ou outra variante do protocolo.
6. O teste opcional V3 só aparece na porta 6444. Ignore se não possuir token e chave locais legítimos. Nunca use senha de conta ou Wi-Fi. A descoberta é não autenticada e pode ser falsificada. Em rede confiável, confira o IP do robô no roteador antes de prosseguir. O token é transmitido diretamente ao IP selecionado, sem TLS, conforme o protocolo V3. Não envie credenciais em mensagens.
7. O histórico é de diagnósticos e desaparece ao recriar a tela. Para remover a versão, desinstale apenas Wall-E Control. A assinatura de teste é temporária e uma nova compilação poderá exigir desinstalar esta versão.

## Arquitetura e testes

Main.java vincula o socket à rede Wi-Fi ativa, transmite a pergunta de descoberta em UDP 6445 e 20086 em duas rodadas, limita o tempo e aceita candidatos em IPv4 privado da mesma sub-rede. Não enumera endereços. Outras respostas conta datagramas, incluindo repetições. Protocol.java interpreta 5A5A e 8370, valida limites e reconhece os prefixos robot, midea e net com tipo B8. O identificador não comprova fabricante. A resposta TCP V3 é verificada por AES-CBC e SHA-256 e a conexão termina sem comando de controle. Campos de credenciais não são salvos. Strings temporárias permanecem sujeitas à coleta de lixo.

Execute bash build.sh com JDK 17, ANDROID_HOME, platform 35, build-tools 35.0.0, zip e openssl. O workflow manual usa o mesmo comando. Para testar só o protocolo, compile src/Protocol.java e tests/Test.java com javac -d out/tests e execute java -cp out/tests dev.reviva.robot.Test. São 11 verificações sintéticas, sem robô.

O APK entregue foi compilado offline com JDK 21, layoutlib do Android Studio e D8 8.1.68. O manifesto binário e a assinatura v2 foram gerados com ferramentas locais próprias em tools. A compilação de referência em CI usa SDK oficial e apksigner e gera outra chave. Não guarde chaves de publicação neste repositório. tools/check.py confere a assinatura RSA e a integridade do pacote específico produzido offline. Não substitui a instalação pelo Android.

Sem pareamento inicial, aquisição de credenciais, consulta de estado, reconexão persistente, bateria, limpeza, mapa ou comandos de movimento. Não há validação física. Não publicar como produto final.

