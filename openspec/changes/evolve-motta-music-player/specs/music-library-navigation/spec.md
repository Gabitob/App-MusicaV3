# Spec Delta

## Purpose

Define como as pessoas encontram e organizam a biblioteca musical do Motta Music, incluindo navegação por categorias, busca, playlists persistentes e acesso rápido por ordem alfabética.

## ADDED Requirements

### Requirement: Busca e acesso às configurações ficam na barra superior
A tela principal MUST exibir em uma única linha a marca MOTTA Music, um campo de busca identificável como “Pesquisar” e um atalho para Configurações.

#### Scenario: Tela principal exibida
- **WHEN** a tela principal é apresentada
- **THEN** a marca, o campo “Pesquisar” e o ícone de configurações aparecem na barra superior de uma linha

#### Scenario: Busca de faixas
- **WHEN** o usuário informa um texto no campo de busca
- **THEN** a lista de músicas é filtrada por título ou artista sem diferenciar maiúsculas de minúsculas

### Requirement: Campo de busca é uma cápsula de linha única
O campo “Pesquisar” MUST manter texto e placeholder em uma única linha, alinhados verticalmente e sem corte vertical em larguras de tela suportadas; MUST usar formato de cápsula, lupa à esquerda e ação para limpar quando houver texto.

#### Scenario: Busca vazia em tela estreita
- **WHEN** a tela principal é exibida em uma largura estreita suportada e a busca está vazia
- **THEN** “Pesquisar” aparece em uma única linha, centralizado verticalmente dentro da cápsula, com a lupa à esquerda

#### Scenario: Busca com texto pode ser limpa
- **WHEN** o usuário digita um texto no campo de busca
- **THEN** o texto permanece em uma linha e um botão de limpar aparece; ao acioná-lo, o campo fica vazio e a lista deixa de aplicar a consulta

### Requirement: Abas e gesto horizontal navegam pelas quatro bibliotecas
A navegação MUST oferecer Músicas, Playlists, Artistas e Pastas, iniciar em Músicas e manter a aba selecionada sincronizada com o gesto horizontal.

#### Scenario: Abertura do app
- **WHEN** o usuário abre a tela principal
- **THEN** a aba Músicas é selecionada por padrão

#### Scenario: Seleção por aba
- **WHEN** o usuário seleciona uma das quatro abas
- **THEN** o conteúdo correspondente é exibido e a indicação de seleção acompanha essa aba

#### Scenario: Seleção por gesto
- **WHEN** o usuário desliza horizontalmente para outra aba
- **THEN** o conteúdo e a indicação de seleção mudam para a mesma aba correspondente

### Requirement: Playlists são gerenciáveis e persistem localmente
O usuário MUST poder criar, renomear, remover e reproduzir playlists, adicionar ou remover faixas e manter essas alterações entre sessões do app.

#### Scenario: Playlist criada e restaurada
- **WHEN** o usuário cria uma playlist e encerra e reabre o app
- **THEN** a playlist e suas faixas continuam disponíveis

#### Scenario: Faixa adicionada ou removida
- **WHEN** o usuário adiciona uma faixa a uma playlist ou a remove dela
- **THEN** a playlist reflete a alteração e mantém a nova composição após reabrir o app

#### Scenario: Playlist selecionada para reprodução
- **WHEN** o usuário inicia a reprodução a partir de uma playlist
- **THEN** as faixas disponíveis dessa playlist formam a sequência de reprodução

### Requirement: Artistas são agrupados a partir dos metadados
A aba Artistas MUST agrupar as faixas pelo artista informado nos metadados e apresentar a quantidade de músicas de cada grupo.

#### Scenario: Grupos de artistas exibidos
- **WHEN** a biblioteca contém faixas de um ou mais artistas
- **THEN** cada artista é exibido uma vez com a contagem de faixas correspondentes

### Requirement: Pastas mostram diretórios que contêm áudio
A aba Pastas MUST listar somente pastas do dispositivo que contenham pelo menos uma faixa de áudio acessível.

#### Scenario: Pasta com áudio
- **WHEN** uma pasta acessível contém uma ou mais faixas de áudio
- **THEN** a pasta aparece na aba Pastas e suas faixas podem ser navegadas

#### Scenario: Pasta sem áudio
- **WHEN** uma pasta não contém faixas de áudio acessíveis
- **THEN** a pasta não aparece na aba Pastas

### Requirement: Índice alfabético permite navegação rápida
Na lista de músicas, o índice lateral MUST exibir as letras de A a Z seguidas por `#`, reservar aproximadamente 20% da altura disponível acima e abaixo do índice, aceitar toque e arraste vertical contínuo e levar à primeira faixa correspondente.

#### Scenario: Faixa iniciada por letra
- **WHEN** o usuário seleciona uma letra no índice
- **THEN** a lista se desloca para a primeira faixa cujo título começa com essa letra

#### Scenario: Faixa iniciada por número ou símbolo
- **WHEN** o usuário seleciona `#`
- **THEN** a lista se desloca para a primeira faixa cujo título começa com número ou símbolo

#### Scenario: Arraste contínuo pelo índice
- **WHEN** o usuário toca no índice e arrasta o dedo verticalmente de `A` até `#`
- **THEN** a letra sob o dedo torna-se ativa e a lista salta continuamente para a primeira faixa correspondente sem exigir novos toques

#### Scenario: Feedback da letra ativa durante o arraste
- **WHEN** uma letra está ativa durante um arraste
- **THEN** a letra fica levemente ampliada e roxa, e uma bolha arredondada acompanha suavemente a seleção

#### Scenario: Arraste encerrado
- **WHEN** o usuário solta o índice alfabético
- **THEN** a bolha indicadora desaparece com animação e a letra deixa de ser apresentada como seleção de arraste