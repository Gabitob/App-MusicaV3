# Proposta

## Por quê

O Motta Music já oferece biblioteca, navegação e reprodução, mas o índice alfabético aceita somente toques, a busca ainda usa o campo padrão do Material e o acabamento dos componentes não é uniforme. O app também não está preparado como release final: o rótulo ainda não tem a grafia solicitada, o build não está configurado para minificação/assinatura e contém monetização por anúncios que não deve fazer parte da experiência final.

## O que muda

- Preservar a arquitetura existente e aprimorar o índice A–Z/# para navegação contínua por arraste, com letra ativa ampliada e indicador flutuante animado.
- Modernizar o campo “Pesquisar” para uma cápsula de linha única, alinhada verticalmente, com lupa e ação de limpar quando houver texto.
- Aplicar cantos arredondados consistentes a cards, capas, playlists, diálogos e miniplayer, mantendo o tema escuro com destaque roxo.
- Exibir exatamente `MOTTA Music` como nome do app instalado.
- Retirar anúncios, SDKs, placeholders e a compra de remoção de anúncios de todas as variantes; o produto não terá monetização por anúncios nem Billing associado a ela.
- Configurar um APK `release` otimizado e assinado por uma chave fornecida externamente, com instruções para gerar, verificar e instalar o pacote sem incluir segredos no repositório.

## Capabilities

### Novas Capabilities
- `local-audio-library`: Leitura assíncrona de arquivos MP3, permissões, metadados e capas da biblioteca local.
- `music-library-navigation`: Pesquisa e navegação por músicas, playlists, artistas e pastas, incluindo índice alfabético interativo.
- `background-audio-playback`: Reprodução em segundo plano e controles do player, do sistema e do miniplayer.
- `player-settings`: Preferências de biblioteca e reprodução.
- `app-visual-design`: Regras observáveis de acabamento visual e formas dos componentes da interface.
- `release-packaging`: Identidade instalada e geração de release otimizado, assinado e sem monetização por anúncios.

### Capabilities Modificadas

Nenhuma capability arquivada existe em `openspec/specs`; os contratos desta mudança permanecem drafts locais.

### Escopo draft retirado

- `ad-free-monetization`: A proposta anterior desta mesma mudança previa anúncios e compra para removê-los. Esse escopo é retirado; seus requisitos de remoção serão registrados no spec correspondente.

## Impacto

- Código Android: `MainActivity.kt`, `MainHeader.kt`, `MottaTheme.kt`, componentes de biblioteca/miniplayer, testes Compose e configurações do módulo `app`.
- Gradle/manifesto: remover dependências e configuração de AdMob/Billing; configurar assinatura externa e minificação segura do `release`.
- Entrega: gerar `app-release.apk`, verificar assinatura e ausência de classes/recursos de anúncios, e validar instalação em dispositivo Android.
- Segredos de release: keystore e senhas serão fornecidos localmente pelo responsável e não serão incluídos no repositório.