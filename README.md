# Finanças & Centros de Custo (Minhas Despesas)

Aplicativo Android de controle financeiro pessoal focado em gestão de receitas, despesas recorrentes/parceladas, centros de custo dinâmicos e lançamentos no cartão de crédito.

## Principais Funcionalidades

- **Splash Screen Animada**: Tela inicial 9:16 com barra de carregamento em gradiente esmeralda (`0%` → `100%`).
- **Resumo e Contas do Mês**:
  - Seletor rápido de Mês/Ano e KPIs de **Receitas**, **Total de Despesas** (Pago vs. Falta pagar) e **Saldo Previsto**.
  - **Centros de Custo Dinâmicos**: Criar, editar (renomear/alterar cor) e excluir Centros de Custo com integridade referencial (`costCenterId` opcional: desvincular ou excluir despesas vinculadas).
  - Filtros rápidos por status (`Todas`, `Não Pagas`, `Pagas`), anexo/visualização de comprovantes e *Switch* rápido para marcar como pago.
- **Formulário Unificado "Nova Despesa"**:
  - Formas de pagamento: `PIX`, `BOLETO`, `DÉBITO`, `DINHEIRO` e `CARTÃO DE CRÉDITO`.
  - Fluxo condicional para **Cartão de Crédito** com seed inicial de cartões brasileiros, cadastro rápido (`+ Cadastrar novo cartão`), parcelamento de `1x` a `48x` com prévia em tempo real e geração automática das parcelas mensais.
  - Geração automática de despesas `FIXA_MENSAL` (12 meses) e `PARCELADA`.
- **Análises e Relatórios**:
  - Gráfico de barras comparando **Receitas vs. Despesas** dos últimos 6 meses.
  - Gráfico de rosca (Donut Chart) com distribuição de gastos por Centro de Custo.
- **Ajustes, Backup e Importação**:
  - Importação de planilhas `.csv` / `.xlsx` com mapeamento interativo de colunas.
  - Exportação de relatório mensal em **PDF** e **CSV** compartilhável.
  - Backup e restauração manual em **JSON** e `.db`, bloqueio opcional por **Biometria** (`BiometricPrompt`) e lembretes de vencimento via **WorkManager**.

## Stack Tecnológica

- **Linguagem**: Kotlin
- **UI**: Jetpack Compose + Material Design 3 (tema claro/escuro e cores semânticas)
- **Banco de Dados Local**: Room Database (Entities, DAOs, TypeConverters para `BigDecimal` e `LocalDate`, `RoomDatabase.Callback`)
- **Arquitetura**: MVVM + Repository Pattern + UseCases + Kotlin Coroutines & `StateFlow`
- **Navegação**: Navigation Compose com Bottom Navigation (`Resumo`, `Análises`, `Ajustes`)
- **Background & Segurança**: WorkManager, DataStore Preferences e BiometricPrompt

## Como Executar

1. Abra a pasta do projeto no **Android Studio**.
2. Aguarde o **Gradle Sync** baixar as dependências.
3. Execute em um emulador ou dispositivo Android (API 26+).
