# Design

## Contexto

Consulte `proposal.md` e os specs deste change para motivação e contratos. O projeto é um único módulo Android (`app`), com `compileSdk`/`targetSdk` 34, `minSdk` 24, Kotlin 1.8.21 e Compose/Material 3. `MainHeader` já usa `TextField` de linha única com lupa e limpeza; `AlphabetScroller` exibe A–Z/# em uma coluna clicável de 32 dp e salta com `animateScrollToItem`. O tema é escuro com roxo, mas usa formas padrão. `strings.xml` ainda contém `Motta Music`; `app/build.gradle` define `minifyEnabled false` e não configura assinatura release, embora referencie `proguard-rules.pro`. AdMob e Billing estão em dependências, manifesto e código. A mudança mantém `applicationId`, reprodução, biblioteca e persistência existentes.

## Objetivos / Não objetivos

**Objetivos:**
- Aprimorar busca, índice alfabético e formas visuais sem adicionar módulos Gradle ou substituir a arquitetura atual.
- Remover por completo monetização, dependências e código de anúncios/Billing de todas as variantes.
- Produzir release otimizado e assinado com credenciais externas protegidas.

**Não objetivos:**
- Alterar identificador do pacote, recursos da biblioteca, comportamento de playlists ou arquitetura de reprodução.
- Criar novos formatos de monetização, variantes com anúncios ou substituir o nome de marca por outro.
- Versionar keystore, senha ou credenciais de assinatura.

## Decisões

1. **Manter o módulo e as APIs Compose existentes.** Usar Material 3 e as corrotinas/estados já disponíveis; não adicionar bibliotecas de gestos ou animação sem necessidade, pois Compose Foundation já oferece `pointerInput`, `detectVerticalDragGestures` e animações.

2. **Índice alfabético acionado por toque e arraste.** Calcular a letra a partir da posição vertical relativa à área útil do índice, limitar o resultado a A–Z/# e mapear para a primeira faixa correspondente. Durante o gesto, atualizar a lista imediatamente com `scrollToItem`, sem enfileirar uma animação longa por evento de movimento; manter toque/click como alternativa. Usar estado derivado para a letra ativa, `animateFloatAsState` para a escala e uma bolha arredondada com entrada/saída animada. Encerrar o feedback do gesto ao soltar ou cancelar.

3. **Busca em cápsula responsiva.** Preservar filtragem e ação de limpar; definir altura mínima e alinhamento central, `singleLine`, formato `RoundedCornerShape(24.dp)` ou cápsula equivalente, preenchimento cinza-escuro elevado e ícones existentes. Em larguras estreitas, ajustar espaçamentos e largura disponível sem permitir quebra ou corte vertical do placeholder.

4. **Formas centralizadas no tema.** Definir formas Compose reutilizáveis em `MottaTheme`: 16–24 dp para cards, playlists, diálogos e miniplayer, e 12 dp para miniaturas. Aplicar os tokens aos componentes em vez de introduzir valores divergentes por tela.

5. **Remover a monetização por completo.** Excluir dependências Google Mobile Ads/Play Billing, metadados e permissão do manifesto, componentes e gateways em `ads`/`billing`, slots na UI, estado `isAdFree`, compra e persistência/limites associados, além dos testes específicos. A remoção vale também para debug; não manter stubs ou placeholders que possam reaparecer no release.

6. **Assinatura e otimização release.** Configurar `signingConfig` para ler caminho do keystore, alias e senhas de propriedades/variáveis locais não rastreadas; não usar assinatura debug como fallback. Ativar R8/minificação e manter regras padrão otimizadas; acrescentar regras específicas somente se testes de release identificarem código carregado por reflexão. O app atualmente não contém configuração de assinatura release, e o arquivo de regras referenciado no Gradle precisa ser verificado/criado durante a implementação.

   Fluxo local de assinatura: gerar/obter a chave de release em local seguro, disponibilizar seus dados em arquivo local ignorado pelo Git ou variáveis de ambiente e executar `.\gradlew.bat :app:assembleRelease`. O APK esperado é `app\build\outputs\apk\release\app-release.apk`. Verificar com `apksigner verify --verbose --print-certs <caminho-do-apk>` e instalar com `adb install -r <caminho-do-apk>`. Não registrar valores de senha nos comandos, logs ou documentos versionados.

## Riscos / Trade-offs

- [R8 pode remover código necessário ou alterar inicialização] → Executar testes unitários, instrumentados e smoke test do APK release; adicionar regras keep mínimas somente com evidência.
- [A chave de release pode não estar disponível no ambiente de build] → Documentar geração/fornecimento local e interromper a assinatura sem credenciais, sem recorrer à chave debug.
- [Eventos de arraste muito frequentes podem causar trabalho excessivo] → Calcular índices de modo leve, atualizar apenas quando a letra mudar e validar rolagem em lista longa.
- [Cabeçalho tem pouco espaço em telas estreitas] → Validar larguras representativas e garantir que placeholder/texto não quebrem nem sejam cortados verticalmente.
- [Remoção de anúncios atravessa Gradle, manifesto, Activity, UI e testes] → Pesquisar dependências e referências restantes e verificar o APK/manifesto mesclado antes de aceitar o release.

## Plano de migração

1. Remover código, permissões, metadados, dependências e testes de monetização; executar os testes de unidade e `assembleDebug`.
2. Modernizar busca, fast scroll e formas; adicionar/atualizar testes Compose para gesto, feedback, larguras e limpeza de busca.
3. Definir o rótulo `MOTTA Music`, configurar assinatura externa e minificação segura, com regras R8 estritamente necessárias.
4. Executar `.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease`, verificar assinatura e ausência de classes/metadata de anúncios, instalar e validar inicialização e reprodução.
5. Nenhuma migração de dados é necessária: playlists e preferências existentes permanecem intactas. Para rollback, reinstalar uma release anterior compatível; não reutilizar nem expor a chave de assinatura.

## Instruções para gerar o APK release

1. Criar ou selecionar uma chave de release em local seguro. Configurar `storeFile`, `storePassword`, `keyAlias` e `keyPassword` somente em configuração local ignorada pelo Git ou em variáveis seguras do ambiente.
2. Na raiz do projeto, executar `.\gradlew.bat :app:assembleRelease`.
3. Confirmar o arquivo `app\build\outputs\apk\release\app-release.apk` e validar o certificado com `apksigner verify --verbose --print-certs <caminho-do-apk>`.
4. Instalar em dispositivo/emulador com `adb install -r <caminho-do-apk>` e verificar rótulo, inicialização, reprodução e ausência de anúncios.