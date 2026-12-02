OpenBot AI Horde — projeto Android

O que está incluído
- App Android simples com WebViewAssetLoader (origem local segura appassets).
- Interface de chat HTML integrada à API oficial da AI Horde.
- Campo de chave API vazio: nenhuma chave está gravada no HTML nem no APK.
- A chave digitada fica somente na memória enquanto a página está aberta; não é salva no histórico.

Como compilar no Android Studio
1. Instale o Android Studio atual, com Android SDK Platform 35 e JDK 17.
2. Extraia este ZIP e abra a pasta OpenBotAIHorde no Android Studio.
3. Aguarde a sincronização/download do Gradle e da dependência AndroidX WebKit.
4. Use Build > Build Bundle(s) / APK(s) > Build APK(s).
5. O APK de debug aparecerá em app/build/outputs/apk/debug/app-debug.apk.

Também é possível compilar num computador com JDK 17, Android SDK 35, curl/unzip:
  ./gradlew assembleDebug       (macOS/Linux)
  gradlew.bat assembleDebug     (Windows)

Observações de segurança
- A chave anterior foi incluída no primeiro HTML e num link compartilhado; considere revogá-la na AI Horde e emitir outra.
- Não coloque uma chave secreta em arquivo HTML, repositório público ou APK. APKs podem ser inspecionados.
- Esta versão solicita a chave na interface e não a persiste. A API é acessada diretamente do dispositivo; o tráfego usa HTTPS.
- O histórico das conversas é salvo localmente no armazenamento do WebView.
