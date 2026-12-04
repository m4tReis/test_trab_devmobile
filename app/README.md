# Complexo Esportivo Santos e Schein

Aplicativo Android em Java para agendamento de horarios em campos de futebol do Complexo Esportivo Santos e Schein. O projeto esta preparado para rodar sem backend no modo mock/dev e para usar chamadas HTTP reais no modo remoto/prod.

## Tecnologias

- Java 21
- Gradle e Android Gradle Plugin
- AndroidX, Fragment, RecyclerView, SwipeRefreshLayout, ViewModel e LiveData
- Material Components (Material 3 na área do administrador)
- Retrofit, OkHttp e Gson
- Lombok
- JUnit, Mockito e AndroidX Arch Core Testing

## Arquitetura

O app segue Clean Architecture com separacao entre apresentacao, dominio, dados e infraestrutura compartilhada.

- `core`: configuracao, rede, sessao, erros e utilitarios.
- `domain`: modelos, contratos de repositorio e casos de uso. Nao depende de Android, Retrofit, DTOs ou UI.
- `data`: APIs Retrofit, DTOs, mappers, repositorios remotos e repositorios mockados em memoria.
- `presentation`: Fragments, ViewModels, adapters, estado de tela e navegacao.

Os use cases dependem apenas das interfaces em `domain.repository`. Os ViewModels chamam use cases e expoem `LiveData<UiState<T>>`. Os repositorios remotos convertem DTOs para modelos de dominio e usam um mapeamento centralizado de erros amigaveis.

## Estrutura

```text
com.santosschein.app
|-- core
|   |-- config
|   |-- error
|   |-- network
|   |-- session
|   `-- util
|-- data
|   |-- mock
|   |-- remote
|   |   |-- api
|   |   |-- dto
|   |   `-- mapper
|   `-- repository
|-- domain
|   |-- model
|   |-- repository
|   `-- usecase
`-- presentation
    |-- admin        (AdminActivity: painel, acessos, usuarios e conta)
    |-- auth
    |-- home
    |-- navigation
    |-- profile
    `-- reservation
```

## Como abrir no Android Studio

1. No Android Studio, abra a pasta `app/` deste repositorio (a que contem `settings.gradle`), e nao a raiz `ComplexoSantosSchein/`.
2. Aguarde a sincronizacao do Gradle.
3. Abra `Build Variants`.
4. Selecione `mockDebug` para rodar sem backend ou `prodDebug` para chamadas HTTP locais.
5. Execute o app em um emulador ou dispositivo.

Se o Android Studio mostrar a mensagem `Can't find module entity`, feche e reabra o projeto depois da sincronizacao Gradle. O modulo esperado e `Complexo_Santos_e_Schein.app`.

## Modo mock/dev

Use o Build Variant `mockDebug`. Nesse modo, os repositorios usam dados em memoria e nao dependem de servidor real.

Credenciais mock:

```text
Cliente:        usuario@teste.com / 123456
Administrador:  admin@teste.com   / 123456
```

Fluxos cobertos no mock: login, cadastro (a conta criada também consegue entrar), home, nova reserva, reservas futuras, reservas passadas, cancelamento, perfil, logout e a área do administrador. No mock, cada login e logout feito no app também entra no histórico de acessos, junto com um histórico de exemplo (a mesma conta em dois aparelhos, sessões expiradas e saídas confirmadas).

### Instalar num celular sem PC nem servidor

1. No Android Studio, com o Build Variant `mockDebug`, use **Build → Build App Bundle(s) / APK(s) → Build APK(s)**. O arquivo fica em `app/build/outputs/apk/mock/debug/app-mock-debug.apk`.
2. Passe o APK para o celular e abra o arquivo, permitindo "instalar apps desconhecidos" para aquela origem.
3. O app aparece como **Santos e Schein (demo)**. A versão `prod` usa o nome normal, então as duas podem ficar instaladas juntas.

O app roda inteiro no celular, inclusive em modo avião. Os dados do modo mock ficam só naquele aparelho e recomeçam quando o app é fechado.

## Modo remoto/prod

Use o Build Variant `prodDebug` ou `prodRelease`. Nesse modo, os repositorios usam Retrofit e OkHttp para chamar o backend configurado.

A URL padrao e:

```text
http://10.0.2.2:8080/
```

No emulador Android, `10.0.2.2` aponta para o `localhost` da maquina host. Em dispositivo fisico, use o IP da maquina que executa o backend (veja abaixo).

## Configurar URL base

O flavor `prod` le a URL, nesta ordem:

1. `-PapiBaseUrl=...` na linha de comando do Gradle;
2. `api.base.url=...` no `local.properties` desta pasta (nao vai para o Git);
3. o padrao `http://10.0.2.2:8080/` (emulador).

Exemplo para celular fisico na mesma rede do computador do back:

```properties
# app/local.properties
api.base.url=http://192.168.0.10:8080/
```

Os builds de **debug** aceitam HTTP sem TLS em qualquer endereco, por causa de `src/debug/res/xml/network_security_config.xml`. O build de release continua aceitando HTTP apenas para `10.0.2.2` e `localhost`. O flavor `mock` nao faz chamadas HTTP.

## Sessao e saida da conta (Parte 3)

