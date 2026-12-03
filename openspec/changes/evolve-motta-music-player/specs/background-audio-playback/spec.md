# Spec Delta

## Purpose

Define a reprodução contínua do Motta Music fora da tela principal e a consistência dos controles entre o app, a notificação, a tela de bloqueio e acessórios de mídia.

## ADDED Requirements

### Requirement: Reprodução continua em segundo plano
O app MUST manter a faixa atual e a fila de reprodução disponíveis ao sair da tela principal ou bloquear o dispositivo, sem depender da vida útil da Activity.

#### Scenario: App vai para segundo plano
- **WHEN** uma faixa está tocando e o usuário sai do app ou bloqueia o dispositivo
- **THEN** a faixa continua tocando e os controles de mídia permanecem disponíveis

#### Scenario: Reprodução encerrada pelo usuário
- **WHEN** o usuário executa a ação de parar/fechar a reprodução
- **THEN** a faixa para, o serviço de reprodução é encerrado e a notificação de mídia deixa de ser exibida

### Requirement: Sessão do sistema expõe controles e estado da reprodução
A sessão de mídia MUST expor metadados, posição e duração da faixa, busca na linha do tempo e os comandos anterior, play/pause, próxima, shuffle e parar às superfícies de mídia compatíveis.

#### Scenario: Controles do sistema durante reprodução
- **WHEN** uma faixa está ativa e o sistema exibe os controles de mídia na notificação ou tela de bloqueio
- **THEN** os controles disponibilizados incluem anterior, play/pause, próxima, posição buscável, shuffle e parar, conforme suportado pela superfície do sistema

#### Scenario: Comando de busca
- **WHEN** o usuário busca outra posição pela superfície de mídia
- **THEN** a reprodução e a posição apresentada avançam para a posição solicitada

#### Scenario: Encerramento pela notificação
- **WHEN** o usuário aciona parar/fechar nos controles de mídia
- **THEN** a reprodução e o serviço são encerrados e a notificação é removida

### Requirement: Comandos de acessórios controlam a sessão
A sessão MUST processar os comandos de mídia anterior, próxima e play/pause encaminhados pelo Android ou por acessórios Bluetooth, mantendo o estado apresentado sincronizado.

#### Scenario: Botão de mídia encaminha comando
- **WHEN** um fone ou controle Bluetooth encaminha anterior, próxima ou play/pause à sessão
- **THEN** a ação correspondente é executada sobre a fila e o estado de reprodução é atualizado

#### Scenario: Acessório não encaminha comando de mídia
- **WHEN** um botão de volume ou pressão longa é tratado pelo sistema/dispositivo e não encaminha um comando à sessão
- **THEN** o app não intercepta nem altera globalmente o comportamento de volume do dispositivo

### Requirement: Shuffle inicia uma faixa aleatória imediatamente
Ao ativar shuffle pela interface, o app MUST habilitar a ordem aleatória e iniciar imediatamente uma faixa aleatória disponível.

#### Scenario: Shuffle ativado
- **WHEN** o usuário ativa shuffle
- **THEN** uma faixa aleatória da fila é selecionada e começa a tocar imediatamente com shuffle ativo

#### Scenario: Shuffle comandado pela sessão
- **WHEN** o usuário alterna shuffle pelos controles de mídia do sistema
- **THEN** o estado aleatório é atualizado e comunicado à interface e à sessão

### Requirement: Miniplayer persiste durante a navegação
Enquanto houver uma faixa selecionada, o app MUST manter um miniplayer acessível com capa ou fallback Motta, título, artista, play/pause e controle de shuffle.

#### Scenario: Miniplayer recolhido
- **WHEN** o usuário navega pelo app com uma faixa selecionada
- **THEN** o miniplayer apresenta os metadados e os controles de play/pause e shuffle

#### Scenario: Miniplayer sem banner de anúncio
- **WHEN** há uma faixa selecionada e o usuário navega pelo app
- **THEN** o miniplayer permanece acessível sem reservar espaço para banner de anúncio