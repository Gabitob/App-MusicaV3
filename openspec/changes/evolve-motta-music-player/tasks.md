# Tarefas

## 1. Fundação e dependências

- [x] 1.1 Remover Google Mobile Ads e Play Billing das dependências sem afetar Compose, Media3, Room, DataStore, Coil ou coroutines; verificar a árvore de dependências e compilar `:app:assembleDebug`.
- [x] 1.2 Preservar permissões de áudio e serviço de mídia, removendo App ID de anúncios e permissão Billing; verificar o manifesto mesclado com `:app:processDebugManifest`.
- [x] 1.3 Criar esquemas Room para playlists e associação ordenada de faixas e DataStore para preferências do app; verificar DAO e persistência com testes locais.

## 2. Biblioteca de áudio

- [x] 2.1 Extrair consulta MediaStore para repositório assíncrono que emite resultados atualizados, solicita a permissão correta e trata recusa/revogação; verificar ordenação, filtro de MP3 e estados de permissão em testes e em dispositivo/emulador nas versões Android compatíveis.
- [x] 2.2 Implementar leitura/cache assíncrono de capas e fallback “M”/“MOTTA” em lista e controles; verificar capa existente, ausente e erro de carregamento sem bloquear a rolagem.
- [x] 2.3 Implementar o filtro de duração mínima integrado à biblioteca, com padrão de 30 segundos, ajuste e opção de desativar; verificar limites abaixo, igual e acima do valor configurado em testes.

## 3. Navegação e playlists

- [x] 3.1 Migrar o tema e componentes principais para Material 3 e criar barra superior de uma linha com marca, busca “Pesquisar” e acesso a Configurações; verificar layout e filtragem por título/artista em teste Compose.
- [x] 3.2 Implementar as quatro abas com pager sincronizado, Músicas como inicial, e páginas para artistas e pastas; verificar sincronização nos dois sentidos e exclusão de pastas sem áudio em testes Compose/repositório.
- [x] 3.3 Implementar criar, renomear, remover, adicionar/remover faixas e reproduzir playlists persistidas em Room; verificar operações, ordem e restauração após reabrir o banco em testes DAO.
- [x] 3.4 Implementar lista com chave estável e índice A–Z/# com margens verticais de aproximadamente 20%; verificar saltos para letras, números e símbolos em teste Compose ou emulador.
- [x] 3.5 Modernizar a busca para cápsula de linha única com altura e alinhamento adequados, lupa e limpeza; verificar placeholder e texto sem corte vertical em larguras estreitas e médias, além da filtragem existente, em testes Compose.
- [x] 3.6 Implementar arraste vertical contínuo no índice A–Z/# com rolagem imediata, letra ativa ampliada/roxa e bolha animada; verificar arraste de A até #, letras sem faixa e término/cancelamento do gesto em teste Compose.

## 4. Reprodução em segundo plano

- [x] 4.1 Implementar `MusicService` com Media3 `ExoPlayer` e `MediaSession`, fila, metadados, seek, play/pause, anterior/próxima e encerramento; verificar comandos e estado com testes do serviço/controller.
- [x] 4.2 Conectar `MusicViewModel` e UI ao `MediaController`, removendo a propriedade do `MediaPlayer` da Activity; verificar que reprodução e estado permanecem após recriação da tela e ida ao segundo plano.
- [x] 4.3 Implementar miniplayer recolhível com metadados, fallback de capa, play/pause e shuffle; verificar atualização do estado e posição na interface em testes Compose.
- [x] 4.4 Expor notificação e comandos de mídia, incluindo shuffle e parar, e processar comandos padrão recebidos de fones/Bluetooth; verificar seek e ações em teste de integração e em dispositivo Android, documentando diferenças de apresentação por sistema/OEM.
- [x] 4.5 Implementar início de shuffle que seleciona e toca faixa aleatória imediatamente e mantém a fila sincronizada na sessão; verificar ativação, próxima seleção e faixa única em testes do player.

## 5. Aparência e release sem monetização

- [x] 5.1 Implementar tela de configurações ligada ao DataStore para filtro, reescaneamento, sleep timer, equalizador, tela ligada e tema “Clássico MOTTA”; verificar persistência, expiração/cancelamento do timer e indisponibilidade do equalizador em testes apropriados.
- [x] 5.2 Remover `BillingManager`, gateways, compra/restore, UI de remoção de anúncios, estado/entitlement e persistência associada; verificar que não restam fluxos Billing e que testes de configurações continuam passando.
- [x] 5.3 Remover SDK, inicialização, banners, interstitials, slots, placeholders, regras de frequência e componentes/testes de anúncios; verificar referências no código, dependências resolvidas e manifesto mesclado sem metadados de anúncios.
- [x] 5.4 Definir o rótulo instalado exatamente como `MOTTA Music`; verificar recurso, manifesto mesclado e nome exibido após instalar o APK.
- [x] 5.5 Aplicar formas reutilizáveis de 16–24 dp a cards, playlists, diálogos e miniplayer e de aproximadamente 12 dp a miniaturas; verificar componentes em testes Compose ou captura visual.
- [x] 5.6 Configurar assinatura release por propriedades/variáveis externas e habilitar R8/minificação segura sem fallback para assinatura debug; verificar build `assembleRelease`, certificado e ausência de segredos nos arquivos versionados.

## 6. Verificação integrada

- [x] 6.1 Executar `:app:testDebugUnitTest`, testes instrumentados disponíveis e `:app:assembleDebug`; corrigir falhas e confirmar que o manifesto e as dependências não incluem anúncios/Billing.
- [ ] 6.2 Gerar `app-release.apk`, verificar assinatura com `apksigner`, instalar em dispositivo/emulador e validar rótulo, inicialização, reprodução, busca, fast scroll e ausência de anúncios.