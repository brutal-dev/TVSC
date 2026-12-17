# TV Screen Control (TVSC)

App para **Android TV 9+ (API 28+)** que ajusta o conforto visual da tela por **overlay escuro** (sem root): brilho de escurecimento, modo noturno (filtro quente com intensidade) e agendamento por horário com efeitos próprios dentro da janela. Interface em **pt-BR e inglês**, navegável 100% por **D-pad** (controle remoto), tema escuro e contraste WCAG 2.2 AA.

## Release 1.0.0

- APK de sideload: `TVSC-1.0.0-debug.apk` anexo na [release v1.0.0](../../releases/tag/v1.0.0). Build **debug** (sideload pessoal/teste); assinatura de release formal fica para uma etapa futura de distribuição (ver `docs/07-seguranca.md` §6, S-02/S-03).
- A única permissão necessária é **sobreposição** (o app orienta o fluxo de concessão por banner + dialog).

### Instalar na TV via LocalSend (recomendado)

O **LocalSend** (gratuito e open source, similar ao AirDrop em rede local) permite enviar o APK direto para a TV, sem pendrive nem ADB:

1. Instale o **LocalSend** na TV e no computador (ou celular). Na Android TV, se o app não aparecer na loja do aparelho, sideload do APK do LocalSend (site oficial: localsend.org).
2. Garanta que TV e computador estejam na **mesma rede** (o LocalSend descobre os dispositivos na rede local).
3. No computador, baixe o `TVSC-1.0.0-debug.apk` da [release v1.0.0](../../releases/tag/v1.0.0).
4. No LocalSend do computador, selecione o arquivo e envie para a TV (destino aparece na lista de dispositivos).
5. Na TV, **aceite o arquivo recebido** no LocalSend e conclua a instalação (aceite instalar de origem externa, se o aparelho avisar).
6. Abra o **TV Screen Control** e conceda a permissão de sobreposição pelo banner que o app mostra.

Alternativas de sideload: `adb install -r TVSC-1.0.0-debug.apk` (USB/com rede ADB) ou arquivo em pendrive/rede conforme o aparelho.

## O que o app faz (e não faz) com a tela

O app **não compromete a saúde da tela**: a camada é translúcida e uniforme em tela cheia (sem padrões estáticos de burn-in), não altera brilho de hardware nem backlight, não intercepta toque, é removida do WindowManager quando tudo está em 0%/inativo e — desde o singleton por processo (ADR-007) — não empilha entre sessões. Em OLED/AMOLED a menor emissão até reduz desgaste; em LCD não há efeito no backlight. Análise completa em `docs/07-seguranca.md` §8 (**Saúde da tela**).

## Funcionalidades principais

- **Tela:** slider de escurecimento 0–100% (overlay), ajuste por D-pad.
- **Conforto noturno:** toggle + slider de intensidade do filtro quente; ajuste gated por click (OK) no slider.
- **Agendamento:** início/término com steppers de ±30 min, Salvar, e sliders próprios da janela (Intensidade noturna / Brilho na janela), também gated por click; navegação ↓/↑ entre os sliders da linha.
- **Chip de status:** Ativo/Inativo reflete efeito aplicado (limiar de 5%).
- **Retorno ao usuário (RF-10):** háptico + sonoro na ativação e Toasts de resultado/eventos.
- **Persistência (RF-06):** configurações mantidas entre sessões; sair/voltar não altera valores nem empilha overlay.

## Documentação

| Doc | Conteúdo |
|---|---|
| `docs/01-requisitos.md` | RF/RNF, regras de negócio, critérios de aceite |
| `docs/02-ux-ui.md` | Layout (faixas D-14), tokens, rodadas de refinamento 1–16, auditoria gestaltiana |
| `docs/03-arquitetura.md` | Stack, módulos, modelo de ameaças, ADRs |
| `docs/06-testes.md` | Gates A/A2/B/B2/C, defeitos D-07…D-16, log de rodadas |
| `docs/07-seguranca.md` | STRIDE/OWASP, achados, **saúde da tela (§8)** |
| `docs/adr/` | ADR-001…ADR-007 (overlay vs hardware, AlarmManager, Compose, DataStore, locales, módulo único, overlay singleton) |
| `docs/STATUS.md` | Etapas do SDLC, rodadas pós-SDLC, pendências |

## Build e testes

Requer JDK 21 + Android SDK. Gate completo:

```
gradlew.bat :app:testDebugUnitTest :core:test :app:assembleDebug :app:lintDebug
```

52 testes unitários (Robolectric/compose-test), 0 falhas no release 1.0.0 (rodadas pós-SDLC D-07…D-20 incluídas).