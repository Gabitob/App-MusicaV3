# Spec Delta

## Purpose

Define como o Motta Music acessa e apresenta a coleção de arquivos MP3 do dispositivo, sem bloquear a interface e com uma identidade visual consistente quando não há capa disponível.

## ADDED Requirements

### Requirement: Acesso à biblioteca respeita a versão do Android
O app MUST solicitar a permissão de leitura de áudio apropriada antes de consultar a biblioteca e MUST comunicar quando o acesso não foi concedido.

#### Scenario: Android 13 ou superior
- **WHEN** o app precisa ler a biblioteca em Android 13 ou superior sem permissão concedida
- **THEN** solicita acesso de leitura de áudio antes da consulta e, após a concessão, carrega as faixas acessíveis

#### Scenario: Android anterior ao 13
- **WHEN** o app precisa ler a biblioteca em Android anterior ao 13 sem permissão concedida
- **THEN** solicita a permissão de armazenamento compatível com essa versão e consulta a biblioteca somente após concessão

#### Scenario: Acesso negado
- **WHEN** o usuário nega a permissão de áudio
- **THEN** o app não tenta ler a biblioteca, informa que o acesso é necessário e mantém a interface utilizável

### Requirement: A biblioteca contém arquivos MP3 acessíveis
O app MUST apresentar os arquivos MP3 de música acessíveis no dispositivo, ordenados pelo título, e MUST manter a interface utilizável durante a leitura e atualização dos resultados.

#### Scenario: Leitura da biblioteca
- **WHEN** uma consulta inicial ou atualização da biblioteca está em andamento
- **THEN** a interface permanece responsiva e, ao concluir, apresenta os resultados disponíveis ordenados por título

#### Scenario: Arquivos de outros formatos
- **WHEN** a consulta encontra arquivos de áudio que não são MP3
- **THEN** esses arquivos não aparecem na biblioteca de músicas

### Requirement: Capas ausentes usam identidade visual Motta
O app MUST carregar capas de álbum sem bloquear a navegação e MUST exibir um fallback visual com a identidade “M” ou “MOTTA” quando não houver capa disponível.

#### Scenario: Capa disponível
- **WHEN** uma faixa possui capa de álbum acessível
- **THEN** a capa é apresentada na lista e nos controles de reprodução sem interromper o uso da interface

#### Scenario: Capa ausente ou indisponível
- **WHEN** a faixa não possui capa ou a imagem não pode ser carregada
- **THEN** o app apresenta o fallback visual “M” ou “MOTTA” em vez de uma imagem quebrada