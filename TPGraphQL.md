|**Université de Carthage**<br>**Ecole Nationale**<br>**d'Ingénieurs de Carthage**|**TP**<br>**Web service**|**3ING Génie Informatique**|
|---|---|---|
||**_GraphQL_**||
||**2026-2027**||



# **Objectif** 

Créer une API GraphQL pour gérer des livres, des auteurs, des catégories de livres dans une bibliothèque. L'API GraphQL permettra de récupérer des informations sur les livres, leurs auteurs, et leurs catégories ainsi que d'ajouter de nouveaux livres et auteurs. 

**Tâches à accomplir :** 

**1.** Créer un projet Spring que vous le nommez BookDetails et ajoutez les dépendances suivantes : 

   - Spring Web, and 

Spring for GraphQL 

**2.** Définir des record Book, Author et Catégorie : à travers des enregistrements (record) respectant la définition suivante : 

   - Book : 

      - id (String) 

      - title (String) 

      - authorId (String, clé étrangère vers l'auteur) 

      - categoryId (String, clé étrangère vers la categorie) 

      - pageCount (int) 

   - Author : 

      - id (String) 

      - firstname (String) 

      - lastname (String) 

   - Category : 

      - id (String) 

      - type (String) 

      - description (String) 

1 

**3. Définissez le schéma GraphQL dans un fichier nommé schema.graphqls dans le répertoire src/main/resources/graphql avec le contenu suivant :** 

```
type Query {
    bookById(id: ID): Book
    authorById(id: String): Author
    categoryById(id: String): Category }
type Book {
    id: ID
    name: String
    pageCount: Int
    author: Author
    category: Category
}
type Author {
    id: ID
    firstName: String
    lastName: String
}
type Category {
    id: ID
    type: String
    description: String
}
```

**4. Ajoutez le contenu suivant au fichier bookDetails/BookController.java pour implémenter les nouvelles fonctionnalités ou mutations nécessaires dans la classe contrôleur pour gérer les requêtes GraphQL** 

```
@Controller
public class BookController {
    @QueryMapping
    public Book bookById(@Argument String id) {
        return Book.getById(id);
    }
    @SchemaMapping
    public Author author(Book book) {
        return Author.getById(book.authorId());
    }
    @SchemaMapping
    public Category category(Book book){
        return Category.getById(book.categoryID()); }
}
```

## **5. Exécutez la requête selon l’environnement GraphiQL** 

Graphiql est une interface visuelle utile pour rédiger et exécuter des requêtes GraphQl. Activez GraphiQL en ajoutant cette configuration dans le fichier application.properties. 

**spring.graphql.graphiql.enabled=true** 

Cela activera GraphiQL par défaut à l'URL /graphiql. Lancer la requête http://localhost:8080/graphiql query bookDetails { bookById(id: "book-1") { id 

2 

name pageCount author { id firstName } category { id type description } } } 

## **6. Ajouter une mutation addBook à votre projet GraphQL, suivez ces étapes :** 

## **5.1. Définir la mutation dans le schéma GraphQL** : 

type Mutation { 

addBook(id: String!, name: String!, pageCount: Int!, authorId: String!, categoryId: String!): Book 

} 

## **5.2. Créer la méthode de mutation dans le contrôleur** : 

@MutationMapping 

public Book addBook(@Argument String id, @Argument String name, @Argument int pageCount, @Argument String authorId, @Argument String categoryId) { 

Book newBook = new Book(id, name, pageCount, authorId, categoryId); Book. _addBook_ (newBook); return newBook; } 

## **5.3. Exécuter la mutation via l’outil graphiql** 

mutation { 

addBook(id: "book-6", name: "A", pageCount: 300, authorId: "author-6", categoryId: "cat-1") { id 

name pageCount 

} } 

3 

