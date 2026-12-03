# Spec Delta

## REMOVED Requirements

### Requirement: Compra única remove anúncios e pode ser restaurada
**Reason**: O produto passa a ser sem anúncios em todas as variantes, portanto não há benefício de remoção a vender ou restaurar.
**Migration**: Remover as telas e a lógica de compra associadas à remoção de anúncios.

### Requirement: Estado sem anúncios é sincronizado com a loja
**Reason**: O app não terá entitlement de anúncios nem dependerá do Google Play para decidir se deve exibi-los.
**Migration**: Remover estado `isAdFree`, sincronização de compras e persistência de entitlement.

### Requirement: Banner só aparece quando anúncios são permitidos
**Reason**: Banners, anúncios de abertura e demais formatos não fazem parte do produto.
**Migration**: Remover slots, componentes, inicialização e dependências do SDK de anúncios.

### Requirement: Interstitial respeita contagem manual e cooldown
**Reason**: O app não exibirá interstitials nem limitará a frequência de publicidade.
**Migration**: Remover contadores, cooldowns, coordenadores e testes de interstitial.