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
├── image/      StickerProcessor, StickerImporter, BackgroundRemover (+ implementações)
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
| Adapter | `PackListAdapter`, `StickerGridAdapter` |

## Limitações conhecidas

- A remoção de fundo não usa IA: funciona bem com fundo liso, mal com fotos.
- Fotos de câmera podem sair rotacionadas (a orientação EXIF ainda não é lida).
- Depois de editar um pacote já adicionado, toque em "Enviar ao WhatsApp" de novo.

## Licença

[PolyForm Noncommercial 1.0.0](LICENSE.md): livre para uso pessoal, estudo, pesquisa e
modificação. **Uso comercial não é permitido.** Para licenciamento comercial, entre em
contato com o autor.

"WhatsApp" é marca registrada da Meta Platforms, Inc. Este projeto não é afiliado à Meta.
