# Especificação de Evolução e Refatoração: Motta Music (Android Nativo)

## 1. Visão Geral e Contexto Técnico
Dar continuidade e evoluir o projeto nativo Android **Motta Music** (`App-MusicaV3`), desenvolvido em **Kotlin** com **Jetpack Compose** e **Material Design 3**. O foco desta atualização é otimizar drasticamente a performance de leitura e reprodução de arquivos MP3 locais, aprimorar a experiência de navegação por abas (com gestos de deslize), implementar controles de mídia nativos no sistema (Notificação, Tela de Bloqueio e Fones Bluetooth) e integrar monetização via Google AdMob com opção de remoção de anúncios via Google Play Billing.

## 2. Arquitetura, Performance e Leitura de Arquivos
- **Motor de Áudio:** Utilizar **AndroidX Media3 (ExoPlayer)** integrado a um `MediaSessionService` para garantir reprodução fluida em segundo plano, zero atrasos (delays) na troca de faixas e sincronia nativa com o sistema Android.
- **Compatibilidade com Fones Bluetooth e Botões de Mídia:**
    - Garantir interceptação e suporte completo aos eventos de `MediaSession` (`KEYCODE_MEDIA_NEXT`, `KEYCODE_MEDIA_PREVIOUS`, `KEYCODE_MEDIA_PLAY_PAUSE`) e comandos de hardware/Bluetooth (incluindo fones que mapeiam pressão longa de Volume Up/Down para avançar/voltar faixas via `VolumeProviderCompat` ou configuração adequada do `MediaSession` no Media3).
- **Otimização de Leitura e Cache:**
    - Implementar consulta assíncrona via `MediaStore` utilizando `Coroutines` (`Dispatchers.IO`) e `Flow` para evitar travamentos na thread principal (UI).
    - Gerenciar permissões de armazenamento moderno (`READ_MEDIA_AUDIO` para Android 13+ e `READ_EXTERNAL_STORAGE` para versões anteriores) com fluxo de solicitação claro na abertura do app.
    - Utilizar `LazyColumn` com `key` estável e carregamento assíncrono de capas de álbuns (Coil) com cache em memória/disco para eliminar engasgos durante o scroll.
    - **Fallback de Capa de Álbum:** Quando o arquivo MP3 não possuir capa embutida, exibir automaticamente um componente/ícone estilizado com a identidade visual **"M"** ou **"MOTTA"** (ícone oficial do App).

## 3. Estrutura de Topo e Navegação (UI/UX)
- **Barra Superior (Top App Bar) em linha única:**
    - *Extrema Esquerda:* Identidade visual/texto da marca **MOTTA Music**.
    - *Centro (Preenchendo o espaço disponível):* Campo de busca com fundo destacado (contraste claro em relação ao fundo dark do app), bordas arredondadas, ícone de lupa e placeholder explícito escrito **"Pesquisar"**.
    - *Extrema Direita:* Ícone de engrenagem para acessar a tela de **Configurações**.
- **Navegação por Abas (`TabRow` + `HorizontalPager`) — Abertura Padrão na Aba 1:**
    - Suporte obrigatório a **gesto de arrastar horizontalmente (swipe para os lados)** via `HorizontalPager` sincronizado com a `TabRow` para alternar fluidamente entre as abas:
    1. **Músicas (Aba Inicial Padrão):** Lista completa de arquivos MP3 detectados no dispositivo.
    2. **Playlists:** Criação, edição e reprodução de playlists personalizadas (persistidas localmente via Room Database ou DataStore).
    3. **Artistas:** Agrupamento automático das faixas por metadados de artista, exibindo quantidade de músicas por artista.
    4. **Pastas:** Navegador de diretórios do dispositivo filtrando apenas pastas que contêm arquivos de áudio.

## 4. Componentes Específicos e Melhorias Visuais
- **Botão de Modo Aleatório (Shuffle) Aprimorado:**
    - Deve ter aparência clara e destacada de botão interativo (com estado visual ativo/inativo).
    - *Comportamento Obrigatório:* Ao ser clicado, além de ativar a randomização da fila, deve **selecionar e iniciar a reprodução (Play) imediatamente** de uma música aleatória.
- **Barra Lateral de Índice Alfabético (Fast Scroll):**
    - Layout enxuto e compacto na lateral direita da lista de músicas.
    - *Espaçamento Vertical:* Deve manter uma margem livre de aproximadamente **20% da altura da tela no topo** e **20% na parte inferior** (não encostar nas extremidades).
    - *Conteúdo:* Todas as letras de **A a Z** seguidas do caractere **`#`** no final (para agrupar faixas iniciadas por números ou símbolos).
- **Miniplayer Inferior Persistente:**
    - Exibir capa (ou ícone fallback "M" / "MOTTA"), título, artista, botão Play/Pause e incluir explicitamente o **ícone/botão para ativar ou desabilitar o Modo Aleatório** diretamente na barra inferior.
    - Posicionado imediatamente acima do Banner de anúncio (quando `isAdFree == false`).

