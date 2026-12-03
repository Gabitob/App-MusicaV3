# Spec Delta

## Purpose

Define as opções que permitem personalizar a biblioteca e a reprodução local, incluindo os estados persistentes de preferência e as ações integradas ao sistema Android.

## ADDED Requirements

### Requirement: Preferências de configuração persistem entre sessões
O app MUST disponibilizar uma tela de configurações acessível pela barra superior e MUST preservar as preferências escolhidas quando o app for encerrado e aberto novamente.

#### Scenario: Configuração reaberta
- **WHEN** o usuário altera uma preferência e reabre a tela de configurações em outra sessão
- **THEN** a opção mantém o último valor escolhido

### Requirement: Filtro de duração mínima oculta áudios curtos
O usuário MUST poder configurar ou desativar uma duração mínima, e as faixas abaixo desse limite MUST ser excluídas das listas de reprodução da biblioteca.

#### Scenario: Limite padrão
- **WHEN** o filtro está no valor inicial de 30 segundos
- **THEN** áudios com duração inferior a 30 segundos não aparecem nas listas de reprodução

#### Scenario: Limite ajustado ou desativado
- **WHEN** o usuário altera ou desativa o filtro de duração mínima
- **THEN** a biblioteca passa a respeitar o novo limite ou inclui também as faixas curtas, respectivamente

### Requirement: Reescaneamento atualiza a biblioteca
O usuário MUST poder iniciar manualmente um novo escaneamento dos arquivos de áudio acessíveis no dispositivo.

#### Scenario: Reescaneamento solicitado
- **WHEN** o usuário seleciona Reescanear Biblioteca
- **THEN** o app atualiza a lista de faixas com os arquivos acessíveis no dispositivo

### Requirement: Sleep timer encerra a reprodução no horário definido
O usuário MUST poder definir um temporizador de reprodução e cancelá-lo antes de expirar.

#### Scenario: Temporizador expira
- **WHEN** o tempo selecionado pelo usuário termina
- **THEN** a reprodução é parada automaticamente

#### Scenario: Temporizador cancelado
- **WHEN** o usuário cancela um temporizador ativo antes do término
- **THEN** a reprodução continua sem ser interrompida por aquele temporizador

### Requirement: Equalizador abre o controle de áudio do sistema
O app MUST oferecer acesso ao painel de efeitos de áudio nativo do sistema quando disponível e MUST informar quando não houver um painel compatível.

#### Scenario: Painel disponível
- **WHEN** o usuário abre o equalizador e o sistema oferece um painel compatível
- **THEN** o painel nativo é aberto para a reprodução atual

#### Scenario: Painel indisponível
- **WHEN** o usuário abre o equalizador e nenhum painel compatível pode ser aberto
- **THEN** o app informa que o equalizador do sistema não está disponível

### Requirement: Tela pode permanecer ligada durante reprodução
O usuário MUST poder habilitar ou desabilitar a manutenção da tela ligada enquanto uma faixa estiver tocando.

#### Scenario: Opção ativada
- **WHEN** a opção Manter Tela Ligada está ativa e uma faixa está tocando
- **THEN** a tela não é desligada automaticamente enquanto a tela do player permanece visível

#### Scenario: Opção desativada ou reprodução parada
- **WHEN** a opção está desativada ou a reprodução é parada
- **THEN** o app não mantém a tela ligada por essa preferência

### Requirement: Tema clássico MOTTA é a opção inicial
As configurações MUST identificar “Clássico MOTTA” como tema ativo e indicar que novos temas estão em breve, sem oferecer seleção de temas ainda indisponíveis.

#### Scenario: Temas disponíveis
- **WHEN** o usuário abre a seção de aparência
- **THEN** “Clássico MOTTA” aparece como tema ativo e a disponibilidade futura de novos temas é indicada