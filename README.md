<p align="center"><img src="docs/icon.png" width="128" alt="Sticker Forge"></p>

# Sticker Forge (Android)

App Android leve (~60 KB) para criar pacotes de figurinhas do WhatsApp direto no celular.
Escolha as imagens, o app converte e envia o pacote ao WhatsApp.

<p align="center">
  <a href="https://github.com/FredericoTatagiba/sticker-forge-android/releases/latest/download/StickerForge.apk"><b>⬇️ Baixar StickerForge.apk</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/FredericoTatagiba/sticker-forge-android/releases">Todas as versões</a>
</p>

## Funcionalidades

- Converte qualquer imagem para figurinha: recorta bordas vazias, centraliza em 512×512 com margem e comprime em WebP abaixo de 100 KB.
- Gera o ícone do pacote (96×96 PNG) automaticamente, ou a partir da figurinha que você escolher.
- Remove fundos de cor sólida (flood fill a partir das bordas). Imagens que já têm transparência passam direto.
- Vários pacotes, de 3 a 30 figurinhas cada (limites do WhatsApp).
- **Figurinhas animadas** a partir de GIF ou vídeo (até 10 s): o app reduz qualidade, fps e duração até caber nos 500 KB do WhatsApp.
- **Atualização automática**: o app verifica novos releases no GitHub, baixa e instala a nova versão (com sua confirmação).
- Integração nativa com WhatsApp e WhatsApp Business via `ContentProvider`.
- Sem dependências: Java puro + SDK do Android, sem AndroidX nem Gradle.

## Instalação

1. No celular, toque em [**Baixar StickerForge.apk**](https://github.com/FredericoTatagiba/sticker-forge-android/releases/latest/download/StickerForge.apk).
2. Abra o arquivo baixado e permita "instalar apps desconhecidos" quando o Android pedir.
3. Se o Play Protect avisar que o app é desconhecido, toque em "Instalar mesmo assim".

Requisitos: Android 5.0 (API 21) ou superior.

## Compilando

Ubuntu/Debian:

```bash
sudo apt install aapt dalvik-exchange apksigner zipalign android-sdk-platform-23 openjdk-17-jdk
./build.sh
```

O APK sai em `build/StickerForge.apk`, assinado com uma chave de debug local.
Para assinar com sua própria chave:

```bash
KS_FILE=minha.jks KS_PASS=senha KS_ALIAS=alias ./build.sh
```

## Arquitetura

```
src/com/fred/stickerforge/
├── data/       StickerPack, PackRepository, FilePackRepository, ServiceLocator
├── image/      StickerProcessor, StickerImporter, StickerFactory, BackgroundRemover (+ implementações)
├── animation/  FrameSource (GIF/vídeo), AnimatedStickerEncoder, AnimatedWebpBuilder
├── update/     UpdateChecker, UpdateInstaller, UpdateController
├── whatsapp/   StickerContentProvider, WhatsAppPublisher
└── ui/         MainActivity, PackActivity, adapters
```

Padrões de projeto:

| Padrão | Onde |
|---|---|
| Repository | `PackRepository` / `FilePackRepository` (persistência em `files/packs/<id>/`) |
| Strategy | `BackgroundRemover` (`EdgeColorBackgroundRemover`, `NoBackgroundRemover`) |
| Facade | `WhatsAppPublisher` esconde o protocolo de Intent do WhatsApp |
| Use Case | `StickerImporter` orquestra decodificação → processamento → gravação |
| Service Locator | `ServiceLocator` compartilha o repositório entre UI e `ContentProvider` |
| Strategy | `StickerFactory` (`StaticStickerFactory`, `AnimatedStickerFactory`) e `FrameSource` (`GifFrameSource`, `VideoFrameSource`) |
| Factory | `FrameSources.open()` escolhe a fonte pelo tipo do arquivo |
| Builder | `AnimatedWebpBuilder` monta o WebP animado (RIFF/VP8X/ANIM/ANMF) em Java puro |
| Chain of Responsibility | tentativas de compressão em `AnimatedStickerEncoder` até caber em 500 KB |
| Facade | `UpdateController` (verificação + diálogo + download + instalação) |
| Adapter | `PackListAdapter`, `StickerGridAdapter` |

## Limitações conhecidas

- A remoção de fundo não usa IA: funciona bem com fundo liso, mal com fotos.
- Fotos de câmera podem sair rotacionadas (a orientação EXIF ainda não é lida).
- Depois de editar um pacote já adicionado, toque em "Enviar ao WhatsApp" de novo.
- Figurinhas não têm som: a API de pacotes de terceiros do WhatsApp só aceita imagem (WebP).
- Vídeos viram um quadrado (sem transparência); a remoção de fundo por cor pode "piscar" entre quadros.
- Converter vídeo é lento: de 10 a 30 s por figurinha num celular médio.

## Publicando uma versão

1. Configure uma única vez os secrets `KEYSTORE_BASE64`, `KS_PASS` e `KS_ALIAS` (Settings → Secrets and variables → Actions).
   Sem eles o release falha de propósito: a atualização automática só funciona com todas as versões assinadas pela mesma chave.
2. Crie um release com tag `vX.Y.Z`. O Actions define `versionName`/`versionCode` a partir da tag, compila e anexa o `StickerForge.apk`.
3. Os apps instalados detectam a nova versão em até 6 h, ou na hora pelo menu **Verificar atualizações**.

## Licença

[PolyForm Noncommercial 1.0.0](LICENSE.md): livre para uso pessoal, estudo, pesquisa e
modificação. **Uso comercial não é permitido.** Para licenciamento comercial, entre em
contato com o autor.

"WhatsApp" é marca registrada da Meta Platforms, Inc. Este projeto não é afiliado à Meta.
