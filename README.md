# Controle TCL

App Android nativo em Kotlin e Jetpack Compose para controlar TCL Android TV pela rede Wi-Fi usando o serviço Android TV Remote.

## Compilar no GitHub

1. Crie um repositório GitHub e envie para ele **o conteúdo desta pasta** (`ControleTCL`), mantendo `.github/workflows/android.yml`.
2. Abra a aba **Actions**. O workflow **Build Android APK** compila o app a cada push.
3. Abra a execução concluída e baixe o artefato `controle-tcl-debug-apk`.

## Usar

- Deixe o celular e a TV na mesma rede Wi-Fi.
- Na tela do app, toque em **Parear** e informe o IP da TV (Configurações da TV → Rede).
- Toque em **Iniciar**. A TV mostrará um código de seis caracteres; digite-o no app e toque em **Parear**.
- Aceite a solicitação de controle remoto na TV, caso ela apareça.

O app guarda a identidade de pareamento no armazenamento privado do Android. Se limpar os dados do app ou reinstalá-lo, será necessário parear novamente.
