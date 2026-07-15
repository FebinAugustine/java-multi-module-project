# E-Comm — Multi-Module Project Structure

> Auto-generated map of the current folder & file layout for the `com.febin.ecomm` Spring Boot
> multi-module (Maven) e-commerce backend.
>
> Generated: 2026-07-15 · Base package: `com.febin.ecomm`

---

## 1. Architecture Overview

The application is a **Maven multi-module reactor** built on Spring Boot 4.1.0 (Java 25, Lombok 1.18.40, JJWT 0.13.0).

- **`ecomm-parent`** (root `pom.xml`, packaging `pom`) is the parent of every module. It declares all 17 child modules, centralises dependency versions in `<dependencyManagement>`, and configures the Lombok annotation processor globally.
- **`launcher`** is the only module that contains the `@SpringBootApplication` entry point (`EcommApplication`) and the `spring-boot-maven-plugin`. It depends on **every** other module so they all boot together as one executable jar.
- Feature modules are organised **by domain** (auth, user, seller, shop, products, cart, order, payment, inventory, notification, review, search, admin) and share two foundational modules: **`shared`** (cross-cutting DTOs/utils) and **`security`** (JWT + Spring Security config).

### Module dependency graph (compile-time edges)

```
                 ecomm-parent (pom)
                          |
        +-----------------+----------------------------------------+
        |                 |                        |               |
     shared           security                  auth              (other leaf modules)
        ^                 ^                        ^
        |                 |                        |
        |           +-----+                        |
        |           |     |                        |
        |        auth depends on shared + security |
        |                 ^                        |
        |                 |                        |
        |          user depends on auth + security |
        |                 ^                        |
        |                 |                        |
        |        seller depends on auth (+shared/security transitively)
        |                                          |
        |                                    admin depends on user/seller/auth
        |                                          |
        +---------------- launcher depends on ALL modules ----------------+
```

