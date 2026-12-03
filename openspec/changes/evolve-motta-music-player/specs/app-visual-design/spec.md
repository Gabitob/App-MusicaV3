# Spec Delta

## Purpose

Define a identidade visual escura do MOTTA Music e a aparência coerente dos componentes reutilizados na biblioteca e no player.

## ADDED Requirements

### Requirement: Interface mantém identidade visual escura com destaque roxo
A interface MUST manter superfícies escuras, texto legível e roxo como cor de destaque, sem alterar a identidade visual MOTTA.

#### Scenario: Tema principal exibido
- **WHEN** o usuário abre a biblioteca ou o player
- **THEN** as superfícies permanecem escuras e as ações ou seleções em destaque usam a cor roxa do tema

### Requirement: Contêineres principais usam cantos arredondados consistentes
Cards de música, contêineres de playlists, diálogos e miniplayer MUST usar raios de canto entre 16 dp e 24 dp.

#### Scenario: Componentes de conteúdo exibidos
- **WHEN** cards, playlists, diálogos ou miniplayer são exibidos
- **THEN** seus contêineres apresentam cantos arredondados dentro do intervalo definido

### Requirement: Miniaturas usam cantos menores que os contêineres
Miniaturas de capas de álbum MUST usar cantos arredondados de aproximadamente 12 dp.

#### Scenario: Capa de álbum exibida
- **WHEN** uma miniatura de capa aparece em uma lista ou controle do player
- **THEN** a imagem usa cantos de aproximadamente 12 dp sem distorcer a arte