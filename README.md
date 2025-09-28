# Guide Architecture API Kotlin Ktor

Ce guide présente l'architecture mise en place pour développer une API REST avec Kotlin et Ktor.

## Setup

### Installation PostgreSQL

#### macOS
```bash
# Avec Homebrew
brew install postgresql@15
brew services start postgresql@15

# Créer la base de données
createdb iut
```

#### Linux (Ubuntu/Debian)
```bash
sudo apt update
sudo apt install postgresql postgresql-contrib
sudo systemctl start postgresql

# Créer la base de données
sudo -u postgres createdb iut
```

#### Windows
Télécharger et installer depuis : https://www.postgresql.org/download/windows/

### Configuration de la base de données

1. **Connexion simple (sans mot de passe)**
```yaml
# src/main/resources/application.yaml
postgres:
  url: "jdbc:postgresql://localhost:5432/iut"
```

2. **Connexion avec identifiants**
```yaml
postgres:
  url: "jdbc:postgresql://localhost:5432/iut?user=username&password=password"
```

### Lancer l'application

```bash
# Avec base de données PostgreSQL
./gradlew run

# Sans base de données (utilise une base H2 en mémoire)
./gradlew run --args="--no-database"
```

L'option `--no-database` créé une base de données temporaire en mémoire qui :
- Ne nécessite aucune installation
- Se réinitialise à chaque lancement
- Parfait pour les tests et le développement rapide


## Structure du projet

```
src/main/kotlin/
├── domain/
│   ├── dto/           # Data Transfer Objects
│   ├── entities/      # Entités métier
│   ├── errors/        # Gestion des erreurs
│   └── validators/    # Validateurs de données
├── repositories/      # Couche d'accès aux données
├── services/         # Logique métier
├── routes/           # Définition des endpoints
└── plugins/          # Configuration Ktor
```

## Gestion des erreurs

Le système utilise un type `Result` pour encapsuler les succès et échecs :

```kotlin
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Failure(val error: DomainError) : Result<Nothing>()
}
```

Les erreurs métier héritent de `DomainError` :

```kotlin
sealed class DomainError(val code: String, override val message: String) : Exception(message) {
    data class NotFound(val resource: String, val id: Any? = null) : DomainError(...)
    data class ValidationFailed(val errors: List<FieldError>) : DomainError(...)
    // Autres types d'erreurs
}
```

## Création d'un nouveau module

### 1. Définir les DTOs

Créer les objets de transfert dans `domain/dto/` :

```kotlin
@Serializable
data class CreateProductDto(
    val name: String,
    val price: Double,
    val categoryId: Long
)

@Serializable
data class ProductResponseDto(
    val id: Long,
    val name: String,
    val price: Double,
    val categoryId: Long,
    val createdAt: String
)
```

### 2. Créer l'entité

Définir l'entité métier dans `domain/entities/` :

```kotlin
data class Product(
    val id: Long? = null,
    val name: String,
    val price: Double,
    val categoryId: Long,
    val createdAt: LocalDateTime = LocalDateTime.now()
)
```

### 3. Implémenter le validateur

Ajouter la validation dans `domain/validators/` :

```kotlin
class CreateProductValidator : Validator<CreateProductDto> {
    override fun validate(data: CreateProductDto): Result<CreateProductDto> {
        val errors = mutableListOf<FieldError>()
        
        if (data.name.isBlank()) {
            errors.add(FieldError("name", "Name is required"))
        }
        
        if (data.price <= 0) {
            errors.add(FieldError("price", "Price must be positive"))
        }
        
        return if (errors.isEmpty()) {
            Result.Success(data)
        } else {
            Result.Failure(ErrorFactory.validation(*errors.toTypedArray()))
        }
    }
}
```

### 4. Créer le repository

Implémenter l'accès aux données dans `repositories/` :

```kotlin
interface ProductRepository {
    suspend fun findAll(): Result<List<Product>>
    suspend fun findById(id: Long): Result<Product?>
    suspend fun create(product: Product): Result<Product>
    suspend fun update(id: Long, product: Product): Result<Product>
    suspend fun delete(id: Long): Result<Boolean>
}

class ProductRepositoryImpl(private val dataSource: DataSource) : ProductRepository {
    override suspend fun findAll(): Result<List<Product>> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "SELECT * FROM products"
                val statement = connection.prepareStatement(sql)
                val resultSet = statement.executeQuery()
                
                val products = mutableListOf<Product>()
                while (resultSet.next()) {
                    products.add(resultSet.toProduct())
                }
                
                Result.Success(products)
            }
        } catch (e: Exception) {
            Result.Failure(DomainError.Internal("Failed to fetch products", e))
        }
    }
    
    // Autres méthodes...
}
```

### 5. Développer le service

Implémenter la logique métier dans `services/` :

```kotlin
class ProductService(private val productRepository: ProductRepository) {
    
    suspend fun getAllProducts(): Result<List<ProductResponseDto>> {
        return when (val result = productRepository.findAll()) {
            is Result.Success -> Result.Success(result.data.map { it.toResponseDto() })
            is Result.Failure -> result
        }
    }
    
    suspend fun createProduct(createProductDto: CreateProductDto): Result<ProductResponseDto> {
        val product = Product(
            name = createProductDto.name,
            price = createProductDto.price,
            categoryId = createProductDto.categoryId
        )
        
        return when (val result = productRepository.create(product)) {
            is Result.Success -> Result.Success(result.data.toResponseDto())
            is Result.Failure -> result
        }
    }
    
    private fun Product.toResponseDto(): ProductResponseDto {
        return ProductResponseDto(
            id = id!!,
            name = name,
            price = price,
            categoryId = categoryId,
            createdAt = createdAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        )
    }
}
```

