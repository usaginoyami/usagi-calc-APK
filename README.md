# Usagi Calc 🐰

Calculadora da suíte de apps UsagiNoYami. Kotlin + Jetpack Compose, tema vermelho e preto.

## Como abrir
1. Android Studio → **Open** → pasta `usagi-calc`
2. Aguarde o Gradle sincronizar (se pedir, aceite atualizar versões do plugin)
3. Rode no celular ou emulador (`app`)

## Estrutura
- `core-theme/` — módulo compartilhado da suíte: cores da marca, paletas, `UsagiTheme`, `UsagiKey`, `UsagiChip`. Os próximos apps (teclado, gerenciador de arquivos...) usam este mesmo módulo.
- `app/` — a calculadora
  - `CalcEngine.kt` — interpretador de expressões (precedência, % ! ^, funções, π, e, graus/radianos)
  - `CalcViewModel.kt` — estado, histórico, modo científico
  - `CalcScreen.kt` — tela e teclado
  - `src/test/` — testes do motor

## Paleta
| Uso | Cor |
|---|---|
| Fundo | `#0B0B0D` |
| Superfície | `#1A1A1E` |
| Vermelho neon | `#E50914` / brilho `#FF2A2A` |
| Prata | `#D8D8DC` |

Temas alternativos: Violeta e Ciano (botão TEMA).

## Próximos passos
- [ ] PNG do mascote com fundo transparente (hoje é JPG)
- [ ] Olhos do mascote acendendo ao mostrar o resultado
- [ ] Sons nos botões (com opção de desligar)
- [ ] Fonte de traço de pincel nos títulos
- [ ] Salvar histórico e tema escolhido
- [x] Ícone do app (adaptativo, rosto do mascote em `drawable-nodpi/ic_launcher_foreground.png` + fundo preto)
- [ ] Gerar APK e publicar em Releases no GitHub (`usaginoyami/usagi-calc`)
