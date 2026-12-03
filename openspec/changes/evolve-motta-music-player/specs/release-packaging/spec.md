# Spec Delta

## Purpose

Define a identidade apresentada na instalação do MOTTA Music e as condições para distribuir um APK release otimizado, assinado e sem monetização por anúncios.

## ADDED Requirements

### Requirement: Nome instalado do aplicativo é MOTTA Music
O app MUST apresentar exatamente `MOTTA Music` como rótulo instalado no launcher do Android.

#### Scenario: Aplicativo instalado
- **WHEN** o APK é instalado em um dispositivo Android
- **THEN** o launcher apresenta o nome `MOTTA Music`

### Requirement: Nenhuma variante inclui monetização por anúncios
O app MUST excluir de todas as variantes banners, interstitials, placeholders, SDKs de anúncios e a compra/Billing usada para remover anúncios.

#### Scenario: Release sem anúncios
- **WHEN** o usuário instala e utiliza o APK `release`
- **THEN** não são inicializados SDKs, espaços de banner, interstitials ou fluxos de compra relacionados a anúncios

#### Scenario: Dependências e manifesto sem monetização
- **WHEN** uma variante do app é compilada
- **THEN** o pacote e o manifesto mesclado não contêm SDK, metadados ou permissões necessários à monetização removida

### Requirement: APK release é otimizado e assinado para instalação
O build `release` MUST aplicar minificação/otimização segura e gerar um APK assinado com uma chave de release, nunca com a chave de debug.

#### Scenario: APK release gerado
- **WHEN** a tarefa Gradle `assembleRelease` é executada com a configuração de assinatura válida
- **THEN** é gerado um APK release verificável e instalável, sem regressões de inicialização ou reprodução causadas pela otimização

### Requirement: Credenciais de assinatura permanecem protegidas
O processo de assinatura MUST obter keystore e senhas de configuração externa não rastreada pelo controle de versão.

#### Scenario: Build sem segredos versionados
- **WHEN** o projeto e seus arquivos rastreados são revisados para distribuição
- **THEN** nenhum keystore, senha ou credencial de assinatura está incluído no repositório