### 6. Définir les routes

Créer les endpoints dans `routes/` :

```kotlin
fun Route.productRoutes(productService: ProductService) {
    route("/products") {
        
        get {
            when (val result = productService.getAllProducts()) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiResponse(success = true, data = result.data)
                    )
                }
                is Result.Failure -> throw result.error
            }
        }
        
        post {
            val createProductDto = call.receiveValidated(CreateProductValidator())
            
            when (val result = productService.createProduct(createProductDto)) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.Created,
                        ApiResponse(success = true, data = result.data)
                    )
                }
                is Result.Failure -> throw result.error
            }
        }
        
        // Autres endpoints...
    }
}
```

### 7. Configurer l'injection de dépendances

Ajouter dans `ServiceLocator` :

```kotlin
class ServiceLocator {
    // Repositories
    val productRepository by lazy {
        ProductRepositoryImpl(dataSource)
    }
    
    // Services
    val productService by lazy {
        ProductService(productRepository)
    }
}
```

### 8. Enregistrer les routes

Ajouter dans `plugins/Routing.kt` :

```kotlin
fun Application.configureRouting(services: ServiceLocator) {
    routing {
        route("/api/v1") {
            userRoutes(services.userService)
            productRoutes(services.productService) // Nouvelle ligne
        }
    }
}
```

## Documentation Swagger

La documentation est générée automatiquement via le fichier `openapi/documentation.yaml`.

Pour ajouter de nouveaux endpoints à la documentation :

1. Définir le path dans la section `paths`
2. Ajouter les schémas dans `components/schemas`
3. Spécifier les réponses possibles

Exemple pour un nouvel endpoint :

```yaml
/products:
  get:
    tags:
      - Products
    summary: Récupérer tous les produits
    responses:
      '200':
        description: Liste des produits
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/ApiResponse'
```

Accès à la documentation :
- Interface Swagger : http://localhost:2020/swagger
- Spécification OpenAPI : http://localhost:2020/openapi

## Middleware de validation

Le middleware `receiveValidated` permet de valider automatiquement les données d'entrée :

```kotlin
post {
    val data = call.receiveValidated(MonValidateur())
    // data est déjà validé ici
}
```

En cas d'erreur de validation, une exception `DomainError.ValidationFailed` est automatiquement levée et gérée par le système d'erreur global.

## Base de données

Le projet utilise H2 en mémoire pour le développement. Les tables sont créées automatiquement au démarrage via les repositories.

Pour ajouter une nouvelle table :

1. Créer la méthode `createTableIfNotExists()` dans le repository
2. L'appeler dans le constructeur du repository

## Tests

Pour tester les endpoints :

```bash
# Créer un produit
curl -X POST http://localhost:2020/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Produit Test", "price": 19.99, "categoryId": 1}'

# Récupérer tous les produits
curl -X GET http://localhost:2020/api/v1/products
```

## Bonnes pratiques

- Toujours retourner un type `Result` depuis les repositories et services
- Utiliser les validateurs pour toutes les données d'entrée
- Lancer des `DomainError` spécifiques selon le contexte
- Documenter chaque endpoint dans le fichier OpenAPI
- Suivre la structure de dossiers établie
- Nommer les classes de façon cohérente (suffixes Repository, Service, Validator)


## Authentification et autorisation

Le système d'authentification utilise JWT avec des rôles hiérarchiques (USER, ADMIN).

### Configuration

```kotlin
// Définir les routes avec protection par rôle
userRoute("/user") {
    get { /* accessible par USER et ADMIN */ }
}

adminRoute("/admin") {
    get { /* accessible par ADMIN uniquement */ }
}

protectedRoute("/profile") {
    get { /* accessible par tout utilisateur authentifié */ }
}

publicRoute("/public") {
    get { /* accessible sans authentification */ }
}
```

### Endpoints disponibles

**Authentification :**
- `POST /auth/register` - Inscription utilisateur
- `POST /auth/login` - Connexion utilisateur  
- `GET /auth/me` - Informations utilisateur connecté

**Test d'autorisation :**
- `GET /api/public` - Endpoint public
- `GET /api/protected` - Endpoint protégé (authentification requise)
- `GET /api/user` - Endpoint USER (rôle USER ou ADMIN)
- `GET /api/admin` - Endpoint ADMIN (rôle ADMIN uniquement)

**Gestion des utilisateurs :**
- `GET /users` - Liste tous les utilisateurs (ADMIN)
- `POST /users` - Créer un utilisateur (ADMIN)
- `GET /users/{id}` - Voir un utilisateur (utilisateur propriétaire ou ADMIN)
- `PUT /users/{id}` - Modifier un utilisateur (ADMIN)
- `DELETE /users/{id}` - Supprimer un utilisateur (ADMIN)

### Script de test

Lancer le script de test complet :

```bash
./test_auth.sh
```

Le script teste automatiquement :
- Inscription et connexion avec utilisateur unique par exécution
- Tous les endpoints avec permissions appropriées
- Gestion des erreurs et refus d'accès
- Format des réponses JSON

## Test

```./gradlew test```
 ```./gradlew test jacocoTestReport```

 Retrouvable dans build/reports/index.html