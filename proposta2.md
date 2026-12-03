/opsx:propose Modernização da UI (Fast Scroll, Barra de Pesquisa, Bordas) e Build Release

## Contexto e Objetivo
Refatorar a interface do aplicativo **Motta Music** (Kotlin + Jetpack Compose + Material 3) mantendo a identidade visual Dark Mode (tons escuros com destaques em roxo e cinza), mas elevando o acabamento moderno dos componentes, corrigindo falhas de layout na busca e preparando o pacote final de produção (APK Release) sem anúncios.

## Capacidades e Requisitos Funcionais

### 1. Identidade e Empacotamento (Release)
- **Nome do Aplicativo**: Alterar o `app_name` no `strings.xml` e configurações de manifesto para exatamente **`MOTTA Music`** ao ser instalado no dispositivo.
- **Versão Final (Sem Anúncios)**: Configurar o build de produção (`release`) removendo ou desativando completamente qualquer placeholder, SDK ou lógica de anúncios (experiência limpa/versão completa).
- **Geração de APK Release**: Configurar o `build.gradle` / `build.gradle.kts` para gerar um APK `release` assinável/instalável pronto para uso final (não debug), com minificação/otimização segura (`isMinifyEnabled` / ProGuard ajustados para não quebrar o app).

### 2. Fast Scroll Alfabético Interativo (A-Z e #)
- **Dimensão e Área de Toque**: Aumentar a largura e o espaçamento vertical da barra lateral direita (`A-Z` e `#` para números/caracteres especiais) para facilitar a leitura e o toque com o polegar.
- **Gestos de Arraste (Drag)**: Permitir que o usuário navegue continuamente pelas letras apenas deslizando o dedo verticalmente pela barra lateral (`pointerInput` / `detectVerticalDragGestures`), atualizando a posição da `LazyColumn` em tempo real.
- **Feedback Visual Dinâmico**:
    - A letra atualmente selecionada deve ficar **levemente maior** (escala animada) e com destaque na cor roxa do tema.
    - Exibir uma **bolha suave (indicador flutuante arredondado)** envolta ou ao lado da letra selecionada que acompanha suavemente o movimento do dedo durante o arraste e desaparece com animação ao soltar.

### 3. Modernização da Barra de Pesquisa (Search Bar)
- **Correção de Layout**: Corrigir o bug atual onde o texto/placeholder "Pesquisar" fica quebrado ao meio ou desalinhado verticalmente (garantir `singleLine = true`, altura mínima adequada e alinhamento centralizado do conteúdo).
- **Estilo Moderno**: Substituir o formato quadrado atual por um componente estilo pílula/cápsula com cantos bem arredondados (`RoundedCornerShape(24.dp)` ou `CircleShape`), preenchimento sutil em tom cinza escuro elevado, ícone de lupa à esquerda e botão de limpar (`X`) quando houver texto.

### 4. Arredondamento Geral da Interface (Modern UI)
- Atualizar os raios de borda (`Shapes`) dos cards de músicas, capas de álbuns, containers de playlists, diálogos e do miniplayer persistente para cantos mais suaves e modernos (ex: `16.dp` a `24.dp` para containers e `12.dp` para thumbnails).

## Cenários Críticos (Critérios de Aceite)
- **Cenário: Arraste no Fast Scroll**: Quando o usuário tocar e arrastar o dedo pela barra lateral de `A` até `#`, a lista de músicas DEVE rolar instantaneamente para a seção correspondente, a letra ativa DEVE aumentar de escala e a bolha indicadora DEVE acompanhar o dedo suavemente.
- **Cenário: Exibição da Barra de Pesquisa**: Em telas de diferentes larguras, o texto "Pesquisar" DEVE aparecer em uma única linha sem quebras ou cortes verticais, dentro de um container com bordas arredondadas.
- **Cenário: Instalação do APK**: Ao instalar o APK gerado da variante `release`, o ícone na gaveta de apps do Android DEVE exibir o nome **`MOTTA Music`** e o app DEVE rodar sem exibir banners, intersticiais ou avisos de modo debug.

## Restrições Técnicas e Arquitetura
- **Stack**: Kotlin, Jetpack Compose, Material Design 3 (manter arquitetura e dependências existentes no repositório `App-MusicaV3`).
- **Performance**: Usar estados derivados (`derivedStateOf`) e animações leves (`animateFloatAsState`) no Fast Scroll para garantir 60fps sem engasgos ao rolar listas longas.

Gere o `proposal.md`, os arquivos de `specs/` detalhados, o `design.md` (incluindo os passos para gerar o APK release assinado via Gradle) e o `tasks.md` para minha aprovação antes de modificar o código.