Confirmed edges (from each module's `pom.xml`):
| Module      | Depends on                                  |
|-------------|---------------------------------------------|
| `auth`      | `shared`, `security`                        |
| `user`      | `auth`, `security` (→ `shared` transitively)|
| `seller`    | `auth` (→ `shared`, `security` transitively)|
| `admin`     | `user`, `seller`, `auth`                    |
| `launcher`  | **all 16** other modules                    |

> Note: `shop`, `products`, `cart`, `order`, `payment`, `inventory`, `notification`, `review`, `search` are registered in the parent and wired into `launcher`, but several are still scaffolding (see §3).

---

## 2. Repository Root Layout

```
ecomm/
├── pom.xml                      # ecomm-parent (reactor POM, packaging=pom)
├── mvnw / mvnw.cmd              # Maven wrapper
├── .mvn/                        # Maven wrapper config
├── ecomm.iml
├── HELP.md
├── .gitattributes / .gitignore
├── shared/                      # foundational DTOs + utils
├── security/                    # JWT + Spring Security
├── auth/                        # login/signup + auth models/repos/events
├── user/                        # user profile domain
├── seller/                      # seller profile domain
├── shop/                        # shop domain (scaffold)
├── products/                    # product/category domain (scaffold)
├── cart/                        # cart/wishlist models (scaffold)
├── order/                       # order domain (scaffold)
├── payment/                     # empty placeholder
├── inventory/                   # inventory models (scaffold)
├── notification/                # notification model (scaffold)
├── review/                      # review model (scaffold)
├── search/                      # empty placeholder
├── admin/                       # admin management endpoints
└── launcher/                    # @SpringBootApplication + resources + boot plugin
```

Every module follows the same internal skeleton:
```
<module>/
├── pom.xml
├── src/main/java/com/febin/ecomm/<module>/
├── src/main/resources/        (some modules)
└── src/test/java/...          (auth has tests)
```

---

## 3. Per-Module File Map

### `shared` — `com.febin.ecomm.shared`
Cross-cutting response wrappers and utilities used by every other module.
```
shared/src/main/java/com/febin/ecomm/shared/
├── ReqAndResDto/
│   ├── ApiResponseDto.java          # generic {success, message, data} envelope
│   ├── PaginatedResponse.java        # page wrapper
│   └── PaginationMeta.java           # page metadata (page, size, total)
└── utils/                            # (reserved for shared helpers)
```

### `security` — `com.febin.ecomm.security`
JWT authentication & Spring Security configuration.
```
security/src/main/java/com/febin/ecomm/security/
├── CustomUserDetails.java            # principal model (id, email, roles)
├── SecurityConfig.java               # filter chain, CORS, CSRF, stateless session
├── exception/
│   ├── AlreadyExistException.java
│   ├── AuthorizationRoleNotMatch.java
│   ├── GlobalExceptionHandler.java   # @RestControllerAdvice
│   ├── InvalidCredentialsException.java
│   └── ResourceNotFoundException.java
├── jjwt/
│   ├── AuthEntryPointJwt.java        # 401 handler
│   ├── AuthTokenFilter.java          # validates JWT on each request
│   └── JwtUtils.java                 # token create/parse
└── utils/
    └── GetALong.java                 # static helper to read principal id from Authentication
```

### `auth` — `com.febin.ecomm.auth`
Authentication, signup/login, credential storage, and domain events.
```
auth/src/main/java/com/febin/ecomm/auth/
├── config/
│   └── DataInitializer.java          # CommandLineRunner seeds admin/user/seller (idempotent)
├── controller/
│   ├── AdminAuthController.java
│   ├── ProtectedAuthController.java
│   ├── SellerAuthController.java
│   └── UserAuthController.java
├── event/
│   ├── SellerDeletedEvent.java
│   ├── SellerDeletionListener.java   # deletes SellerModel from auth DB on event
│   ├── SellerRegisteredEvent.java
│   ├── UserDeletedEvent.java
│   ├── UserDeletionListener.java
│   └── UserRegisteredEvent.java
├── model/
│   ├── AdminModel.java
│   ├── SellerModel.java
│   └── UserModel.java
├── repository/
│   ├── AdminAuthRepository.java
│   ├── SellerAuthRepository.java
│   └── UserAuthRepository.java
├── requestAndResponseDto/
│   ├── AdminLoginRequest.java / AdminLoginResponse.java
│   ├── ChangePasswordRequest.java / ChangePasswordResponse.java
│   ├── LogoutResponseDto.java
│   ├── SellerLoginRequest.java / SellerLoginResponse.java
│   ├── SellerSignupRequest.java / SellerSignupResponse.java
│   ├── UserLoginRequest.java / UserLoginResponse.java
│   └── UserSignupRequest.java / UserSignupResponse.java
├── service/
│   ├── AdminAuthService.java
│   ├── CustomUserDetailsService.java  # loads UserDetails (returns security.CustomUserDetails)
│   ├── SellerAuthService.java
│   └── UserAuthService.java
└── serviceImpl/
    ├── AdminAuthServiceImpl.java
    ├── SellerAuthServiceImpl.java      # publishes SellerRegisteredEvent on signup
    └── UserAuthServiceImpl.java        # publishes UserRegisteredEvent on signup
```

### `user` — `com.febin.ecomm.user`
User profile domain. Listens for `UserRegisteredEvent` to create a blank profile.
```
user/src/main/java/com/febin/ecomm/user/
├── controller/
│   └── UserController.java            # get-by-id, update-profile, update-profile-image, delete
├── event/
│   └── UserRegistrationListener.java  # creates UserProfileModel on UserRegisteredEvent
├── model/
│   ├── UserAddressModel.java          # @Embedded address
│   └── UserProfileModel.java
├── repository/
│   └── UserRepository.java
├── service/
│   ├── UserFileService.java
│   └── UserService.java
├── serviceImpl/
│   ├── UserFileServiceImpl.java        # 2MB cap, JPEG compress, UUID names, old-file cleanup
│   └── UserServiceImpl.java
└── userReqAndResDto/
    ├── UserGetUserByIdResponse.java
    ├── UserProfileImageUploadResponse.java
    ├── UserProfileUpdateRequest.java
    └── UserProfileUpdateResponse.java
```

### `seller` — `com.febin.ecomm.seller`
Seller profile domain (mirrors `user`). Listens for `SellerRegisteredEvent`.
```
seller/src/main/java/com/febin/ecomm/seller/
├── controller/
│   └── SellerController.java          # get-seller, update-seller-profile,
│                                       #   update-profile-image, delete-seller-account
├── event/
│   └── SellerRegistrationListener.java # creates SellerProfileModel on SellerRegisteredEvent
├── model/
│   ├── SellerBusinessAddress.java      # @Embedded address
│   └── SellerProfileModel.java         # has `image` field for profile picture
├── repository/
│   └── SellerRepository.java
├── service/
│   ├── SellerFileService.java
│   └── SellerService.java
├── serviceImpl/
│   ├── SellerFileServiceImpl.java
│   └── SellerServiceImpl.java          # updateSellerProfileImage(...) added
└── sellerReqAndResDto/
    ├── SellerGetSellerByIdResponse.java
    ├── SellerProfileImageUploadResponse.java
    ├── SellerProfileUpdateRequest.java
    └── SellerProfileUpdateResponse.java
```

### `admin` — `com.febin.ecomm.admin`
Admin management endpoints (reads user/seller data).
```
admin/src/main/java/com/febin/ecomm/admin/
├── controller/
│   ├── AdminSellerController.java
│   └── AdminUserController.java
├── model/                             # (empty — uses auth/user/seller models)
├── repository/                        # (empty)
├── responseAndDto/
│   ├── GetAllSellersResponse.java
│   └── GetAllUserResponse.java
├── service/
│   ├── AdminSellerService.java
│   └── AdminUserService.java
└── serviceImpl/
    ├── AdminSellerServiceImpl.java
    └── AdminUserServiceImpl.java
```

### `shop` — `com.febin.ecomm.shop`  *(scaffold)*
```
shop/src/main/java/com/febin/ecomm/shop/
├── controller/                        # (empty)
└── model/
    ├── ShopAddress.java
    └── ShopModel.java
```

### `products` — `com.febin.ecomm.products`  *(scaffold)*
```
products/src/main/java/com/febin/ecomm/products/
├── controller/                        # (empty)
├── model/
│   ├── CategoryModel.java
│   └── ProductModel.java
├── repository/                        # (empty)
├── responseAndDto/                    # (empty)
├── service/
│   └── ProductsFileService.java
└── serviceImpl/
    └── ProductsFileServiceImpl.java
```

### `cart` — `com.febin.ecomm.cart`  *(scaffold)*
```
cart/src/main/java/com/febin/ecomm/cart/
└── model/
    ├── CartItemModel.java
    ├── CartModel.java
    └── WishlistModel.java
```

### `order` — `com.febin.ecomm.order`  *(scaffold)*
```
order/src/main/java/com/febin/ecomm/order/
├── controller/                        # (empty)
└── model/
    ├── OrderItemModel.java
    ├── OrderModel.java
    └── OrderStatus.java
```

### `inventory` — `com.febin.ecomm.inventory`  *(scaffold)*
```
inventory/src/main/java/com/febin/ecomm/inventory/
└── model/
    ├── InventoryChangeReason.java
    └── InventoryLogModel.java
```

### `notification` — `com.febin.ecomm.notification`  *(scaffold)*
```
notification/src/main/java/com/febin/ecomm/notification/
├── controller/                        # (empty)
└── model/
    └── NotificationModel.java
```

### `review` — `com.febin.ecomm.review`  *(scaffold)*
```
review/src/main/java/com/febin/ecomm/review/
├── controller/                        # (empty)
└── model/
    └── ReviewModel.java
```

### `payment` — `com.febin.ecomm.payment`  *(empty placeholder)*
No source files yet — module registered in parent & wired into launcher only.

### `search` — `com.febin.ecomm.search`  *(empty placeholder)*
No source files yet — module registered in parent & wired into launcher only.

### `launcher` — `com.febin.ecomm`  (boot module)
```
launcher/src/main/
├── java/com/febin/ecomm/
│   └── EcommApplication.java          # @SpringBootApplication entry point
└── resources/
    ├── application.properties          # shared config (e.g. project.image=src/main/resources/static/images)
    ├── application-dev.properties
    ├── application-prod.properties
    ├── notes/                          # engineering notes (DI, file upload, modular tips, etc.)
    │   ├── AWS_S3_FileUpload.md
    │   ├── Cloudflare_R2_Filestorage.md
    │   ├── CloudinaryFileUpload.md
    │   ├── DI_Autowire_FieldlInj.md
    │   ├── FeatureBasedModule_Tips.md
    │   ├── FileUpload.md
    │   ├── GetAuthenticationPrinciple_Method_Choice.md
    │   ├── Modular_Hirearchy.md
    │   ├── PartialProfileUpdation.md
    │   ├── PathVar_ReqParams_BestPractice.md
    │   └── StaticMeth_PureFunc_GetALong.md
    ├── static/
    │   ├── files/
    │   ├── images/                     # uploaded profile images land here
    │   │   └── f0667b89-e7b9-43ad-9f88-a993a8c44eb3.jpg
    │   └── Multi-Module-Project-structure.md   # ← this file
    └── templates/
```

---

## 4. Cross-Cutting Patterns

- **Response envelope** — every controller returns `shared.ReqAndResDto.ApiResponseDto<T>` (`success` / `message` / `data`).
- **Authentication principal** — endpoints read the caller via `security.utils.GetALong.getALong(authentication)`, which extracts the numeric id from `CustomUserDetails`. User & Seller controllers operate on the **authenticated principal** (no path-variable id needed).
- **Event-driven profile creation** — `auth` publishes `UserRegisteredEvent` / `SellerRegisteredEvent` on signup; `user`/`seller` listeners create the respective blank profile entities.
- **Event-driven auth cleanup** — `user`/`seller` publish `UserDeletedEvent` / `SellerDeletedEvent` on account deletion; `auth` listeners remove the credential row from the auth DB.
- **Idempotent seeding** — `auth.config.DataInitializer` seeds admin/user/seller accounts, guarded by repository existence checks (this is where the earlier duplicate-seller bug lived; fixed by checking `sellerAuthRepository` instead of `userAuthRepository`).
- **Image upload** — `user` & `seller` each expose `PUT /update-profile-image` (`@RequestParam("image") MultipartFile`), delegating to their `XxxFileService` (2 MB cap, JPEG compression, UUID filenames, old-file deletion). Shared upload root comes from `project.image` in `application.properties`.
- **Embedded addresses** — `UserAddressModel` and `SellerBusinessAddress` are `@Embedded` (single object, not a join), keeping the profile table self-contained.

---

## 5. How to Build / Run

```bash
# Build everything (install all modules into the reactor)
./mvnw clean install

# Compile a single module with its dependencies
./mvnw -pl seller -am compile

# Run the application (launcher pulls in all modules)
./mvnw -pl launcher spring-boot:run
```

The `spring-boot-maven-plugin` lives **only** in `launcher/pom.xml`; all other modules are plain library jars consumed by the launcher.