- **Login:** o app envia o nome do aparelho no cabecalho `X-Device-Name`, que aparece no historico de acessos do administrador.
- **Sair da conta:** chama `POST /api/v1/auth/logout` fora da thread principal e sempre apaga o token local. Sem conexao, o app sai mesmo assim e avisa que o servidor nao confirmou a saida; a sessao expira sozinha no servidor.
- **Sessao recusada:** se o servidor recusar o token (sessao vencida ou encerrada), o app apaga o token, volta ao login e mostra "Sessão expirada. Entre novamente.". Credenciais erradas continuam mostrando "E-mail ou senha invalidos.".
- **Log HTTP em debug:** registra so os cabecalhos, com o `Authorization` oculto; a senha do login nao aparece no log.

## Área do administrador (Parte 3, RF12)

A consulta administrativa fica no próprio aplicativo, separada das telas do cliente:

- **Entrada:** o administrador entra pela mesma tela de login. Depois do login, o app consulta `GET /api/v1/users/me` e, com o perfil `ADMIN`, abre a `AdminActivity`. Ao reabrir o app, o perfil salvo leva direto para essa área.
- **Permissão:** é sempre verificada no servidor.
  - **401** (sessão vencida ou encerrada): volta ao login com "Sessão expirada. Entre novamente.".
  - **403** (conta sem perfil ADMIN): volta à área do cliente com "Acesso restrito ao administrador.".
- **Visual:** tema Material 3 próprio (`Theme.ComplexoSantosESchein.Admin`), com as cores da marca, tema claro e escuro e navegação inferior.
- **Painel:** acessos de hoje, dos últimos 7 ou dos últimos 30 dias, com:
  - a distribuição por situação (em aberto, saída confirmada e expirada);
  - o total de usuários diferentes;
  - as contas cadastradas e os 5 acessos mais recentes.
  Tocar em uma situação abre o histórico já filtrado.
- **Acessos:** o histórico do RF12, do mais recente para o mais antigo.
  - **Filtros:** período (calendário), usuário (busca por nome ou e-mail) e situação.
  - **Lista:** carrega mais páginas ao rolar e atualiza ao puxar a tela para baixo.
  - **Cada acesso mostra:** nome, aparelho, data e hora do login e do logout ("—" quando não há logout) e a situação.
  - **Detalhes:** tocar no acesso mostra a validade e o encerramento da sessão.
  - **Sem resultados:** "Nenhum acesso encontrado para os filtros informados".
- **Usuários:** contas cadastradas com busca e filtro por perfil. Tocar numa conta abre o histórico dela.
- **Conta:** dados do administrador, fuso dos horários e servidor. "Sair da conta" encerra a sessão no servidor pelo mesmo fluxo de log dos clientes.
- **Somente leitura:** o app não altera nem apaga o histórico.

Entre com `admin@teste.com` / `123456` nos dois modos. No modo remoto, essa conta é criada pelo seed do Flyway no Docker Compose; para promover outra conta a `ADMIN`, veja o README da raiz.

## Testes

Rodar testes unitarios:

```powershell
.\gradlew.bat test --console=plain
```

Rodar build completo com lint, testes e assemble:

```powershell
.\gradlew.bat clean build --console=plain
```

Gerar APK de desenvolvimento:

```powershell
.\gradlew.bat assembleMockDebug --console=plain
```

## Endpoints esperados

- `POST /api/v1/auth/login`
- `POST /api/v1/auth/register`
- `POST /api/v1/auth/logout`
- `GET /api/v1/users/me/reservations/next`
- `GET /api/v1/reservations/available-days?year=2026&month=7`
- `GET /api/v1/reservations/available-slots?date=2026-07-10`
- `POST /api/v1/reservations`
- `GET /api/v1/users/me/reservations?status=upcoming`
- `GET /api/v1/users/me/reservations?status=past`
- `DELETE /api/v1/users/me/reservations/{reservationId}`
- `GET /api/v1/users/me` (inclui `role`: `CLIENTE` ou `ADMIN`)
- `GET /api/v1/admin/access-logs?from=&to=&userId=&status=&order=desc&page=&size=` (somente ADMIN)
- `GET /api/v1/admin/access-logs/summary?from=&to=` (somente ADMIN)
- `GET /api/v1/admin/users` (somente ADMIN)

## Observacoes importantes

- Esta pasta contem apenas o app Android. O backend fica em [`../back`](../back/README.md).
- Este projeto nao usa Room, SQLite, Realm ou qualquer banco local para regras de negocio.
- O modo mock usa dados simulados em memoria.
- A sessao usa `SharedPreferences` apenas para token JWT e dados minimos de sessao.
- O modo remoto usa HTTP na rede local; em um servidor compartilhado, use HTTPS.

## Troubleshooting

O ambiente local pode ter inspecao HTTPS por antivirus/proxy, gerando falhas como `PKIX path building failed` ou `certificate_unknown`. Nesse caso, aponte o Gradle para um truststore local no `gradle.properties` do **seu usuario** (`%USERPROFILE%\.gradle\gradle.properties`), e nao no `gradle.properties` do projeto, para nao quebrar o build dos outros integrantes. O comentario em [gradle.properties](gradle.properties) mostra o formato.

Se os certificados locais forem regenerados, recrie esse truststore antes de sincronizar ou rodar os testes novamente.
