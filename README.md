# feedreader-jsf

Aplicação web **Jakarta Faces 4.1 + PrimeFaces 16** para gerenciamento (CRUD) e leitura de feeds **RSS/Atom**, modernizada para **Java 25 LTS**, **Hibernate ORM 6.6 LTS + HikariCP**, **PostgreSQL 17**, **Apache Tomcat 11** e containerização com **Kiri** ([runkiri.com](https://runkiri.com/)).

> Referência original do projeto: https://deividnn.blogspot.com.br/2017/11/gerenciando-rss-com-primefaces.html

---

## O que o projeto faz

O `feedreader-jsf` permite cadastrar, listar, filtrar, ordenar, editar, excluir e ler feeds RSS/Atom diretamente no navegador:

1. **Listagem de feeds:** exibe os feeds persistidos no banco de dados PostgreSQL em uma `p:dataTable` com ordenação e filtro por código, descrição, URL e data/hora.
2. **Cadastro e edição:** ao clicar em **Inserir** ou **Editar**, abre o formulário validado (`Descrição` e `URL` obrigatórios), normaliza a descrição em maiúsculas, registra a data/hora atual (`LocalDateTime`) e persiste via Hibernate ORM com controle transacional automático por interceptador CDI (`@Transactional`).
3. **Exclusão segura:** solicita confirmação via `p:confirmDialog`, reanexa entidades destacadas quando necessário e remove o registro da base.
4. **Leitura de RSS/Atom:** ao clicar em **Ver**, o `FeedReaderService` (baseado em `com.apptasticsoftware:rssreader`) consulta a URL do feed e exibe título, descrição, data de publicação formatada e link externo para cada matéria.

---

## Estrutura do projeto

```text
feedreader-jsf/
├── compose.yaml                                                # Stack Kiri/Docker Compose (PostgreSQL 17 + Tomcat 11)
├── Dockerfile                                                  # Build multi-stage (Maven 3.9/JDK 25 → Tomcat 11/JRE 25)
├── .dockerignore                                               # Exclusões de contexto de build da imagem
├── .gitignore                                                  # Exclusões Git (target, IDEs, logs)
├── pom.xml                                                     # Manifesto Maven (Java 25, Jakarta EE 11, testes)
├── README.md                                                   # Documentação completa do projeto
├── scripts/
│   ├── setup-env.ps1                                           # Setup idempotente Windows (JDK 25, Maven, Kiri)
│   └── setup-env.sh                                            # Setup idempotente Linux (JDK 25/Temurin, Maven, Kiri)
└── src/
    ├── main/
    │   ├── java/com/deividnn/feedreader/
    │   │   ├── bean/FeedBean.java                              # Managed bean @ViewScoped (CRUD e leitura de feeds)
    │   │   ├── dao/FeedDAO.java                                # Operações de persistência com Hibernate 6
    │   │   ├── entity/Feed.java                                # Entidade JPA mapeada na tabela feed
    │   │   ├── entity/FeedItem.java                            # Record imutável representando um item RSS/Atom
    │   │   ├── service/FeedReaderService.java                  # Serviço de leitura e conversão de feeds RSS/Atom
    │   │   └── util/
    │   │       ├── AppContext.java                             # Listener Servlet para ciclo de vida e drivers JDBC
    │   │       ├── hibernate/
    │   │       │   ├── HibernateSF.java                        # Gerenciador @RequestScoped de Session Hibernate
    │   │       │   ├── SessionFactoryBuilder.java              # Singleton produtor da SessionFactory + overrides DB_*
    │   │       │   ├── Transactional.java                      # Anotação CDI de demarcação transacional
    │   │       │   └── TransactionManager.java                 # Interceptador CDI de begin/commit/rollback
    │   │       └── jsf/FacesUtil.java                          # Mensagens FacesMessage e updates AJAX PrimeFaces
    │   ├── resources/
    │   │   └── hibernate.cfg.xml                               # Configuração base do Hibernate ORM + HikariCP
    │   └── webapp/
    │       ├── index.xhtml                                     # Interface principal Jakarta Faces 4.1 + PrimeFaces 16
    │       ├── META-INF/context.xml                            # Registro JNDI do BeanManager no Apache Tomcat 11
    │       └── WEB-INF/
    │           ├── beans.xml                                   # Descritor CDI 4.1 com interceptador TransactionManager
    │           └── web.xml                                     # Descritor Jakarta Servlet 6.1 + FacesServlet + Weld
    └── test/
        └── java/com/deividnn/feedreader/
            ├── FeedReaderE2EIT.java                            # Teste E2E (WAR real + Tomcat 11 embarcado + H2 + HtmlUnit)
            ├── bean/FeedBeanTest.java                          # Testes unitários do FeedBean
            ├── dao/FeedDAOTest.java                            # Testes unitários do FeedDAO
            ├── entity/FeedTest.java                            # Testes unitários da entidade Feed
            ├── service/FeedReaderServiceTest.java              # Testes unitários do FeedReaderService
            └── util/hibernate/
                ├── HibernateSFTest.java                        # Testes unitários do HibernateSF
                └── TransactionManagerTest.java                 # Testes unitários do TransactionManager
```

---

## Tecnologias e versões

| Componente | Tecnologia / Artefato | Versão |
| :--- | :--- | :--- |
| **Runtime** | Eclipse Temurin JDK / JRE (Java LTS) | `25` |
| **Servidor Web / Servlet** | Apache Tomcat (`tomcat:11-jre25`) / Jakarta Servlet API | `11` / `6.1.0` |
| **Jakarta Faces** | Eclipse Mojarra (`org.glassfish:jakarta.faces`) | `4.1.21` |
| **Componentes UI** | PrimeFaces (`org.primefaces:primefaces`) | `16.0.3` |
| **Leitor RSS/Atom** | Apptastic RSS Reader (`com.apptasticsoftware:rssreader`) | `3.12.0` |
| **CDI** | JBoss Weld Servlet (`org.jboss.weld.servlet:weld-servlet-shaded`) | `6.0.4.Final` |
| **ORM & Pool** | Hibernate ORM + HikariCP (`org.hibernate.orm:hibernate-core`, `hibernate-hikaricp`) | `6.6.59.Final` |
| **Banco de Dados** | PostgreSQL (`postgres:17-alpine`) / Driver JDBC (`org.postgresql:postgresql`) | `17` / `42.7.15` |
| **Logging** | SLF4J API + Simple (`org.slf4j:slf4j-api`, `slf4j-simple`) / JBoss Logging | `2.0.20` / `3.6.1.Final` |
| **Plugins Maven** | `compiler` / `war` / `surefire` / `failsafe` | `3.16.0` / `3.5.1` / `3.6.1` / `3.6.1` |
| **Testes Unitários** | JUnit Jupiter BOM / Mockito BOM | `6.1.3` / `5.25.0` |
| **Testes Integrados (E2E)** | Tomcat Embed / HtmlUnit / H2 Database | `11.0.24` / `5.9.0` / `2.5.252` |
| **Runtime de Containers** | **Kiri** ([runkiri.com](https://runkiri.com/)) | Última estável |

---

## Pré-requisitos e setup automático

Para instalar e validar automaticamente **JDK 25**, **Apache Maven** e **Kiri**:

### Windows (PowerShell)

```powershell
# Instala pré-requisitos ausentes e valida o ambiente
powershell -ExecutionPolicy Bypass -File scripts\setup-env.ps1

# Apenas revalida o ambiente sem instalar pacotes
powershell -ExecutionPolicy Bypass -File scripts\setup-env.ps1 -SkipInstall
```

### Linux (Bash)

```bash
# Instala pré-requisitos ausentes (com fallback automático para Eclipse Temurin 25) e valida o ambiente
bash scripts/setup-env.sh

# Apenas revalida o ambiente sem instalar pacotes
bash scripts/setup-env.sh --skip-install
```

---

## Como executar localmente com Kiri

1. Selecione o contexto do **Kiri** e suba a stack completa (PostgreSQL 17 + Apache Tomcat 11):

```powershell
docker context use kiri
docker compose up -d --build
```

2. Verifique se ambos os serviços (`feedreader-postgres` e `feedreader-app`) estão com status `Up (healthy)`:

```powershell
docker compose ps
```

3. Acesse a aplicação no navegador:

- **URL principal:** http://localhost:8080/feedreader-jsf/

4. Comandos úteis de operação:

```powershell
# Acompanhar logs da aplicação e do banco
docker compose logs -f

# Encerrar e remover os containers (mantendo o volume de dados do PostgreSQL)
docker compose down

# Encerrar removendo também os dados persistidos no volume do banco
docker compose down -v
```

### Passo a passo para teste manual

1. Abra http://localhost:8080/feedreader-jsf/ e confirme a tabela vazia (`Nenhum feed cadastrado`).
2. Clique em **Inserir**, preencha uma **Descrição** (ex.: `NASA News`) e uma **URL** RSS válida (ex.: `https://www.nasa.gov/rss/dyn/breaking_news.rss`), clique em **Salvar** e confirme no diálogo.
3. Confirme que o feed aparece na tabela com a descrição em maiúsculas e data/hora preenchida.
4. Clique em **Ver** para ler os itens publicados no feed RSS e em **Voltar** para retornar à listagem.
5. Teste **Editar** e **Excluir** confirmando o diálogo.

---

## Como executar os testes

### Somente testes unitários (`*Test`)

```powershell
mvn test
```

### Suíte completa: testes unitários (`*Test`) + teste integrado E2E (`*IT`)

O teste integrado `FeedReaderE2EIT` empacota o WAR real, sobe um **Apache Tomcat 11 embarcado** em porta aleatória com **banco H2 em memória** e executa o fluxo completo de CRUD e leitura de feed RSS via **HtmlUnit**:

```powershell
mvn clean verify
```
