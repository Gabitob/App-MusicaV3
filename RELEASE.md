# APK de release

1. Obtenha uma chave de release e mantenha o arquivo do keystore fora do controle de versão.
2. Copie `release-signing.properties.example` para `release-signing.properties` e informe `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. O caminho de `storeFile` é relativo à raiz do projeto; o arquivo local já está ignorado pelo Git. Como alternativa, forneça `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` e `RELEASE_KEY_PASSWORD` no ambiente.
3. Na raiz do projeto, execute `.\gradlew.bat :app:assembleRelease`.
4. Verifique o pacote com `apksigner verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk`.
5. Instale e valide em um dispositivo Android com `adb install -r app\build\outputs\apk\release\app-release.apk`.

O build falha explicitamente quando as credenciais de release não estão configuradas; ele nunca usa a chave de debug como fallback. Não inclua o keystore, propriedades locais ou senhas no repositório.