## 5. Controles de Mídia do Sistema (Notificação e Tela de Bloqueio)
- Implementar `MediaStyle` Notification via **Media3 `MediaSession`** para exibição na barra de notificações e na tela de bloqueio do Android.
- **Controles Obrigatórios na Janela Flutuante/Bloqueio:**
    - Barra de progresso interativa (**Slider/Seekbar**) permitindo arrastar para adiantar ou retroceder o tempo da música.
    - Botões de **Voltar (Anterior)**, **Play/Pause** e **Avançar (Próxima)**.
    - Ação customizada (`CommandButton`) com ícone dedicado para **Ativar/Desativar o Modo Aleatório** direto pela notificação/tela de bloqueio.
    - **Botão/Opção de Fechar (`ACTION_STOP` / `CommandButton` Fechar):** Permitir encerrar/fechar a janela flutuante da notificação e parar o serviço de reprodução em segundo plano diretamente pela notificação/tela de bloqueio (ou permitindo dispensar ao pausar).

## 6. Tela de Configurações (Ícone Engrenagem)
Incluir opções essenciais e comuns para players de MP3, além de monetização e personalização:
- **Remover Anúncios (Compra Única - R$ 9,90):** Botão destacado para aquisição vitalícia sem anúncios via Google Play Billing (`inapp` não consumível), exibindo o valor psicológico de **R$ 9,90** (e opção de restaurar compra).
- **Temas do App (Em Breve / Base Preparada):** Seção de aparência preparada para suportar múltiplos temas futuramente, iniciando com o tema padrão **"Clássico MOTTA"** ativo e sinalização visual de *"Novos temas em breve"*.
- **Filtro de Duração Mínima:** Ignorar áudios curtos (ex: áudios de WhatsApp com menos de 30 segundos).
- **Reescanear Biblioteca:** Forçar atualização manual dos arquivos MP3 do celular.
- **Sleep Timer (Temporizador):** Parar a música automaticamente após X minutos.
- **Equalizador:** Atalho para o equalizador nativo do sistema Android (`AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL`).
- **Manter Tela Ligada** durante a reprodução.

## 7. Estratégia de Monetização (Google AdMob + Google Play Billing)
- **Controle Global de Anúncios (`isAdFree`):**
    - Implementar arquitetura de app único com compra interna (Google Play Billing Library - compra única não consumível no valor de **R$ 9,90**).
    - Manter uma variável/estado reativo global `isAdFree: Boolean` (persistido localmente via DataStore e sincronizado com o status de compras do Google Play).
    - Todo carregamento e exibição de anúncios (Banner e Interstitial) deve obrigatoriamente validar `if (!isAdFree)` antes de inicializar ou renderizar.
- **Banner Inferior Discreto:**
    - Exibir um `AdView` (Banner adaptativo padrão) fixado na extremidade inferior da tela, logo **abaixo do Miniplayer** (ocultado completamente se `isAdFree == true`).
    - Proibido anúncios de abertura de app (App Open Ads).
- **Interstitial com Regra de 8 Trocas + Cooldown:**
    - Configurar o SDK `play-services-ads` (utilizando os IDs de teste oficiais do Google durante o desenvolvimento).
    - Implementar um gerenciador de frequência (`AdFrequencyManager`) que contabiliza exclusivamente as *trocas manuais de faixa* feitas pelo usuário (cliques em "Próxima", "Anterior", "Aleatório" ou seleção direta na lista; trocas automáticas ao fim da faixa não contam).
    - *Gatilho Exato:* Quando `!isAdFree`, exibir o anúncio Interstitial apenas quando o contador atingir **8 trocas manuais de música** E tiver se passado pelo menos **10 minutos** desde o último anúncio exibido (ou desde a abertura do app).
    - Após exibir o anúncio, zerar o contador e iniciar a reprodução da música selecionada imediatamente ao fechar o anúncio.

## 8. Entregáveis Esperados do OpenSpec
1. Atualização das dependências no `build.gradle.kts` (Media3 ExoPlayer, Media3 Session, Room, DataStore, Coil, Google Mobile Ads e Google Play Billing Library).
2. Especificação da arquitetura MVVM + Clean Architecture com `MusicService` (background + suporte a comandos Bluetooth/Volume e ação de Fechar), `BillingManager` (`isAdFree`) e `MusicViewModel`.
3. Código/Estrutura detalhada dos componentes Compose: `TopSearchBar`, `HorizontalPager` sincronizado com `TabRow`, `AlphabetFastScroller` (com margens de 20%), `ShuffleActionButton`, `BottomMiniPlayer` (com fallback de capa "M"/"MOTTA") e `BottomBannerAd`.
4. Configuração do `AndroidManifest.xml` (permissões de áudio, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `MediaButtonReceiver`, permissão de `BILLING` e App ID de teste do AdMob).
