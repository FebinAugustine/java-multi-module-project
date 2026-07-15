## 1. The Difference Between @PathVariable and @RequestParam
Both annotations extract input data from an incoming HTTP request URL, but they target completely different parts of the URL structure and serve different architectural purposes. [1, 2, 3, 4]

| Feature | @PathVariable | @RequestParam |
|---|---|---|
| URL Location | Embedded directly into the URI path segments. | Appended to the end of the URL as Query Parameters. |
| URL Example | /api/users/profile-update/125 | /api/products/search?category=electronics&page=0 |
| Purpose | To identify a specific, unique resource directly. | To filter, sort, search, or paginate a collection. |
| Spring Code | @PutMapping("/profile-update/{userId}") void update(@PathVariable Long userId) | @GetMapping("/search") void find(@RequestParam String category) |

------------------------------
## 2. Industry Standard Best Practice for Handling userId
The absolute industry best practice is to get the userId in the backend itself from the active security Context (Authentication / UserDetails), rather than trusting a userId passed from the frontend via URLs.
Here is a deep architectural breakdown of why this approach is preferred and when exceptions apply.
## 🚨 The Critical Security Flaw of URL-Based userIds
If you design a protected endpoint like GET /api/cart/view/{userId} and rely solely on the URL parameter, you introduce a vulnerability called an IDOR (Insecure Direct Object Reference).

* The Vulnerability: A malicious user can log into your platform as User 101. They open Postman or inspect their browser network tab and manually alter the URL path string to GET /api/cart/view/102. [5]
* The Consequence: If your backend service doesn't perform manual security checks on every request, it will execute the query and leak User 102's private shopping cart data directly to an attacker. [6]

## 🛡️ The Backend Security Context Solution
When a user logs in, your AuthTokenFilter validates their secure, HTTP-Only encrypted JWT cookie and establishes an authenticated session thread (SecurityContextHolder). Because this context is built securely server-side using your secret cryptographic keys, the frontend cannot tamper with it.
Fetching the userId directly from this thread ensures absolute data isolation:

@GetMapping("/my-cart")public ResponseEntity<ApiResponseDto<CartResponse>> viewCart() {
// 1. Read directly from the secure, immutable server thread context
Authentication auth = SecurityContextHolder.getContext().getAuthentication();
CustomUserDetails userPrincipal = (CustomUserDetails) auth.getPrincipal();

    // 2. The user can ONLY ever access their own data. No spoofing is possible.
    Long activeUserId = userPrincipal.getId(); 
    
    CartResponse response = cartService.getUserCart(activeUserId);
    return ResponseEntity.ok(ApiResponseDto.success(response));
}

------------------------------
## 📋 The Architecture Decision Rule of Thumb
To maintain a clean API design, follow this simple framework when deciding how to structure your backend endpoints:
## Rule A: Use the Backend Security Context for User-Owned Resources
Whenever a route deals with data owned by the currently logged-in session user, omit the userId from the URL entirely. Let the backend pull the ID silently from the context.

* GET /api/cart/my-cart (View active user cart)
* GET /api/wishlist/my-items (View active user wishlist)
* POST /api/orders/checkout (Checkout active user cart)

## Rule B: Use @PathVariable Only for Resource IDs and Admin Matrix Blocks
Use path variables when you need to specify an asset ID (like a product), or when an authorized administrator needs to manage a specific customer account. [7, 8]

* GET /api/public/products/{productId} (View a specific item)
* DELETE /api/admin/suspend-user/{userId} (Admin uses security rules like @PreAuthorize("hasRole('ADMIN')") to manage another resource) [9]

Take your time making these design decisions as you refine your profile
and credential synchronization tasks. 

